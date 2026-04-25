package com.ept.tracker.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ept.tracker.domain.model.Department
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.EmployeeFilter
import com.ept.tracker.domain.model.EmployeeStats
import com.ept.tracker.domain.model.PerformanceEvaluation
import com.ept.tracker.domain.model.Task
import com.ept.tracker.domain.model.TaskPriority
import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.model.accessibleEmployeeIds
import com.ept.tracker.domain.model.canAssignTasks
import com.ept.tracker.domain.model.effectiveLeaderId
import com.ept.tracker.domain.model.isAdmin
import com.ept.tracker.domain.model.isEffectiveTeamLeader
import com.ept.tracker.domain.model.isManagerLike
import com.ept.tracker.domain.repository.AuthRepository
import com.ept.tracker.domain.repository.Resource
import com.ept.tracker.domain.usecase.AddEvaluationUseCase
import com.ept.tracker.domain.usecase.AddTaskUseCase
import com.ept.tracker.domain.usecase.DeleteTaskUseCase
import com.ept.tracker.domain.usecase.GenerateReportUseCase
import com.ept.tracker.domain.usecase.GetAllTasksUseCase
import com.ept.tracker.domain.usecase.GetAnalyticsDashboardUseCase
import com.ept.tracker.domain.usecase.GetCurrentUserUseCase
import com.ept.tracker.domain.usecase.GetEmployeesUseCase
import com.ept.tracker.domain.usecase.GetEvaluationsByEmployeeUseCase
import com.ept.tracker.domain.usecase.GetTaskByIdUseCase
import com.ept.tracker.domain.usecase.UpdateTaskStatusUseCase
import com.ept.tracker.domain.usecase.UpdateTaskUseCase
import com.ept.tracker.presentation.state.AnalyticsUiState
import com.ept.tracker.presentation.state.DashboardPerformer
import com.ept.tracker.presentation.state.DashboardUiState
import com.ept.tracker.presentation.state.EvaluationFormUiState
import com.ept.tracker.presentation.state.PerformanceUiState
import com.ept.tracker.presentation.state.ReportUiState
import com.ept.tracker.presentation.state.TaskFormUiState
import com.ept.tracker.presentation.state.TaskListUiState
import com.ept.tracker.presentation.state.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val getAllTasksUseCase: GetAllTasksUseCase,
    private val getEmployeesUseCase: GetEmployeesUseCase,
    private val updateTaskStatusUseCase: UpdateTaskStatusUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    getCurrentUserUseCase: GetCurrentUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(TaskListUiState())
    val uiState: StateFlow<TaskListUiState> = _uiState.asStateFlow()
    private val allTasks = MutableStateFlow<List<Task>>(emptyList())
    private val allEmployees = MutableStateFlow<List<Employee>>(emptyList())

    private fun filterTasks(state: TaskListUiState = _uiState.value): List<Task> {
        val roleByEmployeeId = allEmployees.value.associateBy(Employee::id)
        val scopedTasks = when {
            state.currentUser?.isAdmin == true -> allTasks.value
            state.currentUser?.accessRole == com.ept.tracker.domain.model.UserRole.EMPLOYEE ->
                allTasks.value.filter { it.assignedTo == state.currentUser.id }
            else -> allTasks.value
        }
        return scopedTasks.filter { task ->
            val statusMatches = when (state.statusFilter) {
                null -> true
                com.ept.tracker.domain.model.TaskStatus.PENDING -> task.status != com.ept.tracker.domain.model.TaskStatus.COMPLETED
                else -> task.status == state.statusFilter
            }
            val roleMatches = state.roleFilter == null || roleByEmployeeId[task.assignedTo]?.accessRole == state.roleFilter
            statusMatches && roleMatches
        }
    }

    init {
        getCurrentUserUseCase().onEach { user ->
            _uiState.update {
                it.copy(
                    currentUser = user,
                    canAssignTasks = user?.canAssignTasks == true,
                    canDeleteTasks = user?.isAdmin == true || user?.isManagerLike == true,
                    tasks = filterTasks()
                )
            }
        }.launchIn(viewModelScope)

        getEmployeesUseCase(EmployeeFilter()).onEach { resource ->
            if (resource is Resource.Success) {
                allEmployees.value = resource.data
                _uiState.update { it.copy(tasks = filterTasks()) }
            }
        }.launchIn(viewModelScope)

        getAllTasksUseCase().onEach { resource ->
            _uiState.update { state ->
                when (resource) {
                    is Resource.Loading -> state.copy(isLoading = true)
                    is Resource.Success -> {
                        allTasks.value = resource.data
                        state.copy(
                            isLoading = false,
                            tasks = filterTasks(),
                            error = null
                        )
                    }
                    is Resource.Error -> state.copy(isLoading = false, error = resource.message)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun onStatusFilterChange(status: TaskStatus?) {
        _uiState.update { state ->
            val updatedState = state.copy(statusFilter = status)
            updatedState.copy(tasks = filterTasks(updatedState))
        }
    }

    fun onRoleFilterChange(role: com.ept.tracker.domain.model.UserRole?) {
        _uiState.update { state ->
            val updatedState = state.copy(roleFilter = role)
            updatedState.copy(tasks = filterTasks(updatedState))
        }
    }

    fun updateStatus(taskId: String, newStatus: TaskStatus) {
        viewModelScope.launch {
            val currentStatus = allTasks.value.firstOrNull { it.id == taskId }?.status ?: return@launch
            updateTaskStatusUseCase(taskId, currentStatus, newStatus)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch { deleteTaskUseCase(taskId) }
    }
}

@HiltViewModel
class TaskFormViewModel @Inject constructor(
    private val addTaskUseCase: AddTaskUseCase,
    private val updateTaskUseCase: UpdateTaskUseCase,
    private val getTaskByIdUseCase: GetTaskByIdUseCase,
    private val getEmployeesUseCase: GetEmployeesUseCase,
    private val authRepository: AuthRepository,
    getCurrentUserUseCase: GetCurrentUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(TaskFormUiState())
    val uiState: StateFlow<TaskFormUiState> = _uiState.asStateFlow()
    private val allEmployees = MutableStateFlow<List<Employee>>(emptyList())

    private fun scopedAssignableEmployees(user: Employee?): List<Employee> {
        val activeProfiles = allEmployees.value.filter { it.isActive && it.id != user?.id }
        val employeeProfiles = activeProfiles.filter {
            it.accessRole == com.ept.tracker.domain.model.UserRole.EMPLOYEE
        }
        val assignableProfiles = employeeProfiles.ifEmpty {
            activeProfiles.filter { it.accessRole != com.ept.tracker.domain.model.UserRole.ADMIN }
        }
        return when {
            user == null -> emptyList()
            user.isAdmin -> assignableProfiles
            user.canAssignTasks -> {
                val accessibleIds = user.accessibleEmployeeIds(activeProfiles)
                assignableProfiles.filter { it.id in accessibleIds }
            }
            else -> emptyList()
        }
    }

    init {
        getCurrentUserUseCase().onEach { user ->
            _uiState.update {
                it.copy(
                    currentUser = user,
                    canAssignTasks = user?.canAssignTasks == true,
                    availableEmployees = scopedAssignableEmployees(user)
                )
            }
        }.launchIn(viewModelScope)

        getEmployeesUseCase(EmployeeFilter()).onEach { resource ->
            if (resource is Resource.Success) {
                allEmployees.value = resource.data
                _uiState.update { state ->
                    state.copy(availableEmployees = scopedAssignableEmployees(state.currentUser))
                }
            }
        }.launchIn(viewModelScope)
    }

    fun onTitleChange(v: String) = _uiState.update { it.copy(title = v, titleError = null) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v, details = v, descriptionError = null) }
    fun onAssigneeChange(id: String, name: String) = _uiState.update { it.copy(assignedTo = id, assignedToName = name, assigneeError = null) }
    fun onDeadlineDateChange(v: String) = _uiState.update { it.copy(deadlineDateText = v, deadlineError = null) }
    fun onDeadlineTimeChange(v: String) = _uiState.update { it.copy(deadlineTimeText = v, deadlineError = null) }
    fun onPriorityChange(v: TaskPriority) = _uiState.update { it.copy(priority = v) }

    fun loadTask(taskId: String) {
        viewModelScope.launch {
            when (val result = getTaskByIdUseCase(taskId)) {
                is Resource.Success -> {
                    val task = result.data
                    _uiState.update {
                        it.copy(
                            title = task.title,
                            description = task.description,
                            details = task.details.ifBlank { task.description },
                            targetRole = task.targetRole,
                            assignedDateText = task.assignedDate?.toString().orEmpty(),
                            assignedTo = task.assignedTo,
                            assignedToName = task.assignedToName,
                            deadlineDateText = task.deadline?.date?.toString().orEmpty(),
                            deadlineTimeText = task.deadline?.time?.toString().orEmpty(),
                            priority = task.priority,
                            status = task.status,
                            isEditing = true
                        )
                    }
                }
                is Resource.Error -> _uiState.update { it.copy(saveResult = UiState.Error(result.message)) }
                else -> Unit
            }
        }
    }

    fun saveTask(existingTaskId: String? = null) {
        val state = _uiState.value
        viewModelScope.launch {
            if (!state.canAssignTasks) {
                _uiState.update { it.copy(saveResult = UiState.Error("Only admin and manager roles can assign tasks")) }
                return@launch
            }

            _uiState.update { it.copy(isLoading = true) }
            val deadline = try {
                if (state.deadlineDateText.isNotBlank()) {
                    val timeText = state.deadlineTimeText.ifBlank { "23:59:00" }
                        .let { if (it.length == 5) "$it:00" else it }
                    LocalDateTime.parse("${state.deadlineDateText}T$timeText")
                } else {
                    null
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, deadlineError = "Invalid date/time format") }
                return@launch
            }

            val currentUser = state.currentUser
            val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            val task = Task(
                id = existingTaskId ?: "",
                taskId = existingTaskId ?: "TASK-${System.currentTimeMillis()}",
                employeeId = state.assignedTo,
                title = state.title.trim(),
                description = state.description.trim(),
                details = state.details.trim().ifBlank { state.description.trim() },
                targetRole = state.targetRole,
                assignedDate = now.date,
                assignedTo = state.assignedTo,
                assignedToName = state.assignedToName,
                assignedBy = currentUser?.id.orEmpty(),
                assignedByName = currentUser?.name.orEmpty(),
                priority = state.priority,
                deadline = deadline,
                status = state.status,
                timestamp = now
            )

            val result = if (state.isEditing && existingTaskId != null) {
                when (val updateResult = updateTaskUseCase(task)) {
                    is Resource.Success -> Resource.Success(existingTaskId)
                    is Resource.Error -> Resource.Error(updateResult.message, updateResult.exception)
                    Resource.Loading -> Resource.Loading
                }
            } else {
                addTaskUseCase(task)
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    saveResult = when (result) {
                        is Resource.Success -> UiState.Success(result.data)
                        is Resource.Error -> UiState.Error(result.message)
                        else -> UiState.Idle
                    }
                )
            }
        }
    }

    fun clearSaveResult() = _uiState.update { it.copy(saveResult = UiState.Idle) }

    fun resetForm() {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
        _uiState.value = TaskFormUiState(
            availableEmployees = _uiState.value.availableEmployees,
            currentUser = _uiState.value.currentUser,
            canAssignTasks = _uiState.value.canAssignTasks,
            assignedDateText = today,
            deadlineDateText = today
        )
    }

    fun updateTaskField(field: String, value: String) {
        _uiState.update {
            when (field) {
                "description" -> it.copy(title = value, description = value, titleError = null)
                "details" -> it.copy(details = value, description = value, descriptionError = null)
                "targetRole" -> it.copy(targetRole = value)
                "priority" -> it.copy(priority = TaskPriority.entries.firstOrNull { option ->
                    option.name.equals(value, ignoreCase = true) || option.displayName.equals(value, ignoreCase = true)
                } ?: TaskPriority.MEDIUM)
                "status" -> it.copy(status = TaskStatus.entries.firstOrNull { option ->
                    option.name.equals(value, ignoreCase = true) || option.displayName.equals(value, ignoreCase = true)
                } ?: TaskStatus.PENDING)
                "assignedDate" -> it.copy(assignedDateText = value)
                "deadline" -> it.copy(deadlineDateText = value, deadlineError = null)
                else -> it
            }
        }
    }

    fun submitTask() {
        val state = _uiState.value
        if (state.title.isBlank()) return
        val currentUser = state.currentUser ?: return
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val deadline = runCatching {
            val dateText = state.deadlineDateText.ifBlank { today.toString() }
            LocalDateTime.parse("${LocalDate.parse(dateText)}T00:00:00")
        }.getOrNull() ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val task = Task(
                id = System.currentTimeMillis().toString(),
                taskId = "TASK-${System.currentTimeMillis()}",
                employeeId = currentUser.id,
                title = state.title.trim(),
                description = state.details.trim().ifBlank { state.title.trim() },
                details = state.details.trim(),
                targetRole = state.targetRole,
                assignedTo = currentUser.id,
                assignedToName = currentUser.name,
                assignedBy = currentUser.id,
                assignedByName = currentUser.name,
                priority = state.priority,
                assignedDate = today,
                deadline = deadline,
                status = TaskStatus.PENDING,
                timestamp = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            )
            when (val result = addTaskUseCase(task)) {
                is Resource.Success -> {
                    resetTask()
                    _uiState.update { it.copy(isLoading = false, saveResult = UiState.Success(result.data)) }
                }
                is Resource.Error -> _uiState.update { it.copy(isLoading = false, saveResult = UiState.Error(result.message)) }
                Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
            }
        }
    }

    fun resetTask() {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
        _uiState.update {
            it.copy(
                title = "",
                description = "",
                details = "",
                targetRole = "All",
                priority = TaskPriority.MEDIUM,
                assignedDateText = today,
                deadlineDateText = today,
                titleError = null,
                descriptionError = null,
                deadlineError = null,
                assigneeError = null
            )
        }
    }
}

