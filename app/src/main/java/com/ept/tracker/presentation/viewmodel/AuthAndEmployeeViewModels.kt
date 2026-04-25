package com.ept.tracker.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Gender
import com.ept.tracker.domain.model.Department
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.domain.model.effectiveLeaderId
import com.ept.tracker.domain.model.isEffectiveTeamLeader
import com.ept.tracker.domain.model.isManagerLike
import com.ept.tracker.domain.model.toRbacRole
import com.ept.tracker.domain.repository.AuthRepository
import com.ept.tracker.domain.repository.Resource
import com.ept.tracker.domain.usecase.AddEmployeeUseCase
import com.ept.tracker.domain.usecase.DeleteEmployeeUseCase
import com.ept.tracker.domain.usecase.GetAuthStateUseCase
import com.ept.tracker.domain.usecase.GetCurrentUserUseCase
import com.ept.tracker.domain.usecase.GetEmployeeByIdUseCase
import com.ept.tracker.domain.usecase.GetEmployeesUseCase
import com.ept.tracker.domain.usecase.LoginUseCase
import com.ept.tracker.domain.usecase.UpdateEmployeeUseCase
import com.ept.tracker.domain.validator.AuthValidator
import com.ept.tracker.presentation.state.EmployeeFormUiState
import com.ept.tracker.presentation.state.EmployeeListUiState
import com.ept.tracker.presentation.state.DirectorySection
import com.ept.tracker.presentation.state.LoginUiState
import com.ept.tracker.presentation.state.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.util.UUID
import kotlinx.coroutines.launch
import javax.inject.Inject

private fun normalizeContactValue(value: String): String = value.filter(Char::isDigit).take(10)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val getAuthStateUseCase: GetAuthStateUseCase,
    getCurrentUserUseCase: GetCurrentUserUseCase,
    private val authRepository: AuthRepository,
    private val validator: AuthValidator
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()
    private val _securityEnabled = MutableStateFlow(true)
    val securityEnabled: StateFlow<Boolean> = _securityEnabled.asStateFlow()
    private val _alertsEnabled = MutableStateFlow(true)
    val alertsEnabled: StateFlow<Boolean> = _alertsEnabled.asStateFlow()

    val isLoggedIn: StateFlow<Boolean> = getAuthStateUseCase()
        .stateIn(viewModelScope, SharingStarted.Eagerly, authRepository.isLoggedIn)

    val currentUser: StateFlow<Employee?> = getCurrentUserUseCase()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null) }
    }

    fun onRoleSelected(role: UserRole) {
        _uiState.update { it.copy(selectedRole = role, roleError = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun login() {
        val state = _uiState.value
        val emailError = validator.validateIdentifier(state.email).errorOrNull
        val passwordError = validator.validatePassword(state.password).errorOrNull
        val roleError = if (state.selectedRole == null) "Select a role to continue" else null

        if (emailError != null || passwordError != null || roleError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    roleError = roleError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loginResult = UiState.Idle) }
            val result = loginUseCase(state.email.trim(), state.password, state.selectedRole!!)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    loginResult = when (result) {
                        is Resource.Success -> UiState.Success(result.data)
                        is Resource.Error -> UiState.Error(result.message)
                        else -> UiState.Idle
                    }
                )
            }
        }
    }

    fun toggleSecurity() {
        _securityEnabled.update { !it }
    }

    fun toggleAlerts() {
        _alertsEnabled.update { !it }
    }

    fun roleLabel(role: UserRole?): String = when (role) {
        UserRole.ADMIN -> "Admin"
        UserRole.EMPLOYEE -> "Employee"
        else -> role?.displayName.orEmpty()
    }

    fun logout() = viewModelScope.launch { authRepository.logout() }

    fun clearLoginResult() = _uiState.update { it.copy(loginResult = UiState.Idle) }
}

