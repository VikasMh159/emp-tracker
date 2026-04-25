package com.ept.tracker.domain.repository

import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.EmployeeFilter
import com.ept.tracker.domain.model.EmployeeStats
import com.ept.tracker.domain.model.AppNotification
import com.ept.tracker.domain.model.PerformanceEvaluation
import com.ept.tracker.domain.model.ReportFilter
import com.ept.tracker.domain.model.RoleDistribution
import com.ept.tracker.domain.model.StatsDashboard
import com.ept.tracker.domain.model.Task
import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

sealed class Resource<out T> {
    data class Success<T>(val data: T) : Resource<T>()
    data class Error(val message: String, val exception: Throwable? = null) : Resource<Nothing>()
    object Loading : Resource<Nothing>()

    val isSuccess get() = this is Success
    val isError get() = this is Error
    val isLoading get() = this is Loading

    fun getOrNull(): T? = (this as? Success)?.data
}

interface AuthRepository {
    val isLoggedIn: Boolean
    val currentUserId: String?
    val currentUser: Flow<Employee?>
    suspend fun login(email: String, password: String, selectedRole: UserRole): Resource<Employee>
    suspend fun refreshCurrentUser(): Resource<Employee>
    suspend fun logout()
    fun getAuthState(): Flow<Boolean>
}

interface EmployeeRepository {
    fun getEmployees(filter: EmployeeFilter): Flow<Resource<List<Employee>>>
    suspend fun getEmployeeById(id: String): Resource<Employee>
    suspend fun addEmployee(employee: Employee): Resource<String>
    suspend fun updateEmployee(employee: Employee): Resource<Unit>
    suspend fun deleteEmployee(id: String): Resource<Unit>
    suspend fun isEmployeeIdUnique(employeeId: String, excludeDocId: String? = null): Boolean
    suspend fun uploadProfileImage(employeeId: String, imageBytes: ByteArray): Resource<String>
    suspend fun getManagedEmployees(managerId: String): Resource<List<Employee>>
}

interface TaskRepository {
    fun getTasksByEmployee(employeeId: String): Flow<Resource<List<Task>>>
    fun getAllTasks(): Flow<Resource<List<Task>>>
    suspend fun getTaskById(id: String): Resource<Task>
    suspend fun addTask(task: Task): Resource<String>
    suspend fun updateTask(task: Task): Resource<Unit>
    suspend fun updateTaskStatus(taskId: String, status: TaskStatus): Resource<Unit>
    suspend fun deleteTask(id: String): Resource<Unit>
}

interface PerformanceRepository {
    fun getEvaluationsByEmployee(employeeId: String): Flow<Resource<List<PerformanceEvaluation>>>
    fun getAllEvaluations(): Flow<Resource<List<PerformanceEvaluation>>>
    suspend fun addEvaluation(evaluation: PerformanceEvaluation): Resource<String>
    suspend fun updateEvaluation(evaluation: PerformanceEvaluation): Resource<Unit>
    suspend fun deleteEvaluation(id: String): Resource<Unit>
}

interface AnalyticsRepository {
    suspend fun getEmployeeStats(): Resource<List<EmployeeStats>>
    suspend fun getLeaderboard(limit: Int = 5): Resource<List<EmployeeStats>>
    suspend fun getRoleDistribution(): Resource<List<RoleDistribution>>
    suspend fun getStatsDashboard(limit: Int = 5): Resource<StatsDashboard>
}

interface ReportRepository {
    suspend fun generateReport(filter: ReportFilter): Resource<String>
}

interface NotificationRepository {
    fun getNotifications(): Flow<Resource<List<AppNotification>>>
    suspend fun markAsRead(id: String): Resource<Unit>
    suspend fun syncCurrentUserFcmToken(): Resource<Unit>
}