@HiltViewModel
class PerformanceViewModel @Inject constructor(
    private val getEvaluationsUseCase: GetEvaluationsByEmployeeUseCase,
    private val addEvaluationUseCase: AddEvaluationUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _listState = MutableStateFlow(PerformanceUiState())
    val listState: StateFlow<PerformanceUiState> = _listState.asStateFlow()

    private val _formState = MutableStateFlow(EvaluationFormUiState())
    val formState: StateFlow<EvaluationFormUiState> = _formState.asStateFlow()

    fun loadEvaluations(employeeId: String) {
        getEvaluationsUseCase(employeeId).onEach { resource ->
            _listState.update { state ->
                when (resource) {
                    is Resource.Loading -> state.copy(isLoading = true)
                    is Resource.Success -> state.copy(isLoading = false, evaluations = resource.data, error = null)
                    is Resource.Error -> state.copy(isLoading = false, error = resource.message)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun initForm(employee: Employee) {
        _formState.update {
            it.copy(
                employeeId = employee.id,
                employeeName = employee.name,
                department = employee.department,
                period = buildPeriodString()
            )
        }
    }

    private fun buildPeriodString(): String {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val quarter = ((now.monthNumber - 1) / 3) + 1
        return "${now.year}-Q$quarter"
    }

    fun onQualityChange(v: Int) = _formState.update { it.copy(qualityOfWork = v, scoreError = null) }
    fun onTimelinessChange(v: Int) = _formState.update { it.copy(timeliness = v, scoreError = null) }
    fun onAttendanceChange(v: Int) = _formState.update { it.copy(attendance = v, scoreError = null) }
    fun onCommunicationChange(v: Int) = _formState.update { it.copy(communication = v, scoreError = null) }
    fun onInnovationChange(v: Int) = _formState.update { it.copy(innovation = v, scoreError = null) }
    fun onRemarksChange(v: String) = _formState.update { it.copy(remarks = v, remarksError = null) }

    fun saveEvaluation() {
        val state = _formState.value
        viewModelScope.launch {
            _formState.update { it.copy(isLoading = true) }
            val evaluation = PerformanceEvaluation(
                employeeId = state.employeeId,
                employeeName = state.employeeName,
                department = state.department,
                qualityOfWork = state.qualityOfWork,
                timeliness = state.timeliness,
                attendance = state.attendance,
                communication = state.communication,
                innovation = state.innovation,
                overallRating = state.overallRating,
                remarks = state.remarks.trim(),
                evaluatedBy = authRepository.currentUserId.orEmpty(),
                period = state.period
            )

            val result = addEvaluationUseCase(evaluation)
            _formState.update {
                it.copy(
                    isLoading = false,
                    saveResult = when (result) {
                        is Resource.Success -> UiState.Success(result.data)
                        is Resource.Error -> UiState.Error(result.message)
                        else -> UiState.Idle
                    }
                )
            }
        }
    }

    fun clearSaveResult() = _formState.update { it.copy(saveResult = UiState.Idle) }
    fun resetForm() { _formState.value = EvaluationFormUiState() }
}

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val getDashboardUseCase: GetAnalyticsDashboardUseCase,
    getCurrentUserUseCase: GetCurrentUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        getCurrentUserUseCase().onEach { user ->
            _uiState.update {
                it.copy(
                    currentUser = user,
                    canViewAnalytics = user?.accessRole?.canViewAnalytics == true
                )
            }
            if (user?.accessRole?.canViewAnalytics == true) {
                loadDashboard()
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        performanceMetrics = emptyList(),
                        leaderboard = emptyList(),
                        roleDistribution = emptyList(),
                        employeeRoleDistribution = emptyList(),
                        staffRoleDistribution = emptyList(),
                        totalUsers = 0,
                        totalCompletedTasks = 0,
                        error = if (user == null) null else "Analytics is available only to staff roles."
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun loadDashboard() {
        viewModelScope.launch {
            if (!_uiState.value.canViewAnalytics) return@launch
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val dashboard = getDashboardUseCase.getStatsDashboard(limit = 5)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        performanceMetrics = dashboard.getOrNull()?.performanceMetrics.orEmpty(),
                        leaderboard = dashboard.getOrNull()?.leaderboard.orEmpty(),
                        roleDistribution = dashboard.getOrNull()?.roleDistribution.orEmpty(),
                        employeeRoleDistribution = dashboard.getOrNull()?.employeeRoleDistribution.orEmpty(),
                        staffRoleDistribution = dashboard.getOrNull()?.staffRoleDistribution.orEmpty(),
                        totalUsers = dashboard.getOrNull()?.totalUsers ?: 0,
                        totalCompletedTasks = dashboard.getOrNull()?.totalCompletedTasks ?: 0,
                        error = (dashboard as? Resource.Error)?.message
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Unknown error") }
            }
        }
    }
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    getCurrentUserUseCase: GetCurrentUserUseCase,
    getEmployeesUseCase: GetEmployeesUseCase,
    getAllTasksUseCase: GetAllTasksUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private fun rbacEmployees(
        currentUser: Employee?,
        employees: List<Employee>
    ): List<Employee> = when (currentUser?.accessRole) {
        com.ept.tracker.domain.model.UserRole.ADMIN -> employees
        com.ept.tracker.domain.model.UserRole.EMPLOYEE -> employees.filter {
            it.id == currentUser.id
        }
        else -> employees
    }

    private fun rbacTasks(
        currentUser: Employee?,
        employees: List<Employee>,
        tasks: List<Task>
    ): List<Task> = when (currentUser?.accessRole) {
        com.ept.tracker.domain.model.UserRole.ADMIN -> tasks
        com.ept.tracker.domain.model.UserRole.EMPLOYEE -> tasks.filter {
            it.assignedTo == currentUser.id
        }
        else -> {
            val teamIds = employees.map { it.id }.toSet()
            tasks.filter { it.assignedBy == currentUser?.id || it.assignedTo in teamIds }
        }
    }

    init {
        combine(
            getCurrentUserUseCase(),
            getEmployeesUseCase(EmployeeFilter()),
            getAllTasksUseCase()
        ) { currentUser, employeesResource, tasksResource ->
            DashboardSourceBundle(currentUser, employeesResource, tasksResource)
        }.onEach { bundle ->
            val currentUser = bundle.currentUser
            val employeesResource = bundle.employees
            val tasksResource = bundle.tasks
            val isLoading = employeesResource is Resource.Loading ||
                tasksResource is Resource.Loading
            val error = listOfNotNull(
                (employeesResource as? Resource.Error)?.message,
                (tasksResource as? Resource.Error)?.message
            ).firstOrNull()

            val employees = (employeesResource as? Resource.Success)?.data.orEmpty()
            val tasks = (tasksResource as? Resource.Success)?.data.orEmpty()
            val scopedEmployees = rbacEmployees(currentUser, employees)
            val scopedTasks = rbacTasks(currentUser, scopedEmployees, tasks)
            val currentUserId = currentUser?.id.orEmpty()
            val directReports = scopedEmployees.filter { it.managerId == currentUserId }
            val teamLeaders = directReports.filter {
                it.accessRole == com.ept.tracker.domain.model.UserRole.TEAM_LEADER
            }
            val directEmployees = directReports.filter {
                it.accessRole == com.ept.tracker.domain.model.UserRole.EMPLOYEE
            }
            val teamLeaderIds = teamLeaders.map { it.id }.toSet()
            val employeesUnderLeaders = scopedEmployees.count {
                it.accessRole == com.ept.tracker.domain.model.UserRole.EMPLOYEE && it.managerId in teamLeaderIds
            }
            val totalWorkingEmployees = directEmployees.size + employeesUnderLeaders
            val teamCount = scopedEmployees.count { it.isEffectiveTeamLeader }

            val doneCount = scopedTasks.count { it.status == TaskStatus.COMPLETED }
            val pendingCount = scopedTasks.count { it.status != TaskStatus.COMPLETED }
            val activeCount = scopedTasks.count { it.status == TaskStatus.IN_PROGRESS }
            val completionRate = if (scopedTasks.isNotEmpty()) {
                doneCount.toFloat() / scopedTasks.size.toFloat()
            } else {
                0f
            }

            val completionRatingByEmployee = scopedTasks
                .groupBy { it.assignedTo }
                .mapValues { (_, employeeTasks) ->
                    val completed = employeeTasks.count { it.status == TaskStatus.COMPLETED }
                    if (employeeTasks.isEmpty()) 0f else (completed.toFloat() / employeeTasks.size.toFloat() * 5f)
                }

            val topPerformers = scopedEmployees
                .filter { it.accessRole == com.ept.tracker.domain.model.UserRole.EMPLOYEE }
                .map { employee ->
                DashboardPerformer(
                    employeeId = employee.id,
                    name = employee.name,
                    role = employee.accessRole,
                    roleName = employee.role.ifBlank { employee.accessRole.displayName },
                    department = employee.department,
                    rating = completionRatingByEmployee[employee.id] ?: 0f
                )
            }.sortedWith(
                compareByDescending<DashboardPerformer> { it.rating }
                    .thenBy { it.name }
            ).take(5)

            _uiState.update {
                it.copy(
                    currentUser = currentUser,
                    teamCount = teamCount,
                    teamLeaderCount = teamLeaders.size,
                    workingEmployeeCount = totalWorkingEmployees,
                    tasksCount = scopedTasks.size,
                    pendingCount = pendingCount,
                    activeCount = activeCount,
                    doneCount = doneCount,
                    completionRate = completionRate,
                    topPerformers = topPerformers,
                    canAssignTasks = currentUser?.canAssignTasks == true,
                    isLoading = isLoading,
                    error = error
                )
            }
        }.launchIn(viewModelScope)
    }
}

private data class DashboardSourceBundle(
    val currentUser: Employee?,
    val employees: Resource<List<Employee>>,
    val tasks: Resource<List<Task>>
)

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val generateReportUseCase: GenerateReportUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    fun onDepartmentChange(dept: Department?) = _uiState.update { it.copy(selectedDepartment = dept) }
    fun onExportFormatChange(format: String) = _uiState.update { it.copy(exportFormat = format) }
    fun onStartDateChange(v: String) = _uiState.update { it.copy(startDateText = v) }
    fun onEndDateChange(v: String) = _uiState.update { it.copy(endDateText = v) }
    fun onMinRatingChange(v: Float) = _uiState.update { it.copy(minRating = v) }
    fun onMaxRatingChange(v: Float) = _uiState.update { it.copy(maxRating = v) }

    fun generateReport() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, generatedFilePath = null) }

            val filter = com.ept.tracker.domain.model.ReportFilter(
                department = state.selectedDepartment,
                startDate = state.startDateText.takeIf { it.isNotBlank() }?.let {
                    try { LocalDate.parse(it) } catch (_: Exception) { null }
                },
                endDate = state.endDateText.takeIf { it.isNotBlank() }?.let {
                    try { LocalDate.parse(it) } catch (_: Exception) { null }
                },
                minRating = state.minRating,
                maxRating = state.maxRating,
                format = state.exportFormat
            )

            val result = generateReportUseCase(filter)
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(isLoading = false, generatedFilePath = result.data)
                    is Resource.Error -> it.copy(isLoading = false, error = result.message)
                    else -> it.copy(isLoading = false)
                }
            }
        }
    }
}
