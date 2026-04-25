package com.ept.tracker.presentation.state

import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.AttendanceRecord
import com.ept.tracker.domain.model.AppNotification
import com.ept.tracker.domain.model.Department
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.EmployeeStats
import com.ept.tracker.domain.model.PerformanceEvaluation
import com.ept.tracker.domain.model.RoleDistribution
import com.ept.tracker.domain.model.Task
import com.ept.tracker.domain.model.TaskPriority
import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.model.UserRole

enum class DirectorySection {
    ALL,
    STAFF,
    EMPLOYEES
}

sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()

    val isLoading get() = this is Loading
    val isSuccess get() = this is Success
    val isError get() = this is Error

    fun getOrNull(): T? = (this as? Success)?.data
}

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val selectedRole: UserRole? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val roleError: String? = null,
    val isLoading: Boolean = false,
    val isPasswordVisible: Boolean = false,
    val loginResult: UiState<Employee> = UiState.Idle
)

data class EmployeeListUiState(
    val employees: List<Employee> = emptyList(),
    val currentUser: Employee? = null,
    val canManageUsers: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val addState: UiState<String> = UiState.Idle,
    val searchQuery: String = "",
    val selectedDepartment: Department? = null,
    val selectedSection: DirectorySection = DirectorySection.STAFF,
    val selectedRole: UserRole? = null,
    val selectedRoleName: String? = null,
    val showDeleteDialog: Boolean = false,
    val employeeToDelete: Employee? = null,
    val deleteState: UiState<Unit> = UiState.Idle
)

data class EmployeeFormUiState(
    val name: String = "",
    val employeeId: String = "",
    val department: Department = Department.ENGINEERING,
    val role: String = "",
    val accessRole: UserRole = UserRole.EMPLOYEE,
    val managerId: String? = null,
    val joiningDateText: String = "",
    val email: String = "",
    val contact: String = "",
    val profileImageUri: android.net.Uri? = null,
    val profileImageUrl: String? = null,
    val attendanceStatus: AttendanceStatus = AttendanceStatus.PRESENT,
    val nameError: String? = null,
    val employeeIdError: String? = null,
    val roleError: String? = null,
    val joiningDateError: String? = null,
    val emailError: String? = null,
    val contactError: String? = null,
    val isLoading: Boolean = false,
    val saveResult: UiState<String> = UiState.Idle,
    val isEditing: Boolean = false
)

data class TaskListUiState(
    val tasks: List<Task> = emptyList(),
    val currentUser: Employee? = null,
    val canAssignTasks: Boolean = false,
    val canDeleteTasks: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val statusFilter: TaskStatus? = null,
    val roleFilter: UserRole? = null
)

data class TaskFormUiState(
    val title: String = "",
    val description: String = "",
    val details: String = "",
    val targetRole: String = "All",
    val assignedDateText: String = "",
    val assignedTo: String = "",
    val assignedToName: String = "",
    val availableEmployees: List<Employee> = emptyList(),
    val currentUser: Employee? = null,
    val canAssignTasks: Boolean = false,
    val deadlineDateText: String = "",
    val deadlineTimeText: String = "",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.PENDING,
    val titleError: String? = null,
    val descriptionError: String? = null,
    val deadlineError: String? = null,
    val assigneeError: String? = null,
    val isLoading: Boolean = false,
    val saveResult: UiState<String> = UiState.Idle,
    val isEditing: Boolean = false
)

data class PerformanceUiState(
    val evaluations: List<PerformanceEvaluation> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

data class EvaluationFormUiState(
    val employeeId: String = "",
    val employeeName: String = "",
    val department: Department = Department.ENGINEERING,
    val qualityOfWork: Int = 3,
    val timeliness: Int = 3,
    val attendance: Int = 3,
    val communication: Int = 3,
    val innovation: Int = 3,
    val remarks: String = "",
    val period: String = "",
    val remarksError: String? = null,
    val scoreError: String? = null,
    val isLoading: Boolean = false,
    val saveResult: UiState<String> = UiState.Idle
) {
    val overallRating: Float
        get() = PerformanceEvaluation.computeOverall(qualityOfWork, timeliness, attendance, communication, innovation)
}

data class AnalyticsUiState(
    val currentUser: Employee? = null,
    val performanceMetrics: List<EmployeeStats> = emptyList(),
    val leaderboard: List<EmployeeStats> = emptyList(),
    val roleDistribution: List<RoleDistribution> = emptyList(),
    val employeeRoleDistribution: List<RoleDistribution> = emptyList(),
    val staffRoleDistribution: List<RoleDistribution> = emptyList(),
    val totalUsers: Int = 0,
    val totalCompletedTasks: Int = 0,
    val canViewAnalytics: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class DashboardPerformer(
    val employeeId: String = "",
    val name: String = "",
    val role: UserRole = UserRole.EMPLOYEE,
    val roleName: String = "",
    val department: Department = Department.ENGINEERING,
    val rating: Float = 0f
)

data class DashboardUiState(
    val currentUser: Employee? = null,
    val teamCount: Int = 0,
    val teamLeaderCount: Int = 0,
    val workingEmployeeCount: Int = 0,
    val tasksCount: Int = 0,
    val pendingCount: Int = 0,
    val activeCount: Int = 0,
    val doneCount: Int = 0,
    val completionRate: Float = 0f,
    val topPerformers: List<DashboardPerformer> = emptyList(),
    val canAssignTasks: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null
)

data class AttendanceUiState(
    val currentUser: Employee? = null,
    val employees: List<Employee> = emptyList(),
    val records: List<AttendanceRecord> = emptyList(),
    val availableDates: List<kotlinx.datetime.LocalDate> = emptyList(),
    val selectedDate: kotlinx.datetime.LocalDate? = null,
    val selectedDateText: String = "",
    val searchQuery: String = "",
    val statusFilter: AttendanceStatus? = null,
    val canManageAttendance: Boolean = false,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val generatedFilePath: String? = null,
    val error: String? = null
)

data class ReportUiState(
    val selectedDepartment: Department? = null,
    val exportFormat: String = "CSV",
    val startDateText: String = "",
    val endDateText: String = "",
    val minRating: Float = 1f,
    val maxRating: Float = 5f,
    val isLoading: Boolean = false,
    val generatedFilePath: String? = null,
    val error: String? = null
)

data class NotificationUiState(
    val notifications: List<AppNotification> = emptyList(),
    val unreadCount: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
)
