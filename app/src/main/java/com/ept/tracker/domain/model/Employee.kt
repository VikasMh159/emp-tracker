package com.ept.tracker.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

enum class Gender { Male, Female, Other }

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