@OptIn(FlowPreview::class)
@HiltViewModel
class EmployeeListViewModel @Inject constructor(
    private val getEmployeesUseCase: GetEmployeesUseCase,
    private val addEmployeeUseCase: AddEmployeeUseCase,
    private val updateEmployeeUseCase: UpdateEmployeeUseCase,
    private val deleteEmployeeUseCase: DeleteEmployeeUseCase,
    getCurrentUserUseCase: GetCurrentUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmployeeListUiState())
    val uiState: StateFlow<EmployeeListUiState> = _uiState.asStateFlow()

    private val allEmployees = MutableStateFlow<List<Employee>>(emptyList())

    init {
        getCurrentUserUseCase().onEach { user ->
            _uiState.update {
                it.copy(
                    currentUser = user,
                    canManageUsers = user?.accessRole?.canManageUsers == true
                )
            }
        }.launchIn(viewModelScope)

        getEmployeesUseCase().onEach { resource ->
            _uiState.update { state ->
                when (resource) {
                    is Resource.Loading -> state.copy(isLoading = true, error = null)
                    is Resource.Success -> {
                        allEmployees.value = resource.data
                        state.copy(isLoading = false, employees = resource.data, error = null)
                    }
                    is Resource.Error -> state.copy(isLoading = false, error = resource.message)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onDepartmentFilterChange(dept: Department?) {
        _uiState.update { it.copy(selectedDepartment = dept) }
    }

    fun onSectionChange(section: DirectorySection) {
        _uiState.update { it.copy(selectedSection = section, selectedRole = null, selectedRoleName = null) }
    }

    fun onRoleFilterChange(role: UserRole?) {
        _uiState.update { it.copy(selectedRole = role) }
    }

    fun onRoleNameFilterChange(roleName: String?) {
        _uiState.update { it.copy(selectedRoleName = roleName) }
    }

    fun filterEmployees(mode: StaffScreenMode = StaffScreenMode.ALL): List<Employee> {
        val state = _uiState.value
        val query = state.searchQuery.trim()
        val base = when (mode) {
            StaffScreenMode.ALL -> allEmployees.value
            StaffScreenMode.STAFF -> allEmployees.value.filter { it.accessRole != UserRole.EMPLOYEE }
            StaffScreenMode.EMPLOYEE -> allEmployees.value.filter { it.accessRole == UserRole.EMPLOYEE }
        }

        return base.filter { employee ->
            val departmentMatches = state.selectedDepartment == null || employee.department == state.selectedDepartment
            val roleMatches = state.selectedRole == null || employee.accessRole == state.selectedRole
            val roleNameMatches = state.selectedRoleName == null || employee.role.equals(state.selectedRoleName, ignoreCase = true)
            val queryMatches = query.isBlank() ||
                employee.name.contains(query, ignoreCase = true) ||
                employee.role.contains(query, ignoreCase = true)

            departmentMatches && roleMatches && roleNameMatches && queryMatches
        }
    }

    fun groupByLeader(mode: StaffScreenMode = StaffScreenMode.ALL): Map<Employee, List<Employee>> {
        return getLeaders(mode).associateWith { getMembers(it.id, mode) }.filterValues { it.isNotEmpty() }
    }

    fun getLeaders(mode: StaffScreenMode = StaffScreenMode.ALL): List<Employee> =
        filterEmployees(mode).filter { it.isTeamLeader || it.accessRole == UserRole.TEAM_LEADER }

    fun getMembers(leaderId: String, mode: StaffScreenMode = StaffScreenMode.ALL): List<Employee> =
        filterEmployees(mode).filter { it.accessRole == UserRole.EMPLOYEE && it.leaderId == leaderId }

    fun getUnassigned(mode: StaffScreenMode = StaffScreenMode.ALL): List<Employee> =
        filterEmployees(mode).filter { it.accessRole == UserRole.EMPLOYEE && it.leaderId.isBlank() }

    fun availableLeaders(department: Department?): List<Employee> {
        return allEmployees.value.filter { employee ->
            employee.isEffectiveTeamLeader &&
                (department == null || employee.department == department)
        }
    }

    fun getAssignableEmployeesForLeader(leaderId: String): List<Employee> {
        val leader = allEmployees.value.firstOrNull { it.id == leaderId } ?: return emptyList()
        return allEmployees.value
            .filter { employee ->
                employee.accessRole == UserRole.EMPLOYEE &&
                    employee.id != leaderId &&
                    employee.effectiveLeaderId.isBlank()
            }
            .sortedWith(
                compareBy<Employee> { it.department != leader.department }
                    .thenBy { it.name.lowercase() }
            )
    }

    fun addEmployee(
        name: String,
        role: String,
        department: Department,
        email: String,
        contact: String,
        gender: Gender,
        isTeamLeader: Boolean,
        leaderId: String,
        mode: StaffScreenMode
    ) {
        val currentUser = _uiState.value.currentUser ?: return
        if (!currentUser.accessRole.canManageUsers) {
            _uiState.update { it.copy(error = "Only admin or manager roles can create employees") }
            return
        }
        val accessRole = if (mode == StaffScreenMode.EMPLOYEE) {
            UserRole.EMPLOYEE
        } else if (currentUser.accessRole == UserRole.ADMIN) {
            role.toStaffAccessRole()
        } else {
            _uiState.update { it.copy(error = "Only admin can create staff profiles") }
            return
        }

        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val generatedId = UUID.randomUUID().toString()
        val generatedEmployeeId = "EMP-${generatedId.take(8).uppercase()}"
        val normalizedLeaderId = leaderId.takeIf { it.isNotBlank() } ?: ""
        if (accessRole == UserRole.EMPLOYEE && normalizedLeaderId.isNotBlank()) {
            val currentTeamSize = allEmployees.value.count {
                it.accessRole == UserRole.EMPLOYEE && it.leaderId == normalizedLeaderId
            }
            if (currentTeamSize >= 7) {
                _uiState.update { it.copy(error = "This team already has 7 members. Remove one before adding another.") }
                return
            }
        }

        val employee = Employee(
            id = generatedId,
            employeeId = generatedEmployeeId,
            name = name.trim(),
            department = department,
            role = role.trim(),
            accessRole = accessRole,
            managerId = normalizedLeaderId.ifBlank { null },
            leaderId = normalizedLeaderId,
            isTeamLeader = isTeamLeader,
            joiningDate = now,
            email = email.trim(),
            contact = contact.trim(),
            gender = gender,
            avatar = "https://api.dicebear.com/7.x/initials/png?seed=${name.trim().ifBlank { email.trim() }}",
            rbacRole = accessRole.toRbacRole()
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, addState = UiState.Loading) }
            when (val result = addEmployeeUseCase(employee)) {
                is Resource.Success -> _uiState.update {
                    it.copy(isLoading = false, error = null, addState = UiState.Success(result.data))
                }
                is Resource.Error -> _uiState.update {
                    it.copy(isLoading = false, error = result.message, addState = UiState.Error(result.message))
                }
                Resource.Loading -> _uiState.update { it.copy(isLoading = true, addState = UiState.Loading) }
            }
        }
    }

    fun clearAddState() {
        _uiState.update { it.copy(addState = UiState.Idle, error = null) }
    }

    fun onDeleteClick(employee: Employee) {
        if (!_uiState.value.canManageUsers) return
        _uiState.update { it.copy(showDeleteDialog = true, employeeToDelete = employee) }
    }

    fun onDeleteDismiss() {
        _uiState.update { it.copy(showDeleteDialog = false, employeeToDelete = null) }
    }

    fun confirmDelete() {
        val employee = _uiState.value.employeeToDelete ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(showDeleteDialog = false, deleteState = UiState.Loading) }
            val result = deleteEmployeeUseCase(employee.id)
            _uiState.update {
                it.copy(
                    employeeToDelete = null,
                    error = (result as? Resource.Error)?.message,
                    deleteState = when (result) {
                        is Resource.Success -> UiState.Success(Unit)
                        is Resource.Error -> UiState.Error(result.message)
                        else -> UiState.Idle
                    }
                )
            }
        }
    }

    fun updateAttendanceStatus(employeeId: String, status: AttendanceStatus) {
        val currentUser = _uiState.value.currentUser ?: return
        if (!currentUser.accessRole.canManageUsers) {
            _uiState.update { it.copy(error = "Only high-role users can mark attendance") }
            return
        }
        val employee = allEmployees.value.firstOrNull { it.id == employeeId } ?: run {
            _uiState.update { it.copy(error = "Profile not found") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = updateEmployeeUseCase(employee.copy(attendanceStatus = status))) {
                is Resource.Success -> _uiState.update { it.copy(isLoading = false, error = null) }
                is Resource.Error -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
            }
        }
    }

    fun assignExistingEmployeeToLeader(employeeId: String, leaderId: String) {
        val employee = allEmployees.value.firstOrNull { it.id == employeeId } ?: run {
            _uiState.update { it.copy(error = "Employee not found") }
            return
        }
        val leader = allEmployees.value.firstOrNull { it.id == leaderId } ?: run {
            _uiState.update { it.copy(error = "Team leader not found") }
            return
        }
        val currentUser = _uiState.value.currentUser ?: return
        if (!currentUser.accessRole.canManageUsers) {
            _uiState.update { it.copy(error = "Only admin or manager roles can manage teams") }
            return
        }
        if (employee.accessRole != UserRole.EMPLOYEE) {
            _uiState.update { it.copy(error = "Only employee profiles can be added to a team") }
            return
        }
        if (employee.effectiveLeaderId.isNotBlank()) {
            _uiState.update { it.copy(error = "${employee.name} is already assigned to a team") }
            return
        }
        val currentTeamSize = allEmployees.value.count {
            it.accessRole == UserRole.EMPLOYEE && it.leaderId == leaderId
        }
        if (currentTeamSize >= 7) {
            _uiState.update { it.copy(error = "This team already has 7 members. Remove one before adding another.") }
            return
        }

        val updatedEmployee = employee.copy(
            department = leader.department,
            managerId = leader.id,
            leaderId = leader.id
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = updateEmployeeUseCase(updatedEmployee)) {
                is Resource.Success -> _uiState.update { it.copy(isLoading = false) }
                is Resource.Error -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
            }
        }
    }
}

