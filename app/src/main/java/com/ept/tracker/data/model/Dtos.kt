package com.ept.tracker.data.model

import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Department
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.Gender
import com.ept.tracker.domain.model.PerformanceEvaluation
import com.ept.tracker.domain.model.RbacRole
import com.ept.tracker.domain.model.Task
import com.ept.tracker.domain.model.TaskPriority
import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.domain.model.effectiveLeaderId
import com.ept.tracker.domain.model.isEffectiveTeamLeader
import com.google.firebase.Timestamp
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.util.Date

data class EmployeeDto(
    val employeeId: String = "",
    val name: String = "",
    val department: String = "",
    val role: String = "",
    val accessRole: String = UserRole.EMPLOYEE.firestoreValue,
    val managerId: String? = null,
    val leaderId: String? = null,
    val isTeamLeader: Boolean = false,
    val joiningDate: Timestamp? = null,
    val email: String = "",
    val contact: String = "",
    val gender: String = Gender.Other.name,
    val profileImageUrl: String? = null,
    val avatar: String? = null,
    val rbacRole: String = RbacRole.employee.name,
    val status: String = AttendanceStatus.PRESENT.firestoreValue,
    val isActive: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(documentId: String): Employee = Employee(
        id = documentId,
        employeeId = employeeId,
        name = name,
        department = Department.fromString(department),
        role = role,
        accessRole = UserRole.fromValue(accessRole),
        managerId = managerId,
        leaderId = leaderId ?: managerId.orEmpty(),
        isTeamLeader = isTeamLeader,
        joiningDate = joiningDate?.toLocalDate() ?: LocalDate.fromEpochDays(0),
        email = email,
        contact = contact,
        gender = Gender.entries.firstOrNull { it.name.equals(gender, ignoreCase = true) } ?: Gender.Other,
        profileImageUrl = profileImageUrl,
        avatar = avatar ?: profileImageUrl.orEmpty(),
        rbacRole = RbacRole.entries.firstOrNull { it.name.equals(rbacRole, ignoreCase = true) } ?: RbacRole.employee,
        attendanceStatus = AttendanceStatus.fromValue(status),
        isActive = isActive,
        createdAt = createdAt?.toLocalDateTime(),
        updatedAt = updatedAt?.toLocalDateTime()
    )
}

fun Employee.toFirestoreMap(): Map<String, Any?> = mapOf(
    "employeeId" to employeeId,
    "name" to name,
    "department" to department.name,
    "role" to role,
    "accessRole" to accessRole.firestoreValue,
    "managerId" to managerId,
    "leaderId" to effectiveLeaderId,
    "isTeamLeader" to isEffectiveTeamLeader,
    "joiningDate" to joiningDate.toTimestamp(),
    "email" to email,
    "contact" to contact,
    "gender" to gender.name,
    "profileImageUrl" to profileImageUrl,
    "avatar" to avatar.ifBlank { profileImageUrl.orEmpty() },
    "rbacRole" to rbacRole.name,
    "status" to attendanceStatus.firestoreValue,
    "isActive" to isActive,
    "updatedAt" to Timestamp.now()
)

data class TaskDto(
    val taskId: String = "",
    val title: String = "",
    val description: String = "",
    val assignedTo: String = "",
    val assignedToName: String = "",
    val assignedBy: String = "",
    val assignedByName: String = "",
    val priority: String = "",
    val deadline: Timestamp? = null,
    val status: String = "",
    val timestamp: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(documentId: String): Task = Task(
        id = documentId,
        taskId = taskId,
        employeeId = assignedTo,
        title = title,
        description = description,
        details = description,
        targetRole = "All",
        assignedTo = assignedTo,
        assignedToName = assignedToName,
        assignedBy = assignedBy,
        assignedByName = assignedByName,
        priority = TaskPriority.fromString(priority),
        assignedDate = timestamp?.toLocalDateTime()?.date,
        deadline = deadline?.toLocalDateTime(),
        status = TaskStatus.fromString(status),
        timestamp = timestamp?.toLocalDateTime(),
        updatedAt = updatedAt?.toLocalDateTime()
    )
}

fun Task.toFirestoreMap(): Map<String, Any?> = mapOf(
    "taskId" to taskId,
    "title" to title,
    "description" to details.ifBlank { description },
    "assignedTo" to assignedTo,
    "assignedToName" to assignedToName,
    "assignedBy" to assignedBy,
    "assignedByName" to assignedByName,
    "priority" to priority.name,
    "deadline" to deadline?.toTimestamp(),
    "status" to status.name,
    "timestamp" to (timestamp ?: LocalDateTime.parse("1970-01-01T00:00:00")).toTimestamp(),
    "updatedAt" to Timestamp.now()
)

data class PerformanceDto(
    val employeeId: String = "",
    val employeeName: String = "",
    val department: String = "",
    val qualityOfWork: Int = 0,
    val timeliness: Int = 0,
    val attendance: Int = 0,
    val communication: Int = 0,
    val innovation: Int = 0,
    val overallRating: Float = 0f,
    val remarks: String = "",
    val evaluatedBy: String = "",
    val evaluatedAt: Timestamp? = null,
    val period: String = ""
) {
    fun toDomain(documentId: String): PerformanceEvaluation = PerformanceEvaluation(
        id = documentId,
        employeeId = employeeId,
        employeeName = employeeName,
        department = Department.fromString(department),
        qualityOfWork = qualityOfWork,
        timeliness = timeliness,
        attendance = attendance,
        communication = communication,
        innovation = innovation,
        overallRating = overallRating,
        remarks = remarks,
        evaluatedBy = evaluatedBy,
        evaluatedAt = evaluatedAt?.toLocalDateTime(),
        period = period
    )
}

fun PerformanceEvaluation.toFirestoreMap(): Map<String, Any?> = mapOf(
    "employeeId" to employeeId,
    "employeeName" to employeeName,
    "department" to department.name,
    "qualityOfWork" to qualityOfWork,
    "timeliness" to timeliness,
    "attendance" to attendance,
    "communication" to communication,
    "innovation" to innovation,
    "overallRating" to overallRating,
    "remarks" to remarks,
    "evaluatedBy" to evaluatedBy,
    "evaluatedAt" to Timestamp.now(),
    "period" to period
)

fun Timestamp.toLocalDateTime(): LocalDateTime {
    val instant = Instant.fromEpochMilliseconds(toDate().time)
    return instant.toLocalDateTime(TimeZone.currentSystemDefault())
}

fun Timestamp.toLocalDate(): LocalDate = toLocalDateTime().date

fun LocalDateTime.toTimestamp(): Timestamp {
    val instant = toInstant(TimeZone.currentSystemDefault())
    return Timestamp(Date(instant.toEpochMilliseconds()))
}

fun LocalDate.toTimestamp(): Timestamp {
    val instant = atStartOfDayIn(TimeZone.currentSystemDefault())
    return Timestamp(Date(instant.toEpochMilliseconds()))
}
