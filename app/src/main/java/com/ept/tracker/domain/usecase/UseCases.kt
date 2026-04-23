package com.ept.tracker.domain.usecase

import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.EmployeeFilter
import com.ept.tracker.domain.model.PerformanceEvaluation
import com.ept.tracker.domain.model.ReportFilter
import com.ept.tracker.domain.model.Task
import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.domain.repository.AnalyticsRepository
import com.ept.tracker.domain.repository.AuthRepository
import com.ept.tracker.domain.repository.EmployeeRepository
import com.ept.tracker.domain.repository.PerformanceRepository
import com.ept.tracker.domain.repository.ReportRepository
import com.ept.tracker.domain.repository.Resource
import com.ept.tracker.domain.repository.TaskRepository
import com.ept.tracker.domain.validator.AuthValidator
import com.ept.tracker.domain.validator.EmployeeValidator
import com.ept.tracker.domain.validator.PerformanceValidator
import com.ept.tracker.domain.validator.TaskValidator
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val validator: AuthValidator
) {
    suspend operator fun invoke(email: String, password: String, selectedRole: UserRole): Resource<Employee> {
        val emailResult = validator.validateIdentifier(email)
        if (!emailResult.isValid) return Resource.Error(emailResult.errorOrNull!!)

        val passwordResult = validator.validatePassword(password)
        if (!passwordResult.isValid) return Resource.Error(passwordResult.errorOrNull!!)

        return authRepository.login(email, password, selectedRole)
    }
}

class GetAuthStateUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<Boolean> = authRepository.getAuthState()
}

class GetCurrentUserUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<Employee?> = authRepository.currentUser
}

class GetEmployeesUseCase @Inject constructor(
    private val employeeRepository: EmployeeRepository
) {
    operator fun invoke(filter: EmployeeFilter = EmployeeFilter()): Flow<Resource<List<Employee>>> =
        employeeRepository.getEmployees(filter)
}

class GetEmployeeByIdUseCase @Inject constructor(
    private val employeeRepository: EmployeeRepository
) {
    suspend operator fun invoke(id: String): Resource<Employee> =
        employeeRepository.getEmployeeById(id)
}

class AddEmployeeUseCase @Inject constructor(
    private val employeeRepository: EmployeeRepository,
    private val validator: EmployeeValidator
) {
    suspend operator fun invoke(employee: Employee): Resource<String> {
        val validations = listOf(
            validator.validateName(employee.name),
            validator.validateEmployeeId(employee.employeeId),
            validator.validateRole(employee.role),
            validator.validateEmail(employee.email),
            validator.validateContact(employee.contact),
            validator.validateJoiningDate(employee.joiningDate)
        )
        validations.firstOrNull { !it.isValid }?.let { return Resource.Error(it.errorOrNull!!) }
        val isUnique = employeeRepository.isEmployeeIdUnique(employee.employeeId)
        if (!isUnique) return Resource.Error("Employee ID '${employee.employeeId}' already exists")
        return employeeRepository.addEmployee(employee)
    }
}

class UpdateEmployeeUseCase @Inject constructor(
    private val employeeRepository: EmployeeRepository,
    private val validator: EmployeeValidator
) {
    suspend operator fun invoke(employee: Employee): Resource<Unit> {
        val validations = listOf(
            validator.validateName(employee.name),
            validator.validateEmployeeId(employee.employeeId),
            validator.validateRole(employee.role),
            validator.validateEmail(employee.email),
            validator.validateContact(employee.contact),
            validator.validateJoiningDate(employee.joiningDate)
        )
        validations.firstOrNull { !it.isValid }?.let { return Resource.Error(it.errorOrNull!!) }
        val isUnique = employeeRepository.isEmployeeIdUnique(employee.employeeId, employee.id)
        if (!isUnique) return Resource.Error("Employee ID '${employee.employeeId}' already exists")
        return employeeRepository.updateEmployee(employee)
    }
}

class DeleteEmployeeUseCase @Inject constructor(
    private val employeeRepository: EmployeeRepository
) {
    suspend operator fun invoke(id: String): Resource<Unit> = employeeRepository.deleteEmployee(id)
}

