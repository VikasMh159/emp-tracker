package com.ept.tracker.data.datasource

import com.ept.tracker.data.model.EmployeeDto
import com.ept.tracker.data.model.PerformanceDto
import com.ept.tracker.data.model.TaskDto
import com.ept.tracker.data.model.toFirestoreMap
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.EmployeeFilter
import com.ept.tracker.domain.model.PerformanceEvaluation
import com.ept.tracker.domain.model.Task
import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.domain.model.canAssignTasks
import com.ept.tracker.domain.model.effectiveLeaderId
import com.ept.tracker.domain.model.isAdmin
import com.ept.tracker.domain.model.isEffectiveTeamLeader
import com.ept.tracker.domain.model.isManagerLike
import com.ept.tracker.domain.repository.Resource
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

object FirestoreCollections {
    const val USERS = "users"
    const val TASKS = "tasks"
    const val PERFORMANCE = "performance"
    const val ANALYTICS_CACHE = "analytics_cache"
}

private fun DocumentSnapshot.toEmployeeOrNull(): Employee? =
    runCatching { toObject(EmployeeDto::class.java)?.toDomain(id) }.getOrNull()

private fun DocumentSnapshot.toTaskOrNull(): Task? =
    runCatching { toObject(TaskDto::class.java)?.toDomain(id) }.getOrNull()

private fun DocumentSnapshot.toPerformanceOrNull(): PerformanceEvaluation? =
    runCatching { toObject(PerformanceDto::class.java)?.toDomain(id) }.getOrNull()

@Singleton
class FirebaseAuthDataSource @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val usersCollection get() = db.collection(FirestoreCollections.USERS)
    private val _currentUser = MutableStateFlow<Employee?>(null)
    val currentUser: StateFlow<Employee?> = _currentUser

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser
            if (firebaseUser == null) {
                _currentUser.value = null
            } else {
                scope.launch {
                    _currentUser.value = runCatching {
                        resolveAuthenticatedUserProfile(firebaseUser)
                    }.getOrNull()
                }
            }
        }
    }

    val isLoggedIn: Boolean get() = auth.currentUser != null
    val currentUserId: String? get() = _currentUser.value?.id

    suspend fun login(identifier: String, password: String, selectedRole: UserRole): Resource<Employee> {
        return try {
            val normalizedIdentifier = identifier.trim()
            if (!normalizedIdentifier.contains("@")) {
                return Resource.Error("Please sign in using your email address")
            }

            auth.signInWithEmailAndPassword(normalizedIdentifier, password).await()
            val firebaseUser = auth.currentUser
                ?: return Resource.Error("Authenticated user not found")

            val verified = resolveAuthenticatedUserProfile(firebaseUser)
                ?: run {
                    auth.signOut()
                    return Resource.Error("User profile not found after login")
                }

            if (verified.accessRole != selectedRole) {
                auth.signOut()
                return Resource.Error("Selected role does not match this account")
            }

            if (!verified.isActive) {
                auth.signOut()
                return Resource.Error("This account is inactive")
            }

            _currentUser.value = verified
            Resource.Success(verified)
        } catch (e: Exception) {
            Resource.Error(mapAuthError(e), e)
        }
    }

    suspend fun refreshCurrentUser(): Resource<Employee> {
        val firebaseUser = auth.currentUser ?: return Resource.Error("No authenticated user found")
        val profile = resolveAuthenticatedUserProfile(firebaseUser) ?: return Resource.Error("User profile not found")
        _currentUser.value = profile
        return Resource.Success(profile)
    }

    fun logout() {
        _currentUser.value = null
        auth.signOut()
    }

    fun getAuthState(): Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    private suspend fun resolveUserProfile(uid: String): Employee? {
        if (uid.isBlank()) return null
        val document = usersCollection.document(uid).get().await()
        if (!document.exists()) return null
        return document.toEmployeeOrNull()
    }

    private suspend fun resolveAuthenticatedUserProfile(firebaseUser: FirebaseUser): Employee? {
        return try {
            firebaseUser.getIdToken(true).await()
            resolveUserProfile(firebaseUser.uid)
        } catch (_: FirebaseFirestoreException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun mapAuthError(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException -> "Wrong password or invalid login credentials"
        is FirebaseAuthInvalidUserException -> "No Firebase Auth user found for this employee/email"
        is FirebaseNetworkException -> "Network error. Please check your connection"
        is FirebaseTooManyRequestsException -> "Too many login attempts. Try again later"
        else -> when {
            e.message?.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) == true ->
                "Wrong password or invalid login credentials"
            e.message?.contains("password", ignoreCase = true) == true ->
                "Wrong password or invalid login credentials"
            e.message?.contains("no user record", ignoreCase = true) == true ->
                "No Firebase Auth user found for this employee/email"
            else -> "Authentication failed"
        }
    }
}

