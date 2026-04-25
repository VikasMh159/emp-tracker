package com.ept.tracker.data.model

import com.ept.tracker.domain.model.AttendanceRecord
import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Department
import com.google.firebase.Timestamp
import kotlinx.datetime.LocalDate

data class AttendanceRecordDto(
    val employeeId: String = "",
    val employeeCode: String = "",
    val employeeName: String = "",
    val department: String? = null,
    val roleName: String = "",
    val date: String = "",
    val status: String = AttendanceStatus.PRESENT.firestoreValue,
    val checkIn: String? = null,
    val checkOut: String? = null,
    val halfDay: Boolean = false,
    val markedBy: String? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(documentId: String): AttendanceRecord = AttendanceRecord(
        id = documentId,
        employeeId = employeeId,
        employeeCode = employeeCode,
        employeeName = employeeName,
        department = department?.takeIf { it.isNotBlank() }?.let(Department::fromString),
        roleName = roleName,
        date = runCatching { LocalDate.parse(date) }.getOrElse { LocalDate.fromEpochDays(0) },
        status = AttendanceStatus.fromValue(status),
        checkIn = checkIn.orEmpty(),
        checkOut = checkOut.orEmpty(),
        halfDay = halfDay,
        markedBy = markedBy.orEmpty(),
        updatedAt = updatedAt?.toLocalDateTime()
    )
}

fun AttendanceRecord.toFirestoreMap(): Map<String, Any?> = mapOf(
    "employeeId" to employeeId,
    "employeeCode" to employeeCode,
    "employeeName" to employeeName,
    "department" to department?.name,
    "roleName" to roleName,
    "date" to date.toString(),
    "status" to status.firestoreValue,
    "checkIn" to checkIn.ifBlank { null },
    "checkOut" to checkOut.ifBlank { null },
    "halfDay" to halfDay,
    "markedBy" to markedBy.ifBlank { null },
    "updatedAt" to Timestamp.now()
)
