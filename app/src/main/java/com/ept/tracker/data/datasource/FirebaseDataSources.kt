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
import com.ept.tracker.domain.model.accessibleEmployeeIds
import com.ept.tracker.domain.model.canAccessEmployee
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
import com.google.firebase.firestore.ListenerRegistration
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

object FirestoreCollections {
    const val USERS = "users"
    const val TASKS = "tasks"
    const val PERFORMANCE = "performance"
    const val ATTENDANCE = "attendance"
    const val ANALYTICS_CACHE = "analytics_cache"
    const val NOTIFICATIONS = "notifications"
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
    private var currentUserListener: ListenerRegistration? = null

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser
            if (firebaseUser == null) {
                currentUserListener?.remove()
                currentUserListener = null
                _currentUser.value = null
            } else {
                scope.launch {
                    attachCurrentUserListener(firebaseUser)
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

    private suspend fun attachCurrentUserListener(firebaseUser: FirebaseUser) {
        currentUserListener?.remove()
        firebaseUser.getIdToken(true).await()
        currentUserListener = usersCollection.document(firebaseUser.uid)
            .addSnapshotListener { snapshot, _ ->
                _currentUser.value = snapshot?.toEmployeeOrNull()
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

    private suspend fun loadEmployeesOnce(isActive: Boolean? = null): List<Employee> {
        val snapshot = when (isActive) {
            null -> col.get().await()
            else -> col.whereEqualTo("isActive", isActive).get().await()
        }
        return snapshot.documents.mapNotNull(DocumentSnapshot::toEmployeeOrNull).sortedByName()
    }

    private fun scopedEmployees(viewer: Employee?, employees: List<Employee>): List<Employee> {
        return when {
            viewer == null -> employees
            viewer.isAdmin -> employees
            viewer.isManagerLike -> {
                val accessibleIds = viewer.accessibleEmployeeIds(employees)
                employees.filter { it.id in accessibleIds }
            }
            else -> employees.filter { it.id == viewer.id }
        }
    }

    private fun applyFilter(employees: List<Employee>, filter: EmployeeFilter): List<Employee> {
        val byDepartment = filter.department?.let { department ->
            employees.filter { it.department == department }
        } ?: employees

        if (filter.query.isBlank()) return byDepartment.sortedByName()

        return byDepartment.filter {
            it.name.contains(filter.query, ignoreCase = true) ||
                it.email.contains(filter.query, ignoreCase = true) ||
                it.employeeId.contains(filter.query, ignoreCase = true) ||
                it.role.contains(filter.query, ignoreCase = true) ||
                it.department.displayName.contains(filter.query, ignoreCase = true) ||
                it.accessRole.displayName.contains(filter.query, ignoreCase = true) ||
                it.accessRole.firestoreValue.contains(filter.query, ignoreCase = true)
        }.sortedByName()
    }

    fun getEmployees(filter: EmployeeFilter): Flow<Resource<List<Employee>>> = callbackFlow {
        trySend(Resource.Loading)
        var listener: ListenerRegistration? = null
        val job = launch {
            authDataSource.currentUser.collectLatest { viewer ->
                listener?.remove()
                val baseQuery = when {
                    viewer != null && !viewer.isAdmin && !viewer.isManagerLike ->
                        col.whereEqualTo("employeeId", viewer.employeeId).whereEqualTo("isActive", true)
                    filter.isActive == null -> col
                    viewer == null -> col.whereEqualTo("isActive", filter.isActive)
                    viewer.isAdmin -> col.whereEqualTo("isActive", filter.isActive)
                    viewer.isManagerLike -> col.whereEqualTo("isActive", filter.isActive)
                    else -> col
                }

                listener = baseQuery.addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(Resource.Error("Failed to load users: ${error.message}", error))
                        return@addSnapshotListener
                    }

                    val employees = snapshot?.documents?.mapNotNull { doc ->
                        doc.toEmployeeOrNull()
                    }.orEmpty().sortedByName()

                    val filtered = applyFilter(
                        scopedEmployees(viewer, employees),
                        filter
                    )

                    trySend(Resource.Success(filtered))
                }
            }
        }

        awaitClose {
            listener?.remove()
            job.cancel()
        }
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
                viewer.isManagerLike -> {
                    val allEmployees = loadEmployeesOnce()
                    viewer.canAccessEmployee(employee.id, allEmployees)
                }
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
            val employees = scopedEmployees(viewer, loadEmployeesOnce(isActive = true)).sortedByName()
            Resource.Success(employees)
        } catch (e: Exception) {
            Resource.Error("Failed to load users: ${e.message}", e)
        }
    }

    suspend fun getManagedEmployees(managerId: String): Resource<List<Employee>> {
        return try {
            val employees = loadEmployeesOnce(isActive = true)
            val manager = employees.firstOrNull { it.id == managerId }
            val managed = when (manager) {
                null -> employees.filter { it.managerId == managerId || it.leaderId == managerId }
                else -> employees.filter { it.id in manager.accessibleEmployeeIds(employees) && it.id != manager.id }
            }
            Resource.Success(
                managed.sortedByName()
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
            val allActiveEmployees = loadEmployeesOnce(isActive = true)
            val accessibleIds = viewer.accessibleEmployeeIds(allActiveEmployees)
            val assignedLeaderId = employee.effectiveLeaderId
            if (!viewer.isAdmin && assignedLeaderId.isNotBlank() && assignedLeaderId !in accessibleIds) {
                return Resource.Error("You can add employees only inside your access scope")
            }
            if (allowedAccessRole == UserRole.EMPLOYEE && assignedLeaderId.isNotBlank()) {
                val activeTeamMembers = col
                    .whereEqualTo("leaderId", assignedLeaderId)
                    .whereEqualTo("accessRole", UserRole.EMPLOYEE.firestoreValue)
                    .whereEqualTo("isActive", true)
                    .get()
                    .await()
                    .size()
                if (activeTeamMembers >= 7) {
                    return Resource.Error("This team already has 7 members")
                }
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
            db.waitForPendingWrites().await()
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
            val allEmployees = loadEmployeesOnce()
            val allowed = viewer.isAdmin || (viewer.isManagerLike && viewer.canAccessEmployee(existing.id, allEmployees))
            if (!allowed) return Resource.Error("Access denied")

            val allowedAccessRole = when (viewer.accessRole) {
                UserRole.ADMIN -> employee.accessRole
                else -> existing.accessRole
            }

            val payload = employee.copy(
                accessRole = allowedAccessRole,
                managerId = employee.effectiveLeaderId.ifBlank { null },
                leaderId = employee.effectiveLeaderId,
                isTeamLeader = employee.isEffectiveTeamLeader || allowedAccessRole == UserRole.TEAM_LEADER
            )
            col.document(employee.id).update(payload.toFirestoreMap()).await()
            db.waitForPendingWrites().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Failed to update user: ${e.message}", e)
        }
    }

    suspend fun deleteEmployee(id: String): Resource<Unit> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val target = getEmployeeById(id).getOrNull() ?: return Resource.Error("User not found")
            val allEmployees = loadEmployeesOnce()
            val allowed = viewer.isAdmin || (viewer.isManagerLike && viewer.canAccessEmployee(target.id, allEmployees))
            if (!allowed) return Resource.Error("Access denied")
            val directReportsByLeader = col.whereEqualTo("leaderId", id).get().await()
            val directReportsByManager = col.whereEqualTo("managerId", id).get().await()
            val batch = db.batch()
            val updatedAt = com.google.firebase.Timestamp.now()
            (directReportsByLeader.documents + directReportsByManager.documents)
                .distinctBy { it.id }
                .filter { it.id != id }
                .forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "leaderId" to "",
                            "managerId" to com.google.firebase.firestore.FieldValue.delete(),
                            "updatedAt" to updatedAt
                        )
                    )
                }
            batch.delete(col.document(id))
            batch.commit().await()
            db.waitForPendingWrites().await()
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
    private val employeeDataSource: EmployeeDataSource,
    private val notificationDataSource: NotificationDataSource
) {
    private val col get() = db.collection(FirestoreCollections.TASKS)
    private fun sortTasks(tasks: Collection<Task>): List<Task> =
        tasks.sortedWith(
            compareByDescending<Task> { it.timestamp ?: kotlinx.datetime.LocalDateTime.parse("1970-01-01T00:00:00") }
                .thenBy { it.title.lowercase() }
        )

    private suspend fun accessibleTaskEmployeeIds(viewer: Employee): List<String> {
        val managed = employeeDataSource.getManagedEmployees(viewer.id).getOrNull().orEmpty()
        return (managed.map(Employee::id) + viewer.id).distinct()
    }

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
        val listeners = mutableListOf<ListenerRegistration>()
        val job = launch {
            authDataSource.currentUser.collectLatest { viewer ->
                listeners.forEach { it.remove() }
                listeners.clear()

                if (viewer == null) {
                    trySend(Resource.Success(emptyList()))
                    return@collectLatest
                }

                when {
                    viewer.isAdmin -> {
                        listeners += col.orderBy("timestamp", Query.Direction.DESCENDING)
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
                    }

                    viewer.isManagerLike -> {
                        val accessibleIds = accessibleTaskEmployeeIds(viewer)
                        if (accessibleIds.isEmpty()) {
                            trySend(Resource.Success(emptyList()))
                            return@collectLatest
                        }

                        val chunkResults = mutableMapOf<Int, List<Task>>()
                        accessibleIds.chunked(10).forEachIndexed { index, chunk ->
                            listeners += col.whereIn("assignedTo", chunk)
                                .addSnapshotListener { snapshot, error ->
                                    if (error != null) {
                                        trySend(Resource.Error(error.message ?: "Unknown error", error))
                                        return@addSnapshotListener
                                    }
                                    chunkResults[index] = snapshot?.documents?.mapNotNull { doc ->
                                        doc.toTaskOrNull()
                                    }.orEmpty()
                                    val merged = chunkResults.values
                                        .flatten()
                                        .associateBy(Task::id)
                                        .values
                                    trySend(Resource.Success(sortTasks(merged)))
                                }
                        }
                    }

                    else -> {
                        listeners += col.whereEqualTo("assignedTo", viewer.id)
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
                    }
                }
            }
        }
        awaitClose {
            listeners.forEach { it.remove() }
            job.cancel()
        }
    }

    suspend fun getTaskById(id: String): Resource<Task> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val doc = col.document(id).get().await()
            val task = doc.toTaskOrNull()
                ?: return Resource.Error("Task not found")
            val allowed = viewer.isAdmin ||
                task.assignedBy == viewer.id ||
                task.assignedTo == viewer.id ||
                (
                    viewer.isManagerLike &&
                        task.assignedTo in accessibleTaskEmployeeIds(viewer)
                    )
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

            if (!viewer.isAdmin && viewer.isManagerLike && assignee.id !in accessibleTaskEmployeeIds(viewer)) {
                return Resource.Error("Managers can assign tasks only to their employees")
            }

            val payload = task.copy(
                assignedBy = viewer.id,
                assignedByName = viewer.name
            )
            val docRef = col.add(payload.toFirestoreMap()).await()
            db.waitForPendingWrites().await()
            if (assignee.id != viewer.id) {
                notificationDataSource.createTaskAssignmentNotification(
                    assigneeId = assignee.id,
                    assignedBy = viewer.id,
                    assignedByName = viewer.name,
                    taskId = docRef.id,
                    taskTitle = payload.title
                )
            }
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
                if (assignee.id !in accessibleTaskEmployeeIds(viewer)) {
                    return Resource.Error("Managers can assign tasks only to their employees")
                }
            }

            col.document(task.id).update(task.copy(assignedBy = existing.assignedBy, assignedByName = existing.assignedByName).toFirestoreMap()).await()
            db.waitForPendingWrites().await()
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
            db.waitForPendingWrites().await()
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
            db.waitForPendingWrites().await()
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
