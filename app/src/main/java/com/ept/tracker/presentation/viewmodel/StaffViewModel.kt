package com.ept.tracker.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.ept.tracker.domain.model.Department
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.RbacRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class StaffScreenMode {
    ALL,
    STAFF,
    EMPLOYEE
}

class StaffViewModel : ViewModel() {

    private val _employees = MutableStateFlow<List<Employee>>(emptyList())
    val employees: StateFlow<List<Employee>> = _employees.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDept = MutableStateFlow("All Staff")
    val selectedDept: StateFlow<String> = _selectedDept.asStateFlow()

    private val _viewMode = MutableStateFlow("flat")
    val viewMode: StateFlow<String> = _viewMode.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSelectedDept(department: String) {
        _selectedDept.value = department
    }

    fun updateViewMode(mode: String) {
        _viewMode.value = mode
    }

    fun replaceEmployees(items: List<Employee>) {
        _employees.value = items
    }

    fun addEmployee(
        employee: Employee,
        currentUserRole: String
    ) {
        val targetRole = if (currentUserRole == "admin") {
            RbacRole.admin
        } else {
            RbacRole.employee
        }

        val newEmployee = employee.copy(
            id = System.currentTimeMillis().toString(),
            joiningDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
            avatar = "https://api.dicebear.com/7.x/avataaars/svg?seed=${employee.name}",
            rbacRole = targetRole
        )

        _employees.update { current -> current + newEmployee }
    }

    fun deleteEmployee(id: String) {
        _employees.update { current -> current.filterNot { it.id == id } }
    }

    fun filterEmployees(mode: StaffScreenMode = StaffScreenMode.ALL): List<Employee> {
        val filteredByMode = when (mode) {
            StaffScreenMode.ALL -> _employees.value
            StaffScreenMode.STAFF -> _employees.value.filter {
                it.rbacRole != RbacRole.employee
            }
            StaffScreenMode.EMPLOYEE -> _employees.value.filter {
                it.rbacRole == RbacRole.employee
            }
        }

        val filteredByDept = if (_selectedDept.value == "All Staff") {
            filteredByMode
        } else {
            filteredByMode.filter { it.department.displayName == _selectedDept.value }
        }

        val query = _searchQuery.value.trim()
        if (query.isBlank()) return filteredByDept

        return filteredByDept.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.role.contains(query, ignoreCase = true)
        }
    }

    fun groupByLeader(
        mode: StaffScreenMode = StaffScreenMode.ALL
    ): Map<Employee, List<Employee>> {
        val filtered = filterEmployees(mode)
        val leaders = filtered.filter { it.isTeamLeader }
        return leaders.associateWith { leader ->
            filtered.filter { member -> member.leaderId == leader.id }
        }
    }

    fun unassignedMembers(
        mode: StaffScreenMode = StaffScreenMode.ALL
    ): List<Employee> {
        return filterEmployees(mode).filter { !it.isTeamLeader && it.leaderId.isBlank() }
    }

    fun availableLeaders(department: String): List<Employee> {
        return _employees.value.filter {
            it.isTeamLeader && it.department == Department.fromString(department)
        }
    }
}