@Singleton
class EmployeeDataSource @Inject constructor(
    private val db: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val authDataSource: FirebaseAuthDataSource
) {
    private val col get() = db.collection(FirestoreCollections.USERS)
    private fun List<Employee>.sortedByName(): List<Employee> = sortedBy { it.name.lowercase() }

    fun getEmployees(filter: EmployeeFilter): Flow<Resource<List<Employee>>> = callbackFlow {
        trySend(Resource.Loading)

        val viewer = authDataSource.currentUser.value
        val baseQuery = when {
            viewer == null -> col.whereEqualTo("isActive", true)
            viewer.isAdmin -> col.whereEqualTo("isActive", filter.isActive ?: true)
            viewer.isManagerLike -> col.whereEqualTo("leaderId", viewer.id).whereEqualTo("isActive", filter.isActive ?: true)
            else -> col.whereEqualTo("employeeId", viewer.employeeId).whereEqualTo("isActive", true)
        }

        var query: Query = baseQuery
        filter.department?.let { query = query.whereEqualTo("department", it.name) }

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error("Failed to load users: ${error.message}", error))
                return@addSnapshotListener
            }

            val employees = snapshot?.documents?.mapNotNull { doc ->
                doc.toEmployeeOrNull()
            }.orEmpty().sortedByName()

            val filtered = if (filter.query.isBlank()) {
                employees
            } else {
                employees.filter {
                    it.name.contains(filter.query, ignoreCase = true) ||
                        it.email.contains(filter.query, ignoreCase = true) ||
                        it.employeeId.contains(filter.query, ignoreCase = true) ||
                        it.role.contains(filter.query, ignoreCase = true) ||
                        it.department.displayName.contains(filter.query, ignoreCase = true) ||
                        it.accessRole.displayName.contains(filter.query, ignoreCase = true) ||
                        it.accessRole.firestoreValue.contains(filter.query, ignoreCase = true)
                }
            }

            trySend(Resource.Success(filtered))
        }

        awaitClose { listener.remove() }
    }

    suspend fun getEmployeeById(id: String): Resource<Employee> {
        return try {
            val viewer = authDataSource.currentUser.value
            val doc = col.document(id).get().await()
            val employee = doc.toEmployeeOrNull()
                ?: return Resource.Error("User not found")

            val allowed = when {
                viewer == null -> false
                viewer.isAdmin -> true
                viewer.isManagerLike -> employee.effectiveLeaderId == viewer.id || employee.id == viewer.id
                else -> employee.id == viewer.id
            }

            if (!allowed) Resource.Error("Access denied") else Resource.Success(employee)
        } catch (e: Exception) {
            Resource.Error("Failed to load user: ${e.message}", e)
        }
    }

    suspend fun getAllActiveEmployeesOnce(): Resource<List<Employee>> {
        return try {
            val viewer = authDataSource.currentUser.value
            if (viewer == null) {
                return Resource.Success(emptyList())
            }
            val snapshot = when {
                viewer.isAdmin -> col.whereEqualTo("isActive", true).get().await()
                viewer.isManagerLike -> col.whereEqualTo("leaderId", viewer.id).whereEqualTo("isActive", true).get().await()
                else -> col.whereEqualTo("employeeId", viewer.employeeId).whereEqualTo("isActive", true).get().await()
            }

            val employees = snapshot.documents.mapNotNull { doc ->
                doc.toEmployeeOrNull()
            }.sortedByName()
            Resource.Success(employees)
        } catch (e: Exception) {
            Resource.Error("Failed to load users: ${e.message}", e)
        }
    }

    suspend fun getManagedEmployees(managerId: String): Resource<List<Employee>> {
        return try {
            val snapshot = col.whereEqualTo("leaderId", managerId)
                .whereEqualTo("isActive", true)
                .get()
                .await()
            Resource.Success(
                snapshot.documents
                    .mapNotNull { it.toObject(EmployeeDto::class.java)?.toDomain(it.id) }
                    .sortedByName()
            )
            
        } catch (e: Exception) {
            Resource.Error("Failed to load team members: ${e.message}", e)
        }
    }

    suspend fun addEmployee(employee: Employee): Resource<String> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            if (!viewer.accessRole.canManageUsers) return Resource.Error("Access denied")
            if (!viewer.isAdmin && employee.accessRole != UserRole.EMPLOYEE) {
                return Resource.Error("Only admin can create staff profiles")
            }
            val allowedAccessRole = if (viewer.isAdmin) employee.accessRole else UserRole.EMPLOYEE
            val assignedLeaderId = if (viewer.isAdmin || allowedAccessRole != UserRole.EMPLOYEE) {
                employee.effectiveLeaderId
            } else {
                employee.effectiveLeaderId.ifBlank { viewer.id }
            }

            val payload = employee.copy(
                accessRole = allowedAccessRole,
                rbacRole = when (allowedAccessRole) {
                    UserRole.ADMIN -> com.ept.tracker.domain.model.RbacRole.admin
                    else -> com.ept.tracker.domain.model.RbacRole.employee
                },
                managerId = when {
                    assignedLeaderId.isBlank() -> null
                    else -> assignedLeaderId
                },
                leaderId = when {
                    assignedLeaderId.isBlank() -> ""
                    else -> assignedLeaderId
                },
                isTeamLeader = employee.isEffectiveTeamLeader || allowedAccessRole == UserRole.TEAM_LEADER,
                avatar = employee.avatar.ifBlank {
                    "https://api.dicebear.com/7.x/initials/png?seed=${employee.name.ifBlank { employee.email }}"
                },
                joiningDate = employee.joiningDate,
                email = employee.email,
                contact = employee.contact
            )

            val docRef = col.document(employee.id.ifBlank { employee.employeeId.ifBlank { UUID.randomUUID().toString() } })
            docRef.set(
                payload.toFirestoreMap() + mapOf(
                    "employeeId" to payload.employeeId.ifBlank { docRef.id },
                    "createdAt" to com.google.firebase.Timestamp.now()
                )
            ).await()
            Resource.Success(docRef.id)
        } catch (e: Exception) {
            Resource.Error("Failed to add user: ${e.message}", e)
        }
    }

    suspend fun createOrUpdateEmployee(employee: Employee): Resource<String> {
        return if (employee.id.isBlank()) {
            addEmployee(employee)
        } else {
            when (val result = updateEmployee(employee)) {
                is Resource.Success -> Resource.Success(employee.id)
                is Resource.Error -> Resource.Error(result.message, result.exception)
                Resource.Loading -> Resource.Loading
            }
        }
    }

    suspend fun updateEmployee(employee: Employee): Resource<Unit> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val existing = getEmployeeById(employee.id).getOrNull() ?: return Resource.Error("User not found")
            val allowed = viewer.isAdmin || (viewer.isManagerLike && existing.effectiveLeaderId == viewer.id)
            if (!allowed) return Resource.Error("Access denied")

            val allowedAccessRole = when (viewer.accessRole) {
                UserRole.ADMIN -> UserRole.EMPLOYEE
                else -> existing.accessRole
            }

            val payload = employee.copy(
                accessRole = allowedAccessRole,
                managerId = employee.effectiveLeaderId.ifBlank { null },
                leaderId = employee.effectiveLeaderId,
                isTeamLeader = employee.isEffectiveTeamLeader || allowedAccessRole == UserRole.TEAM_LEADER
            )
            col.document(employee.id).update(payload.toFirestoreMap()).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Failed to update user: ${e.message}", e)
        }
    }

    suspend fun deleteEmployee(id: String): Resource<Unit> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val target = getEmployeeById(id).getOrNull() ?: return Resource.Error("User not found")
            val allowed = viewer.isAdmin || (viewer.isManagerLike && target.effectiveLeaderId == viewer.id)
            if (!allowed) return Resource.Error("Access denied")

            col.document(id).update("isActive", false, "updatedAt", com.google.firebase.Timestamp.now()).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Failed to delete user: ${e.message}", e)
        }
    }

    suspend fun isEmployeeIdUnique(employeeId: String, excludeDocId: String?): Boolean = try {
        val result = col.whereEqualTo("employeeId", employeeId).get().await()
        result.documents.all { it.id == excludeDocId }
    } catch (_: Exception) {
        false
    }

    suspend fun uploadProfileImage(employeeId: String, imageBytes: ByteArray): Resource<String> = try {
        val ref = storage.reference.child("profiles/$employeeId/${UUID.randomUUID()}.jpg")
        ref.putBytes(imageBytes).await()
        val url = ref.downloadUrl.await().toString()
        Resource.Success(url)
    } catch (e: Exception) {
        Resource.Error("Failed to upload image: ${e.message}", e)
    }
}

