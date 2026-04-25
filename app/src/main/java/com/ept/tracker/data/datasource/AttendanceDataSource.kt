package com.ept.tracker.data.datasource

import com.ept.tracker.data.model.AttendanceRecordDto
import com.ept.tracker.data.model.toFirestoreMap
import com.ept.tracker.domain.model.AttendanceRecord
import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.isAdmin
import com.ept.tracker.domain.model.isManagerLike
import com.ept.tracker.domain.repository.Resource
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

private fun DocumentSnapshot.toAttendanceOrNull(): AttendanceRecord? =
    runCatching { toObject(AttendanceRecordDto::class.java)?.toDomain(id) }.getOrNull()

@Singleton
class AttendanceDataSource @Inject constructor(
    private val db: FirebaseFirestore,
    private val authDataSource: FirebaseAuthDataSource,
    private val employeeDataSource: EmployeeDataSource
) {
    private val col get() = db.collection(FirestoreCollections.ATTENDANCE)
    private fun sortAttendance(records: Collection<AttendanceRecord>): List<AttendanceRecord> =
        records.sortedWith(
            compareByDescending<AttendanceRecord> { it.date }
                .thenBy { it.employeeName.lowercase() }
        )

    fun getAttendanceRecords(): Flow<Resource<List<AttendanceRecord>>> = callbackFlow {
        trySend(Resource.Loading)
        val listeners = mutableListOf<ListenerRegistration>()
        val job = launch {
            authDataSource.currentUser.collectLatest { viewer ->
                listeners.forEach { it.remove() }
                listeners.clear()

                if (viewer == null) {
                    trySend(Resource.Error("Authentication required"))
                    return@collectLatest
                }

                when {
                    viewer.isAdmin -> {
                        listeners += col.addSnapshotListener { snapshot, error ->
                            if (error != null) {
                                trySend(Resource.Error("Failed to load attendance: ${error.message}", error))
                                return@addSnapshotListener
                            }

                            val records = snapshot?.documents
                                ?.mapNotNull(DocumentSnapshot::toAttendanceOrNull)
                                .orEmpty()
                            trySend(Resource.Success(sortAttendance(records)))
                        }
                    }

                    viewer.isManagerLike -> {
                        val accessibleIds = buildAccessibleEmployeeIds(viewer)
                        if (accessibleIds.isEmpty()) {
                            trySend(Resource.Success(emptyList()))
                            return@collectLatest
                        }

                        val chunkResults = mutableMapOf<Int, List<AttendanceRecord>>()
                        accessibleIds.chunked(10).forEachIndexed { index, chunk ->
                            listeners += col.whereIn("employeeId", chunk)
                                .addSnapshotListener { snapshot, error ->
                                    if (error != null) {
                                        trySend(Resource.Error("Failed to load attendance: ${error.message}", error))
                                        return@addSnapshotListener
                                    }
                                    chunkResults[index] = snapshot?.documents
                                        ?.mapNotNull(DocumentSnapshot::toAttendanceOrNull)
                                        .orEmpty()
                                    val merged = chunkResults.values
                                        .flatten()
                                        .associateBy(AttendanceRecord::id)
                                        .values
                                    trySend(Resource.Success(sortAttendance(merged)))
                                }
                        }
                    }

                    else -> {
                        listeners += col.whereEqualTo("employeeId", viewer.id)
                            .addSnapshotListener { snapshot, error ->
                                if (error != null) {
                                    trySend(Resource.Error("Failed to load attendance: ${error.message}", error))
                                    return@addSnapshotListener
                                }

                                val records = snapshot?.documents
                                    ?.mapNotNull(DocumentSnapshot::toAttendanceOrNull)
                                    .orEmpty()
                                trySend(Resource.Success(sortAttendance(records)))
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

    suspend fun getAttendanceRecordsOnce(date: LocalDate): Resource<List<AttendanceRecord>> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            val records = when {
                viewer.isAdmin -> col.get().await().documents
                    .mapNotNull(DocumentSnapshot::toAttendanceOrNull)
                viewer.isManagerLike -> {
                    val accessibleIds = buildAccessibleEmployeeIds(viewer)
                    accessibleIds.chunked(10)
                        .flatMap { chunk ->
                            col.whereIn("employeeId", chunk).get().await().documents
                                .mapNotNull(DocumentSnapshot::toAttendanceOrNull)
                        }
                }
                else -> col.whereEqualTo("employeeId", viewer.id).get().await().documents
                    .mapNotNull(DocumentSnapshot::toAttendanceOrNull)
            }
            val filtered = records
                .filter { it.date == date }
                .associateBy(AttendanceRecord::id)
                .values
                .sortedBy { it.employeeName.lowercase() }
            Resource.Success(filtered)
        } catch (e: Exception) {
            Resource.Error("Failed to load attendance: ${e.message}", e)
        }
    }

    suspend fun markAttendance(employee: Employee, status: AttendanceStatus): Resource<Unit> {
        return try {
            val viewer = authDataSource.currentUser.value ?: return Resource.Error("Authentication required")
            if (!viewer.accessRole.canManageUsers) return Resource.Error("Only admin or manager roles can manage attendance")
            if (!viewer.isAdmin && employee.id !in buildAccessibleEmployeeIds(viewer)) {
                return Resource.Error("You can manage attendance only for your own team")
            }

            val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            val recordId = "${now.date}_${employee.id}"
            val existing = col.document(recordId).get().await().toAttendanceOrNull()
            val checkInTime = when {
                status == AttendanceStatus.ABSENT -> ""
                existing?.checkIn?.isNotBlank() == true -> existing.checkIn
                else -> formatTime(now)
            }
            val checkOutTime = when {
                status == AttendanceStatus.ABSENT -> ""
                else -> existing?.checkOut.orEmpty()
            }
            val record = AttendanceRecord(
                id = recordId,
                employeeId = employee.id,
                employeeCode = employee.employeeId,
                employeeName = employee.name,
                department = employee.department,
                roleName = employee.role.ifBlank { employee.accessRole.displayName },
                date = now.date,
                status = status,
                checkIn = checkInTime,
                checkOut = checkOutTime,
                halfDay = status == AttendanceStatus.HALF_DAY,
                markedBy = viewer.id,
                updatedAt = now
            )

            val batch = db.batch()
            batch.set(col.document(recordId), record.toFirestoreMap(), SetOptions.merge())
            batch.update(
                db.collection(FirestoreCollections.USERS).document(employee.id),
                mapOf(
                    "status" to status.firestoreValue,
                    "updatedAt" to Timestamp.now()
                )
            )
            batch.commit().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Failed to update attendance: ${e.message}", e)
        }
    }

    private suspend fun buildAccessibleEmployeeIds(viewer: Employee): List<String> {
        val managed = employeeDataSource.getManagedEmployees(viewer.id).getOrNull().orEmpty()
        return (managed.map(Employee::id) + viewer.id).distinct()
    }

    private fun formatTime(value: kotlinx.datetime.LocalDateTime): String {
        val hour = value.hour.toString().padStart(2, '0')
        val minute = value.minute.toString().padStart(2, '0')
        return "$hour:$minute"
    }
}
