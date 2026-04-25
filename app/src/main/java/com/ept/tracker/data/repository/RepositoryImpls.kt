package com.ept.tracker.data.repository

import com.ept.tracker.data.datasource.EmployeeDataSource
import com.ept.tracker.data.datasource.FirebaseAuthDataSource
import com.ept.tracker.data.datasource.NotificationDataSource
import com.ept.tracker.data.datasource.PerformanceDataSource
import com.ept.tracker.data.datasource.TaskDataSource
import com.ept.tracker.domain.model.AppNotification
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.EmployeeFilter
import com.ept.tracker.domain.model.EmployeeStats
import com.ept.tracker.domain.model.RoleDistribution
import com.ept.tracker.domain.model.StatsDashboard
import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.domain.model.isAdmin
import com.ept.tracker.domain.model.isManagerLike
import com.ept.tracker.domain.repository.AnalyticsRepository
import com.ept.tracker.domain.repository.AuthRepository
import com.ept.tracker.domain.repository.EmployeeRepository
import com.ept.tracker.domain.repository.NotificationRepository
import com.ept.tracker.domain.repository.PerformanceRepository
import com.ept.tracker.domain.repository.ReportRepository
import com.ept.tracker.domain.repository.Resource
import com.ept.tracker.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

private const val DEFAULT_EMPLOYEE_RATING = 1f

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authDataSource: FirebaseAuthDataSource
) : AuthRepository {
    override val isLoggedIn: Boolean get() = authDataSource.isLoggedIn
    override val currentUserId: String? get() = authDataSource.currentUserId
    override val currentUser: Flow<Employee?> get() = authDataSource.currentUser

    override suspend fun login(email: String, password: String, selectedRole: UserRole): Resource<Employee> =
        authDataSource.login(email, password, selectedRole)

    override suspend fun refreshCurrentUser(): Resource<Employee> = authDataSource.refreshCurrentUser()

    override suspend fun logout() = authDataSource.logout()

    override fun getAuthState(): Flow<Boolean> = authDataSource.getAuthState()
}

@Singleton
class EmployeeRepositoryImpl @Inject constructor(
    private val dataSource: EmployeeDataSource
) : EmployeeRepository {

    override fun getEmployees(filter: EmployeeFilter): Flow<Resource<List<Employee>>> =
        dataSource.getEmployees(filter)

    override suspend fun getEmployeeById(id: String): Resource<Employee> =
        dataSource.getEmployeeById(id)

    override suspend fun addEmployee(employee: Employee): Resource<String> =
        dataSource.addEmployee(employee)

    override suspend fun updateEmployee(employee: Employee): Resource<Unit> =
        dataSource.updateEmployee(employee)

    override suspend fun deleteEmployee(id: String): Resource<Unit> =
        dataSource.deleteEmployee(id)

    override suspend fun isEmployeeIdUnique(employeeId: String, excludeDocId: String?): Boolean =
        dataSource.isEmployeeIdUnique(employeeId, excludeDocId)

    override suspend fun uploadProfileImage(employeeId: String, imageBytes: ByteArray): Resource<String> =
        dataSource.uploadProfileImage(employeeId, imageBytes)

    override suspend fun getManagedEmployees(managerId: String): Resource<List<Employee>> =
        dataSource.getManagedEmployees(managerId)
}

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val dataSource: TaskDataSource
) : TaskRepository {

    override fun getTasksByEmployee(employeeId: String): Flow<Resource<List<com.ept.tracker.domain.model.Task>>> =
        dataSource.getTasksByEmployee(employeeId)

    override fun getAllTasks(): Flow<Resource<List<com.ept.tracker.domain.model.Task>>> =
        dataSource.getAllTasks()

    override suspend fun getTaskById(id: String): Resource<com.ept.tracker.domain.model.Task> =
        dataSource.getTaskById(id)

    override suspend fun addTask(task: com.ept.tracker.domain.model.Task): Resource<String> =
        dataSource.addTask(task)

    override suspend fun updateTask(task: com.ept.tracker.domain.model.Task): Resource<Unit> =
        dataSource.updateTask(task)

    override suspend fun updateTaskStatus(taskId: String, status: TaskStatus): Resource<Unit> =
        dataSource.updateTaskStatus(taskId, status)

    override suspend fun deleteTask(id: String): Resource<Unit> =
        dataSource.deleteTask(id)
}

@Singleton
class PerformanceRepositoryImpl @Inject constructor(
    private val dataSource: PerformanceDataSource
) : PerformanceRepository {

    override fun getEvaluationsByEmployee(employeeId: String) = dataSource.getEvaluationsByEmployee(employeeId)

    override fun getAllEvaluations() = dataSource.getAllEvaluations()

    override suspend fun addEvaluation(evaluation: com.ept.tracker.domain.model.PerformanceEvaluation) =
        dataSource.addEvaluation(evaluation)

    override suspend fun updateEvaluation(evaluation: com.ept.tracker.domain.model.PerformanceEvaluation) =
        dataSource.updateEvaluation(evaluation)

    override suspend fun deleteEvaluation(id: String) = dataSource.deleteEvaluation(id)
}