@Singleton
class TaskDataSource @Inject constructor(
    private val db: FirebaseFirestore,
    private val authDataSource: FirebaseAuthDataSource,
    private val employeeDataSource: EmployeeDataSource
) {
    private val col get() = db.collection(FirestoreCollections.TASKS)

    fun getTasksByEmployee(employeeId: String): Flow<Resource<List<Task>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = col.whereEqualTo("assignedTo", employeeId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.message ?: "Unknown error", error))
                    return@addSnapshotListener
                }
                val tasks = snapshot?.documents?.mapNotNull { doc ->
                    doc.toTaskOrNull()
                }.orEmpty()
                trySend(Resource.Success(tasks))
            }
        awaitClose { listener.remove() }
    }

    fun getAllTasks(): Flow<Resource<List<Task>>> = callbackFlow {
        trySend(Resource.Loading)
        val viewer = authDataSource.currentUser.value
        if (viewer == null) {
            trySend(Resource.Success(emptyList()))
            awaitClose { }
            return@callbackFlow
        }
        val query = when {
            viewer.isAdmin -> col.orderBy("timestamp", Query.Direction.DESCENDING)
            viewer.isManagerLike -> col.whereEqualTo("assignedBy", viewer.id).orderBy("timestamp", Query.Direction.DESCENDING)
            else -> col.whereEqualTo("assignedTo", viewer.id).orderBy("timestamp", Query.Direction.DESCENDING)
        }

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.message ?: "Unknown error", error))
                return@addSnapshotListener
            }
            val tasks = snapshot?.documents?.mapNotNull { doc ->
                doc.toTaskOrNull()
            }.orEmpty()
            trySend(Resource.Success(tasks))
        }
        awaitClose { listener.remove() }
    }

    suspend fun getTaskById(id: String): Resource<Task> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val doc = col.document(id).get().await()
            val task = doc.toTaskOrNull()
                ?: return Resource.Error("Task not found")
            val allowed = viewer.isAdmin || task.assignedBy == viewer.id || task.assignedTo == viewer.id
            if (!allowed) Resource.Error("Access denied") else Resource.Success(task)
        } catch (e: Exception) {
            Resource.Error("Failed to load task: ${e.message}", e)
        }
    }

    suspend fun addTask(task: Task): Resource<String> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            if (!viewer.canAssignTasks) return Resource.Error("Only admin or manager roles can assign tasks")

            val assignee = employeeDataSource.getEmployeeById(task.assignedTo).getOrNull()
                ?: return Resource.Error("Assignee not found")

            if (!viewer.isAdmin && viewer.isManagerLike && assignee.effectiveLeaderId != viewer.id) {
                return Resource.Error("Managers can assign tasks only to their employees")
            }

            val payload = task.copy(
                assignedBy = viewer.id,
                assignedByName = viewer.name
            )
            val docRef = col.add(payload.toFirestoreMap()).await()
            Resource.Success(docRef.id)
        } catch (e: Exception) {
            Resource.Error("Failed to add task: ${e.message}", e)
        }
    }

    suspend fun updateTask(task: Task): Resource<Unit> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val existing = getTaskById(task.id).getOrNull() ?: return Resource.Error("Task not found")
            val allowed = viewer.isAdmin || (viewer.isManagerLike && existing.assignedBy == viewer.id)
            if (!allowed) return Resource.Error("Access denied")

            if (!viewer.isAdmin && viewer.isManagerLike) {
                val assignee = employeeDataSource.getEmployeeById(task.assignedTo).getOrNull()
                    ?: return Resource.Error("Assignee not found")
                if (assignee.effectiveLeaderId != viewer.id) return Resource.Error("Managers can assign tasks only to their employees")
            }

            col.document(task.id).update(task.copy(assignedBy = existing.assignedBy, assignedByName = existing.assignedByName).toFirestoreMap()).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Failed to update task: ${e.message}", e)
        }
    }

    suspend fun updateTaskStatus(taskId: String, status: TaskStatus): Resource<Unit> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val existing = getTaskById(taskId).getOrNull() ?: return Resource.Error("Task not found")
            val allowed = viewer.isAdmin || existing.assignedBy == viewer.id || existing.assignedTo == viewer.id
            if (!allowed) return Resource.Error("Access denied")

            col.document(taskId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Failed to update task status: ${e.message}", e)
        }
    }

    suspend fun deleteTask(id: String): Resource<Unit> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val existing = getTaskById(id).getOrNull() ?: return Resource.Error("Task not found")
            val allowed = viewer.isAdmin || (viewer.isManagerLike && existing.assignedBy == viewer.id)
            if (!allowed) return Resource.Error("Access denied")

            col.document(id).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Failed to delete task: ${e.message}", e)
        }
    }
}

