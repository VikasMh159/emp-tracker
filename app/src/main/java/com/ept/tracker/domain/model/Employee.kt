package com.ept.tracker.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

enum class Gender { Male, Female, Other }

enum class AttendanceStatus(
    val firestoreValue: String,
    val displayName: String
) {
    PRESENT("present", "Present"),
    LATE("late", "Late"),
    ABSENT("absent", "Absent"),
    HALF_DAY("half day", "Half Day");

    companion object {
        fun fromValue(value: String): AttendanceStatus {
            val normalized = value.trim().lowercase().replace("_", " ").replace("-", " ")
            return entries.firstOrNull { status ->
                status.firestoreValue == normalized ||
                    status.displayName.lowercase() == normalized ||
                    status.name.lowercase().replace("_", " ") == normalized ||
                    status.firestoreValue.replace(" ", "") == normalized.replace(" ", "")
            } ?: PRESENT
        }
    }
}

enum class RbacRole { admin, employee }

data class Employee(
    val id: String = "",
    val employeeId: String = "",
    val name: String = "",
    val department: Department = Department.ENGINEERING,
    val role: String = "",
    val accessRole: UserRole = UserRole.EMPLOYEE,
    val managerId: String? = null,
    val leaderId: String = "",
    val isTeamLeader: Boolean = false,
    val joiningDate: LocalDate = LocalDate.fromEpochDays(0),
    val email: String = "",
    val contact: String = "",
    val gender: Gender = Gender.Other,
    val profileImageUrl: String? = null,
    val avatar: String = "",
    val rbacRole: RbacRole = accessRole.toRbacRole(),
    val attendanceStatus: AttendanceStatus = AttendanceStatus.PRESENT,
    val isActive: Boolean = true,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null
)

val Employee.isAdmin: Boolean
    get() = accessRole == UserRole.ADMIN

val Employee.isManagerLike: Boolean
    get() = accessRole.isManagerLike

val Employee.canAssignTasks: Boolean
    get() = accessRole.canAssignTasks

val Employee.effectiveLeaderId: String
    get() = leaderId.ifBlank { managerId.orEmpty() }

val Employee.effectiveAvatar: String?
    get() = profileImageUrl ?: avatar.takeIf { it.isNotBlank() }

val Employee.isEffectiveTeamLeader: Boolean
    get() = isTeamLeader || accessRole == UserRole.TEAM_LEADER

fun UserRole.toRbacRole(): RbacRole = when (this) {
    UserRole.ADMIN -> RbacRole.admin
    else -> RbacRole.employee
}

fun Employee.accessibleEmployeeIds(employees: List<Employee>): Set<String> {
    if (isAdmin) {
        return employees
            .map(Employee::id)
            .filter { it.isNotBlank() }
            .toSet() + id
    }
    if (!isManagerLike) return setOf(id)

    val queue = ArrayDeque<String>()
    val accessible = mutableSetOf<String>()

    if (id.isNotBlank()) {
        queue.add(id)
        accessible.add(id)
    }

    while (queue.isNotEmpty()) {
        val currentId = queue.removeFirst()
        employees
            .asSequence()
            .filter { employee ->
                employee.id.isNotBlank() &&
                    (
                        employee.managerId == currentId ||
                            employee.leaderId == currentId
                        )
            }
            .forEach { employee ->
                if (accessible.add(employee.id)) {
                    queue.add(employee.id)
                }
            }
    }

    return accessible
}

fun Employee.canAccessEmployee(targetId: String, employees: List<Employee>): Boolean =
    targetId in accessibleEmployeeIds(employees)