@Singleton
class AnalyticsRepositoryImpl @Inject constructor(
    private val performanceDataSource: PerformanceDataSource,
    private val employeeDataSource: EmployeeDataSource,
    private val authDataSource: FirebaseAuthDataSource
) : AnalyticsRepository {

    private suspend fun <T> Flow<Resource<T>>.firstResolved(): Resource<T> =
        filterNot { it is Resource.Loading }.first()

    private suspend fun accessibleEmployees(): List<Employee> {
        val viewer = authDataSource.currentUser.value ?: return emptyList()
        return when {
            viewer.isAdmin -> employeeDataSource.getAllActiveEmployeesOnce().getOrNull().orEmpty()
            viewer.isManagerLike -> employeeDataSource.getManagedEmployees(viewer.id).getOrNull().orEmpty()
            else -> listOf(viewer)
        }
    }

    private fun buildRoleDistribution(employees: List<Employee>): List<RoleDistribution> {
        return employees
            .map { employee ->
                employee.role.trim().ifBlank { employee.accessRole.displayName }
            }
            .groupingBy { it.lowercase() }
            .eachCount()
            .map { (normalizedRole, count) ->
                val roleName = employees.firstOrNull {
                    it.role.trim().ifBlank { it.accessRole.displayName }.equals(normalizedRole, ignoreCase = true)
                }?.role?.trim().orEmpty().ifBlank {
                    employees.firstOrNull {
                        it.accessRole.displayName.equals(normalizedRole, ignoreCase = true)
                    }?.accessRole?.displayName ?: normalizedRole
                }
                RoleDistribution(
                    roleName = roleName,
                    count = count
                )
            }
            .sortedWith(
                compareByDescending<RoleDistribution> { it.count }
                    .thenBy { it.roleName.lowercase() }
            )
    }

    private suspend fun buildStatsDashboard(limit: Int): Resource<StatsDashboard> {
        return try {
            val employees = accessibleEmployees()
            val employeeIds = employees.map { it.id }.toSet()

            val evaluationsResult = performanceDataSource.getAllEvaluations().firstResolved()
            if (evaluationsResult is Resource.Error) return Resource.Error(evaluationsResult.message, evaluationsResult.exception)
            val evaluations = (evaluationsResult as Resource.Success).data.filter { it.employeeId in employeeIds }
            val latestRatings = evaluations
                .groupBy { it.employeeId }
                .mapValues { (_, items) ->
                    items.maxByOrNull {
                        it.evaluatedAt ?: LocalDateTime.parse("1970-01-01T00:00:00")
                    }?.overallRating ?: DEFAULT_EMPLOYEE_RATING
                }

            val performanceMetrics = employees.map { employee ->
                val rating = latestRatings[employee.id] ?: DEFAULT_EMPLOYEE_RATING

                EmployeeStats(
                    employeeId = employee.id,
                    employeeName = employee.name,
                    role = employee.accessRole,
                    completedTasks = rating.toInt(),
                    totalTasks = 5,
                    taskCompletionRate = (rating / 5f * 100f).coerceIn(0f, 100f)
                )
            }.sortedWith(
                compareByDescending<EmployeeStats> { it.taskCompletionRate }
                    .thenBy { it.employeeName.lowercase() }
            )

            val roleDistribution = buildRoleDistribution(employees)
            val employeeRoleDistribution = buildRoleDistribution(
                employees.filter { it.accessRole == UserRole.EMPLOYEE }
            )
            val staffRoleDistribution = buildRoleDistribution(
                employees.filter { it.accessRole != UserRole.EMPLOYEE }
            )

            Resource.Success(
                StatsDashboard(
                    performanceMetrics = performanceMetrics,
                    leaderboard = performanceMetrics.take(limit),
                    roleDistribution = roleDistribution,
                    employeeRoleDistribution = employeeRoleDistribution,
                    staffRoleDistribution = staffRoleDistribution,
                    totalUsers = employees.size,
                    totalCompletedTasks = evaluations.size
                )
            )
        } catch (e: Exception) {
            Resource.Error("Failed to compute stats: ${e.message}", e)
        }
    }

    override suspend fun getEmployeeStats(): Resource<List<EmployeeStats>> {
        return when (val dashboard = buildStatsDashboard(limit = 5)) {
            is Resource.Success -> Resource.Success(dashboard.data.performanceMetrics)
            is Resource.Error -> dashboard
            Resource.Loading -> Resource.Loading
        }
    }

    override suspend fun getLeaderboard(limit: Int): Resource<List<EmployeeStats>> {
        return when (val dashboard = buildStatsDashboard(limit = limit)) {
            is Resource.Success -> Resource.Success(dashboard.data.leaderboard)
            is Resource.Error -> dashboard
            Resource.Loading -> Resource.Loading
        }
    }

    override suspend fun getRoleDistribution(): Resource<List<RoleDistribution>> {
        return when (val dashboard = buildStatsDashboard(limit = 5)) {
            is Resource.Success -> Resource.Success(dashboard.data.roleDistribution)
            is Resource.Error -> dashboard
            Resource.Loading -> Resource.Loading
        }
    }

    override suspend fun getStatsDashboard(limit: Int): Resource<StatsDashboard> {
        return buildStatsDashboard(limit)
    }
}

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val dataSource: NotificationDataSource
) : NotificationRepository {

    override fun getNotifications() = dataSource.getNotifications()

    override suspend fun markAsRead(id: String): Resource<Unit> =
        dataSource.markAsRead(id)

    override suspend fun syncCurrentUserFcmToken(): Resource<Unit> =
        dataSource.syncCurrentUserFcmToken()
}