@HiltViewModel
class EmployeeFormViewModel @Inject constructor(
    private val addEmployeeUseCase: AddEmployeeUseCase,
    private val updateEmployeeUseCase: UpdateEmployeeUseCase,
    private val getEmployeeByIdUseCase: GetEmployeeByIdUseCase,
    getCurrentUserUseCase: GetCurrentUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmployeeFormUiState())
    val uiState: StateFlow<EmployeeFormUiState> = _uiState.asStateFlow()

    init {
        getCurrentUserUseCase().onEach { user ->
            if (user != null) {
                _uiState.update { state ->
                    state.copy(
                        managerId = state.managerId ?: if (user.isManagerLike) user.id else state.managerId
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun resetForm() {
        _uiState.value = EmployeeFormUiState()
    }

    fun loadEmployee(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = getEmployeeByIdUseCase(id)) {
                is Resource.Success -> {
                    val emp = result.data
                    _uiState.update {
                        it.copy(
                            name = emp.name,
                            employeeId = emp.employeeId,
                            department = emp.department,
                            role = emp.role,
                            accessRole = emp.accessRole,
                            managerId = emp.managerId,
                            joiningDateText = emp.joiningDate.toString(),
                            email = emp.email,
                            contact = emp.contact,
                            profileImageUrl = emp.profileImageUrl,
                            attendanceStatus = emp.attendanceStatus,
                            isLoading = false,
                            isEditing = true
                        )
                    }
                }
                is Resource.Error -> _uiState.update { it.copy(isLoading = false, saveResult = UiState.Error(result.message)) }
                else -> _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, nameError = null) }
    fun onEmployeeIdChange(v: String) = _uiState.update { it.copy(employeeId = v, employeeIdError = null) }
    fun onDepartmentChange(v: Department) = _uiState.update { it.copy(department = v) }
    fun onRoleChange(v: String) = _uiState.update { it.copy(role = v, roleError = null) }
    fun onJoiningDateChange(v: String) = _uiState.update { it.copy(joiningDateText = v, joiningDateError = null) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, emailError = null) }
    fun onContactChange(v: String) = _uiState.update {
        it.copy(contact = normalizeContactValue(v), contactError = null)
    }

    fun saveEmployee(existingEmployeeId: String? = null) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val joiningDate = try {
                kotlinx.datetime.LocalDate.parse(state.joiningDateText)
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, joiningDateError = "Invalid date format (YYYY-MM-DD)") }
                return@launch
            }

            val employee = Employee(
                id = existingEmployeeId ?: "",
                employeeId = state.employeeId.trim(),
                name = state.name.trim(),
                department = state.department,
                role = state.role.trim(),
                accessRole = state.accessRole,
                managerId = state.managerId,
                joiningDate = joiningDate,
                email = state.email.trim(),
                contact = state.contact.trim(),
                profileImageUrl = state.profileImageUrl,
                attendanceStatus = state.attendanceStatus
            )

            val result = if (state.isEditing && existingEmployeeId != null) {
                when (val updateResult = updateEmployeeUseCase(employee.copy(id = existingEmployeeId))) {
                    is Resource.Success -> Resource.Success(existingEmployeeId)
                    is Resource.Error -> Resource.Error(updateResult.message, updateResult.exception)
                    Resource.Loading -> Resource.Loading
                }
            } else {
                addEmployeeUseCase(employee)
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
}

private fun String.toStaffAccessRole(): UserRole = when {
    contains("HR", ignoreCase = true) -> UserRole.HR_MANAGER
    contains("Lead", ignoreCase = true) -> UserRole.TEAM_LEADER
    contains("Manager", ignoreCase = true) -> UserRole.MANAGER
    contains("CEO", ignoreCase = true) ||
        contains("CTO", ignoreCase = true) ||
        contains("COO", ignoreCase = true) ||
        contains("CFO", ignoreCase = true) ||
        contains("Admin", ignoreCase = true) -> UserRole.ADMIN
    else -> UserRole.MANAGER
}
