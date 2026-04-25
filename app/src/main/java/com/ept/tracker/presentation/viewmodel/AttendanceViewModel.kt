package com.ept.tracker.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ept.tracker.domain.model.AttendanceSheetEntry
import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.EmployeeFilter
import com.ept.tracker.domain.usecase.GenerateAttendancePdfUseCase
import com.ept.tracker.domain.usecase.GetAttendanceRecordsUseCase
import com.ept.tracker.domain.usecase.GetCurrentUserUseCase
import com.ept.tracker.domain.usecase.GetEmployeesUseCase
import com.ept.tracker.domain.usecase.MarkAttendanceUseCase
import com.ept.tracker.domain.repository.Resource
import com.ept.tracker.presentation.state.AttendanceUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject

@HiltViewModel
class AttendanceViewModel @Inject constructor(
    private val getEmployeesUseCase: GetEmployeesUseCase,
    private val getAttendanceRecordsUseCase: GetAttendanceRecordsUseCase,
    private val markAttendanceUseCase: MarkAttendanceUseCase,
    private val generateAttendancePdfUseCase: GenerateAttendancePdfUseCase,
    getCurrentUserUseCase: GetCurrentUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AttendanceUiState(
            selectedDate = today(),
            selectedDateText = today().toString()
        )
    )
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    private var employeeLoading = true
    private var recordLoading = true
    private var markLoading = false
    private var exportLoading = false
    private var lastError: String? = null

    private var allEmployees: List<Employee> = emptyList()

    init {
        getCurrentUserUseCase().onEach { user ->
            _uiState.update { it.copy(currentUser = user) }
            refreshUi()
        }.launchIn(viewModelScope)

        getEmployeesUseCase(EmployeeFilter()).onEach { resource ->
            when (resource) {
                is Resource.Loading -> employeeLoading = true
                is Resource.Success -> {
                    employeeLoading = false
                    allEmployees = resource.data
                    lastError = null
                }
                is Resource.Error -> {
                    employeeLoading = false
                    lastError = resource.message
                }
            }
            refreshUi()
        }.launchIn(viewModelScope)

        getAttendanceRecordsUseCase().onEach { resource ->
            when (resource) {
                is Resource.Loading -> recordLoading = true
                is Resource.Success -> {
                    recordLoading = false
                    _uiState.update { it.copy(records = resource.data) }
                    lastError = null
                }
                is Resource.Error -> {
                    recordLoading = false
                    lastError = resource.message
                }
            }
            refreshUi()
        }.launchIn(viewModelScope)
    }

    fun onDateSelected(date: LocalDate) {
        _uiState.update {
            it.copy(
                selectedDate = date,
                selectedDateText = date.toString(),
                generatedFilePath = null
            )
        }
        refreshUi()
    }

    fun onDateTextChange(value: String) {
        _uiState.update { it.copy(selectedDateText = value) }
    }

    fun applyTypedDate() {
        val typedDate = runCatching {
            LocalDate.parse(_uiState.value.selectedDateText.trim())
        }.getOrNull() ?: run {
            lastError = "Use date format YYYY-MM-DD"
            refreshUi()
            return
        }

        lastError = null
        _uiState.update { it.copy(selectedDate = typedDate, generatedFilePath = null) }
        refreshUi()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onStatusFilterChange(status: AttendanceStatus?) {
        _uiState.update { current ->
            current.copy(statusFilter = if (current.statusFilter == status) null else status)
        }
    }

    fun markAttendance(employeeId: String, status: AttendanceStatus) {
        val employee = _uiState.value.employees.firstOrNull { it.id == employeeId } ?: run {
            lastError = "Employee not found"
            refreshUi()
            return
        }

        viewModelScope.launch {
            markLoading = true
            lastError = null
            refreshUi()

            when (val result = markAttendanceUseCase(employee, status)) {
                is Resource.Success -> {
                    markLoading = false
                    lastError = null
                }
                is Resource.Error -> {
                    markLoading = false
                    lastError = result.message
                }
                Resource.Loading -> markLoading = true
            }
            refreshUi()
        }
    }

    fun exportSelectedDate(entries: List<AttendanceSheetEntry>) {
        val selectedDate = _uiState.value.selectedDate ?: return
        if (entries.isEmpty()) {
            lastError = "No attendance rows available to export"
            refreshUi()
            return
        }
        viewModelScope.launch {
            exportLoading = true
            lastError = null
            refreshUi()

            when (
                val result = generateAttendancePdfUseCase(
                    selectedDate,
                    entries,
                    _uiState.value.statusFilter
                )
            ) {
                is Resource.Success -> {
                    exportLoading = false
                    _uiState.update { it.copy(generatedFilePath = result.data) }
                }
                is Resource.Error -> {
                    exportLoading = false
                    lastError = result.message
                }
                Resource.Loading -> exportLoading = true
            }
            refreshUi()
        }
    }

    fun clearGeneratedFilePath() {
        _uiState.update { it.copy(generatedFilePath = null) }
    }

    private fun refreshUi() {
        val currentUser = _uiState.value.currentUser
        val records = _uiState.value.records
        val mergedEmployees = mergeCurrentUser(currentUser, allEmployees)
        val availableDates = buildAvailableDates(records)
        val selectedDate = _uiState.value.selectedDate?.takeIf { it in availableDates }
            ?: availableDates.firstOrNull()
            ?: today()

        _uiState.update {
            it.copy(
                employees = mergedEmployees,
                availableDates = availableDates,
                selectedDate = selectedDate,
                selectedDateText = it.selectedDateText.ifBlank { selectedDate.toString() },
                canManageAttendance = currentUser?.accessRole?.canManageUsers == true,
                isLoading = employeeLoading || recordLoading || markLoading,
                isExporting = exportLoading,
                error = lastError
            )
        }
    }

    private fun buildAvailableDates(records: List<com.ept.tracker.domain.model.AttendanceRecord>): List<LocalDate> {
        return (listOf(today()) + records.map { it.date })
            .distinct()
            .sortedDescending()
    }

    private fun mergeCurrentUser(
        currentUser: Employee?,
        employees: List<Employee>
    ): List<Employee> {
        val merged = buildList {
            currentUser?.let(::add)
            employees.forEach(::add)
        }
        return merged
            .distinctBy(Employee::id)
            .sortedBy { it.name.lowercase() }
    }

    private fun today(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
}