class GetTasksByEmployeeUseCase @Inject constructor(
    private val taskRepository: TaskRepository
) {
    operator fun invoke(employeeId: String): Flow<Resource<List<Task>>> =
        taskRepository.getTasksByEmployee(employeeId)
}

class GetAllTasksUseCase @Inject constructor(
    private val taskRepository: TaskRepository
) {
    operator fun invoke(): Flow<Resource<List<Task>>> = taskRepository.getAllTasks()
}

class GetTaskByIdUseCase @Inject constructor(
    private val taskRepository: TaskRepository
) {
    suspend operator fun invoke(id: String): Resource<Task> = taskRepository.getTaskById(id)
}

class AddTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val validator: TaskValidator
) {
    suspend operator fun invoke(task: Task): Resource<String> {
        val validations = listOf(
            validator.validateTitle(task.title),
            validator.validateDescription(task.description),
            validator.validateDeadline(task.deadline),
            validator.validateAssignee(task.assignedTo)
        )
        validations.firstOrNull { !it.isValid }?.let { return Resource.Error(it.errorOrNull!!) }
        return taskRepository.addTask(task)
    }
}

class UpdateTaskStatusUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val validator: TaskValidator
) {
    suspend operator fun invoke(taskId: String, current: TaskStatus, next: TaskStatus): Resource<Unit> {
        val result = validator.validateStatusTransition(current, next)
        if (!result.isValid) return Resource.Error(result.errorOrNull!!)
        return taskRepository.updateTaskStatus(taskId, next)
    }
}

class UpdateTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val validator: TaskValidator
) {
    suspend operator fun invoke(task: Task): Resource<Unit> {
        val validations = listOf(
            validator.validateTitle(task.title),
            validator.validateDescription(task.description),
            validator.validateDeadline(task.deadline),
            validator.validateAssignee(task.assignedTo)
        )
        validations.firstOrNull { !it.isValid }?.let { return Resource.Error(it.errorOrNull!!) }
        return taskRepository.updateTask(task)
    }
}

class DeleteTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository
) {
    suspend operator fun invoke(id: String): Resource<Unit> = taskRepository.deleteTask(id)
}

class GetEvaluationsByEmployeeUseCase @Inject constructor(
    private val performanceRepository: PerformanceRepository
) {
    operator fun invoke(employeeId: String): Flow<Resource<List<PerformanceEvaluation>>> =
        performanceRepository.getEvaluationsByEmployee(employeeId)
}

class GetAllEvaluationsUseCase @Inject constructor(
    private val performanceRepository: PerformanceRepository
) {
    operator fun invoke(): Flow<Resource<List<PerformanceEvaluation>>> =
        performanceRepository.getAllEvaluations()
}

class AddEvaluationUseCase @Inject constructor(
    private val performanceRepository: PerformanceRepository,
    private val validator: PerformanceValidator
) {
    suspend operator fun invoke(evaluation: PerformanceEvaluation): Resource<String> {
        val result = validator.validateAllScores(
            evaluation.qualityOfWork,
            evaluation.timeliness,
            evaluation.attendance,
            evaluation.communication,
            evaluation.innovation
        )
        if (!result.isValid) return Resource.Error(result.errorOrNull!!)
        val remarksResult = validator.validateRemarks(evaluation.remarks)
        if (!remarksResult.isValid) return Resource.Error(remarksResult.errorOrNull!!)
        return performanceRepository.addEvaluation(evaluation)
    }
}

class GetAnalyticsDashboardUseCase @Inject constructor(
    private val analyticsRepository: AnalyticsRepository
) {
    suspend fun getEmployeeStats() = analyticsRepository.getEmployeeStats()
    suspend fun getLeaderboard(limit: Int = 5) = analyticsRepository.getLeaderboard(limit)
    suspend fun getRoleDistribution() = analyticsRepository.getRoleDistribution()
    suspend fun getStatsDashboard(limit: Int = 5) = analyticsRepository.getStatsDashboard(limit)
}

class GenerateReportUseCase @Inject constructor(
    private val reportRepository: ReportRepository
) {
    suspend operator fun invoke(filter: ReportFilter): Resource<String> =
        reportRepository.generateReport(filter)
}
