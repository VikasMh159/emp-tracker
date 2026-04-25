package com.ept.tracker.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

enum class UserRole(
    val firestoreValue: String,
    val displayName: String
) {
    ADMIN("admin", "Admin"),
    MANAGER("manager", "Manager"),
    TEAM_LEADER("teamleader", "Team Leader"),
    HR_MANAGER("hr", "HR Manager"),
    EMPLOYEE("employee", "Employee");

    val isManagerLike: Boolean
        get() = this == ADMIN || this == MANAGER || this == TEAM_LEADER || this == HR_MANAGER

    val canAssignTasks: Boolean
        get() = isManagerLike

    val canViewReports: Boolean
        get() = isManagerLike

    val canManageUsers: Boolean
        get() = isManagerLike

    val canViewAnalytics: Boolean
        get() = isManagerLike

    companion object {
        fun fromValue(value: String): UserRole =
            if (value.equals("super_admin", ignoreCase = true)) ADMIN else
            entries.firstOrNull {
                it.firestoreValue.equals(value, ignoreCase = true) ||
                    it.name.equals(value, ignoreCase = true)
            } ?: EMPLOYEE
    }
}

enum class Department(val displayName: String) {
    ENGINEERING("Engineering"),
    PRODUCT("Product"),
    DESIGN("Design"),
    MARKETING("Marketing"),
    SALES("Sales"),
    OPERATIONS("Operations"),
    HR("Human Resources"),
    FINANCE("Finance"),
    LEGAL("Legal"),
    CUSTOMER_SUCCESS("Customer Success");

    companion object {
        fun fromString(value: String): Department =
            entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) ||
                    it.displayName.equals(value, ignoreCase = true)
            } ?: ENGINEERING
    }
}

data class Task(
    val id: String = "",
    val taskId: String = "",
    val employeeId: String = "",
    val title: String = "",
    val description: String = "",
    val details: String = "",
    val targetRole: String = "All",
    val assignedTo: String = "",
    val assignedToName: String = "",
    val assignedBy: String = "",
    val assignedByName: String = "",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val assignedDate: LocalDate? = null,
    val deadline: LocalDateTime? = null,
    val status: TaskStatus = TaskStatus.PENDING,
    val timestamp: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null
)

enum class TaskPriority(val displayName: String, val weight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3);

    companion object {
        fun fromString(value: String): TaskPriority =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

enum class TaskStatus(val displayName: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    REVIEWED("Reviewed");

    companion object {
        fun fromString(value: String): TaskStatus =
            entries.firstOrNull { it.name == value } ?: PENDING
    }
}

data class PerformanceEvaluation(
    val id: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val department: Department = Department.ENGINEERING,
    val qualityOfWork: Int = 0,
    val timeliness: Int = 0,
    val attendance: Int = 0,
    val communication: Int = 0,
    val innovation: Int = 0,
    val overallRating: Float = 0f,
    val remarks: String = "",
    val evaluatedBy: String = "",
    val evaluatedAt: LocalDateTime? = null,
    val period: String = ""
) {
    companion object {
        fun computeOverall(q: Int, t: Int, a: Int, c: Int, i: Int): Float =
            (q + t + a + c + i) / 5f
    }
}

data class EmployeeStats(
    val employeeId: String = "",
    val employeeName: String = "",
    val role: UserRole = UserRole.EMPLOYEE,
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val taskCompletionRate: Float = 0f
)

data class DepartmentStats(
    val department: Department = Department.ENGINEERING,
    val averageRating: Float = 0f,
    val employeeCount: Int = 0
)

data class MonthlyTrend(
    val month: String = "",
    val averageRating: Float = 0f,
    val totalEvaluations: Int = 0
)

data class RoleDistribution(
    val roleName: String = "",
    val count: Int = 0
)

data class StatsDashboard(
    val performanceMetrics: List<EmployeeStats> = emptyList(),
    val leaderboard: List<EmployeeStats> = emptyList(),
    val roleDistribution: List<RoleDistribution> = emptyList(),
    val employeeRoleDistribution: List<RoleDistribution> = emptyList(),
    val staffRoleDistribution: List<RoleDistribution> = emptyList(),
    val totalUsers: Int = 0,
    val totalCompletedTasks: Int = 0
)

data class EmployeeFilter(
    val query: String = "",
    val department: Department? = null,
    val isActive: Boolean? = null
)

data class ReportFilter(
    val department: Department? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val minRating: Float? = null,
    val maxRating: Float? = null,
    val format: String = "CSV"
)