@Singleton
class PerformanceDataSource @Inject constructor(
    private val db: FirebaseFirestore
) {
    private val col get() = db.collection(FirestoreCollections.PERFORMANCE)

    fun getEvaluationsByEmployee(employeeId: String): Flow<Resource<List<PerformanceEvaluation>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = col.whereEqualTo("employeeId", employeeId)
            .orderBy("evaluatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.message ?: "Unknown error", error))
                    return@addSnapshotListener
                }
                val evaluations = snapshot?.documents?.mapNotNull { doc ->
                    doc.toPerformanceOrNull()
                }.orEmpty()
                trySend(Resource.Success(evaluations))
            }
        awaitClose { listener.remove() }
    }

    fun getAllEvaluations(): Flow<Resource<List<PerformanceEvaluation>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = col.orderBy("evaluatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.message ?: "Unknown error", error))
                    return@addSnapshotListener
                }
                val evaluations = snapshot?.documents?.mapNotNull { doc ->
                    doc.toPerformanceOrNull()
                }.orEmpty()
                trySend(Resource.Success(evaluations))
            }
        awaitClose { listener.remove() }
    }

    suspend fun addEvaluation(evaluation: PerformanceEvaluation): Resource<String> = try {
        val docRef = col.add(evaluation.toFirestoreMap()).await()
        Resource.Success(docRef.id)
    } catch (e: Exception) {
        Resource.Error("Failed to add evaluation: ${e.message}", e)
    }

    suspend fun updateEvaluation(evaluation: PerformanceEvaluation): Resource<Unit> = try {
        col.document(evaluation.id).update(evaluation.toFirestoreMap()).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error("Failed to update evaluation: ${e.message}", e)
    }

    suspend fun deleteEvaluation(id: String): Resource<Unit> = try {
        col.document(id).delete().await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error("Failed to delete evaluation: ${e.message}", e)
    }
}
