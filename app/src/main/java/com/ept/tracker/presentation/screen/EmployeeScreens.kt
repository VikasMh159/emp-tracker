package com.ept.tracker.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.domain.model.Department
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.Gender
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.presentation.state.DirectorySection
import com.ept.tracker.presentation.state.UiState
import com.ept.tracker.presentation.ui.components.ConfirmationDialog
import com.ept.tracker.presentation.ui.components.DepartmentBadge
import com.ept.tracker.presentation.ui.components.DetailRow
import com.ept.tracker.presentation.ui.components.EmptyState
import com.ept.tracker.presentation.ui.components.EptTextField
import com.ept.tracker.presentation.ui.components.EptTopBar
import com.ept.tracker.presentation.ui.components.EmployeeAvatar
import com.ept.tracker.presentation.ui.components.ErrorBanner
import com.ept.tracker.presentation.ui.components.FilterPill
import com.ept.tracker.presentation.ui.components.InlineActionHint
import com.ept.tracker.presentation.ui.components.ListItemCard
import com.ept.tracker.presentation.ui.components.LoadingOverlay
import com.ept.tracker.presentation.ui.components.ScreenHeaderCard
import com.ept.tracker.presentation.ui.components.SelectorField
import com.ept.tracker.presentation.ui.components.StatCard
import com.ept.tracker.presentation.viewmodel.EmployeeFormViewModel
import com.ept.tracker.presentation.viewmodel.EmployeeListViewModel
import com.ept.tracker.presentation.viewmodel.StaffScreenMode

private val staffRoleOptions = listOf(
    "CEO", "CTO", "COO", "CFO", "Engineering Lead", "Product Manager", "Project Manager", "HR Manager", "Marketing Manager", "Account Manager", "Office Admin"
)
private val employeeRoleOptions = listOf(
    "Frontend Developer", "Backend Developer", "Full Stack Developer", "Senior Developer", "Junior Developer", "Mobile App Developer", "DevOps Engineer", "Cloud Architect", "Security Engineer", "QA Engineer", "Automation Tester", "UX Designer", "UI Designer", "Product Designer", "UX Researcher", "Data Scientist", "Data Analyst", "Machine Learning Engineer", "Content Writer", "SEO Specialist", "Sales Executive", "Customer Success", "Recruiter"
)

private enum class AddProfileType {
    STAFF,
    EMPLOYEE
}

@Composable
fun EmployeeListScreen(
    onOpenStaffSection: () -> Unit,
    onOpenEmployeeSection: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val viewModel: EmployeeListViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val staffCount = uiState.employees.size
    val employeeCount = uiState.employees.count { it.accessRole == UserRole.EMPLOYEE }

    Scaffold(topBar = { EptTopBar(title = "Staff", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeaderCard(
                title = "Staff and employee lists",
                subtitle = "Open dedicated staff lists or employee lists from here.",
                eyebrow = "Workspace"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard("Staff", staffCount.toString(), Icons.Default.Badge, modifier = Modifier.weight(1f))
                StatCard("Employees", employeeCount.toString(), Icons.Default.Groups, modifier = Modifier.weight(1f))
            }
            ListItemCard {
                Text("Browse workspace lists", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Use Staff Lists for all staff roles. Use Employee Lists for employee-only browsing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onOpenStaffSection,
                    modifier = Modifier
                        .weight(1f)
                        .height(68.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Text("Open Staff Lists")
                }
                OutlinedButton(
                    onClick = onOpenEmployeeSection,
                    modifier = Modifier
                        .weight(1f)
                        .height(68.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Text("Open Employee Lists")
                }
            }
        }
    }
}

@Composable
fun EmployeeSectionScreen(
    mode: String,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToEdit: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val viewModel: EmployeeListViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var addProfileType by rememberSaveable { mutableStateOf(AddProfileType.EMPLOYEE) }
    val isTeamsMode = mode.equals("teams", ignoreCase = true)
    val screenMode = if (mode.equals("employee", ignoreCase = true)) StaffScreenMode.EMPLOYEE else StaffScreenMode.ALL
    val screenTitle = when {
        isTeamsMode -> "Teams"
        screenMode == StaffScreenMode.EMPLOYEE -> "Employee Lists"
        else -> "Staff Lists"
    }
    val addDialogTitle = when {
        addProfileType == AddProfileType.STAFF -> "Add Staff"
        else -> "Add Employee"
    }
    val canOpenAddDialog = !isTeamsMode && uiState.canManageUsers && (
        screenMode == StaffScreenMode.EMPLOYEE || uiState.currentUser?.accessRole == UserRole.ADMIN
    )
    val displayedEmployees = remember(
        uiState.employees,
        uiState.searchQuery,
        uiState.selectedDepartment,
        uiState.selectedRole,
        uiState.selectedRoleName,
        screenMode
    ) {
        viewModel.filterEmployees(screenMode)
    }
    val hierarchyGroups = remember(
        uiState.employees,
        uiState.searchQuery,
        uiState.selectedDepartment,
        uiState.selectedRole,
        uiState.selectedRoleName,
        screenMode
    ) {
        viewModel.groupByLeader(screenMode)
    }
    val roleMentions = remember(screenMode, isTeamsMode) {
        when {
            isTeamsMode -> emptyList()
            screenMode == StaffScreenMode.EMPLOYEE -> employeeRoleOptions
            else -> staffRoleOptions
        }
    }

    LaunchedEffect(screenMode) {
        viewModel.onSectionChange(
            if (screenMode == StaffScreenMode.EMPLOYEE) DirectorySection.EMPLOYEES else DirectorySection.ALL
        )
    }

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold(
            topBar = {
                EptTopBar(
                    title = screenTitle,
                    onBack = onBack
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ScreenHeaderCard(
                        title = when {
                            isTeamsMode -> "Teams"
                            screenMode == StaffScreenMode.EMPLOYEE -> "Employee Lists"
                            else -> "Staff Lists"
                        },
                        subtitle = when {
                            isTeamsMode -> "Browse team leaders and the employees working under them."
                            screenMode == StaffScreenMode.EMPLOYEE -> "Browse employee lists with search, role filters, and add flow."
                            else -> "Browse staff lists with search, role filters, and add flow."
                        },
                        eyebrow = "People"
                    )
                }
                if (canOpenAddDialog) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (screenMode == StaffScreenMode.ALL && uiState.currentUser?.accessRole == UserRole.ADMIN) {
                                Button(
                                    onClick = {
                                        addProfileType = AddProfileType.STAFF
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Text("Add Staff")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        addProfileType = AddProfileType.EMPLOYEE
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Text("Add Employee")
                                }
                            }
                        }
                    }
                }
                item {
                    EptTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        label = "Search",
                        leadingIcon = Icons.Default.PersonSearch,
                        placeholder = "Name or role"
                    )
                }
                if (!isTeamsMode) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterPill("All roles", uiState.selectedRoleName == null) {
                                viewModel.onRoleNameFilterChange(null)
                            }
                            roleMentions.forEach { role ->
                                FilterPill(role, uiState.selectedRoleName == role) {
                                    viewModel.onRoleNameFilterChange(if (uiState.selectedRoleName == role) null else role)
                                }
                            }
                        }
                    }
                }
                uiState.error?.let { message ->
                    item { ErrorBanner(message = message) }
                }
                if (uiState.employees.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyState(
                            icon = Icons.Default.Groups,
                            title = when {
                                isTeamsMode -> "No teams yet"
                                screenMode == StaffScreenMode.EMPLOYEE -> "No employees yet"
                                else -> "No staff yet"
                            },
                            message = if (isTeamsMode) "Add team leaders and members to see the structure." else "Start by creating the first staff or employee profile for your workspace."
                        )
                    }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        isTeamsMode -> "Teams"
                                        screenMode == StaffScreenMode.EMPLOYEE -> "Employee Lists"
                                        else -> "Staff Lists"
                                    },
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = displayedEmployees.size.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (displayedEmployees.isEmpty()) {
                        item {
                            EmptyState(
                                icon = if (screenMode == StaffScreenMode.EMPLOYEE) Icons.Default.Person else Icons.Default.Groups,
                                title = when {
                                    isTeamsMode -> "No teams found"
                                    screenMode == StaffScreenMode.EMPLOYEE -> "No employees found"
                                    else -> "No staff found"
                                },
                                message = emptyDirectoryMessage(
                                    uiState.selectedRole,
                                    uiState.selectedDepartment,
                                    when {
                                        isTeamsMode -> "teams"
                                        screenMode == StaffScreenMode.EMPLOYEE -> "employees"
                                        else -> "staff"
                                    }
                                )
                            )
                        }
                    } else if (isTeamsMode) {
                        items(hierarchyGroups.entries.toList(), key = { "leader-${it.key.id}" }) { (leader, reports) ->
                            HierarchyGroupCard(
                                leader = leader,
                                reports = reports,
                                onNavigateToDetail = onNavigateToDetail,
                                onNavigateToEdit = onNavigateToEdit,
                                onDelete = viewModel::onDeleteClick
                            )
                        }
                    } else {
                        items(displayedEmployees, key = { it.id }) { employee ->
                            StaffMemberCard(
                                employee = employee,
                                onNavigateToDetail = onNavigateToDetail,
                                onNavigateToEdit = onNavigateToEdit,
                                onDelete = viewModel::onDeleteClick
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEmployeeDialog(
            title = addDialogTitle,
            mode = if (addProfileType == AddProfileType.STAFF) StaffScreenMode.ALL else StaffScreenMode.EMPLOYEE,
            canCreateAdmin = uiState.currentUser?.accessRole == UserRole.ADMIN,
            onDismiss = { showAddDialog = false },
            onSubmit = { name, role, department, email, contact, gender, isTeamLeader, leaderId ->
                viewModel.addEmployee(
                    name = name,
                    role = role,
                    department = department,
                    email = email,
                    contact = contact,
                    gender = gender,
                    isTeamLeader = isTeamLeader,
                    leaderId = leaderId,
                    mode = screenMode
                )
                showAddDialog = false
            }
        )
    }

    if (uiState.showDeleteDialog && uiState.employeeToDelete != null) {
        ConfirmationDialog(
            title = "Remove Staff Profile",
            message = "Mark ${uiState.employeeToDelete?.name} as inactive?",
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::onDeleteDismiss
        )
    }
}

@Composable
private fun HierarchyGroupCard(
    leader: Employee,
    reports: List<Employee>,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToEdit: (String) -> Unit,
    onDelete: (Employee) -> Unit
) {
    var expanded by rememberSaveable(leader.id) { mutableStateOf(true) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmployeeAvatar(
                    name = leader.name,
                    imageUrl = leader.avatar.ifBlank { leader.profileImageUrl.orEmpty() },
                    size = 60.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(leader.name, style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        DepartmentBadge(leader.department)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                "${reports.size} members",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse team" else "Expand team",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                reports.forEach { employee ->
                    TeamMemberRow(
                        employee = employee,
                        onNavigateToDetail = onNavigateToDetail,
                        onNavigateToEdit = onNavigateToEdit,
                        onDelete = onDelete
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun TeamMemberRow(
    employee: Employee,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToEdit: (String) -> Unit,
    onDelete: (Employee) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToDetail(employee.id) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmployeeAvatar(
                name = employee.name,
                imageUrl = employee.avatar.ifBlank { employee.profileImageUrl.orEmpty() },
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(employee.name, style = MaterialTheme.typography.titleMedium)
                Text(employee.role.ifBlank { employee.email }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onNavigateToEdit(employee.id) }) {
                Icon(Icons.Default.Edit, contentDescription = "Edit staff")
            }
            IconButton(onClick = { onDelete(employee) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete staff")
            }
        }
    }
}

private fun emptyDirectoryMessage(
    selectedRole: UserRole?,
    selectedDepartment: Department?,
    targetLabel: String
): String {
    val rolePart = selectedRole?.displayName?.let { "$it role" }
    val departmentPart = selectedDepartment?.displayName?.let { "$it department" }
    val context = listOfNotNull(rolePart, departmentPart).joinToString(" in ")
    return if (context.isBlank()) {
        "Try another search, department, or add a $targetLabel profile."
    } else {
        "No $targetLabel match the current filters for $context. Try another search or filter."
    }
}

@Composable
private fun AddEmployeeDialog(
    title: String,
    mode: StaffScreenMode,
    canCreateAdmin: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Department, String, String, Gender, Boolean, String) -> Unit
) {
    val isEmployeeMode = mode == StaffScreenMode.EMPLOYEE
    var name by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var department by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("") }
    var isTeamLeader by rememberSaveable { mutableStateOf(false) }
    var leaderId by rememberSaveable { mutableStateOf("") }
    val roleOptions = if (isEmployeeMode) employeeRoleOptions else staffRoleOptions

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isEmployeeMode) {
                        "This flow creates employee profiles only. Team leaders in the dropdown are filtered from the current department."
                    } else if (canCreateAdmin) {
                        "This flow creates staff profiles for manager, team leader, HR, and admin-level staff."
                    } else {
                        "This flow creates employees under your managed team."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                EptTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name",
                    leadingIcon = Icons.Default.Person
                )
                RoleDropdown(
                    options = roleOptions,
                    selected = role,
                    label = if (isEmployeeMode) "Employee Role" else "Staff Role",
                    placeholder = if (isEmployeeMode) "Select employee role" else "Select staff role",
                    onSelected = { role = it }
                )
                DepartmentDropdown(
                    selected = department,
                    placeholder = "Select department",
                    onSelected = {
                        department = it.name
                        leaderId = ""
                    }
                )
                EptTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email",
                    leadingIcon = Icons.Default.Email
                )
                EptTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = "Contact",
                    leadingIcon = Icons.Default.Call
                )
                GenderDropdown(
                    selected = gender,
                    placeholder = "Select gender",
                    onSelected = { gender = it.name }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() &&
                    role.isNotBlank() &&
                    department.isNotBlank() &&
                    gender.isNotBlank() &&
                    email.isNotBlank() &&
                    contact.isNotBlank(),
                onClick = {
                    onSubmit(
                        name.trim(),
                        role.trim(),
                        Department.fromString(department),
                        email.trim(),
                        contact.trim(),
                        Gender.entries.first { it.name == gender },
                        isTeamLeader,
                        leaderId
                    )
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GenderDropdown(
    selected: String,
    placeholder: String,
    onSelected: (Gender) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        SelectorField(
            label = "Gender",
            value = selected.ifBlank { placeholder },
            onClick = { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 168.dp)
        ) {
            Gender.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.name) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun RoleDropdown(
    options: List<String>,
    selected: String,
    label: String = "Role",
    placeholder: String = "Select role",
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        SelectorField(
            label = label,
            value = selected.ifBlank { placeholder },
            onClick = { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 260.dp)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun LeaderDropdown(
    leaders: List<Employee>,
    selectedLeaderId: String,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLeader = leaders.firstOrNull { it.id == selectedLeaderId }

    Box {
        SelectorField(
            label = "Leader",
            value = selectedLeader?.name ?: "No leader",
            onClick = { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("No leader") },
                onClick = {
                    expanded = false
                    onSelected("")
                }
            )
            leaders.forEach { leader ->
                DropdownMenuItem(
                    text = { Text(leader.name) },
                    onClick = {
                        expanded = false
                        onSelected(leader.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun StaffMemberCard(
    employee: Employee,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToEdit: (String) -> Unit,
    onDelete: (Employee) -> Unit
) {
    ListItemCard(onClick = { onNavigateToDetail(employee.id) }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            EmployeeAvatar(
                name = employee.name,
                imageUrl = employee.avatar.ifBlank { employee.profileImageUrl.orEmpty() },
                size = 56.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(employee.name, style = MaterialTheme.typography.titleLarge)
                    Text(employee.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DepartmentBadge(employee.department)
                    Text(
                        text = employee.employeeId,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                InlineActionHint("View staff details")
            }
            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = { onNavigateToEdit(employee.id) }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit staff")
                }
                IconButton(onClick = { onDelete(employee) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete staff")
                }
            }
        }
    }
}

@Composable
fun EmployeeFormScreen(
    employeeId: String?,
    onSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val viewModel: EmployeeFormViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(employeeId) {
        viewModel.resetForm()
        if (employeeId != null) viewModel.loadEmployee(employeeId)
    }
    LaunchedEffect(uiState.saveResult) {
        if (uiState.saveResult is UiState.Success) {
            viewModel.clearSaveResult()
            onSuccess()
        }
    }

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold(
            topBar = {
                EptTopBar(
                    title = if (employeeId == null) "Add Staff" else "Edit Staff",
                    onBack = onBack
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScreenHeaderCard(
                    title = if (employeeId == null) "Create staff profile" else "Update staff profile",
                    subtitle = "Keep identity, department, and contact information complete so analytics and auth stay accurate.",
                    eyebrow = "Staff form"
                )
                EptTextField(
                    value = uiState.name,
                    onValueChange = viewModel::onNameChange,
                    label = "Full Name",
                    leadingIcon = Icons.Default.Person,
                    error = uiState.nameError
                )
                EptTextField(
                    value = uiState.employeeId,
                    onValueChange = viewModel::onEmployeeIdChange,
                    label = "Employee ID",
                    leadingIcon = Icons.Default.Badge,
                    error = uiState.employeeIdError
                )
                DepartmentDropdown(
                    selected = uiState.department.name,
                    onSelected = viewModel::onDepartmentChange
                )
                RoleDropdown(
                    options = if (uiState.accessRole == UserRole.EMPLOYEE) employeeRoleOptions else staffRoleOptions,
                    selected = uiState.role,
                    onSelected = viewModel::onRoleChange
                )
                uiState.roleError?.let { ErrorBanner(message = it) }
                EptTextField(
                    value = uiState.joiningDateText,
                    onValueChange = viewModel::onJoiningDateChange,
                    label = "Joining Date",
                    placeholder = "YYYY-MM-DD",
                    error = uiState.joiningDateError
                )
                EptTextField(
                    value = uiState.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Email",
                    leadingIcon = Icons.Default.Email,
                    error = uiState.emailError
                )
                EptTextField(
                    value = uiState.contact,
                    onValueChange = viewModel::onContactChange,
                    label = "Contact",
                    leadingIcon = Icons.Default.Call,
                    error = uiState.contactError
                )
                if (uiState.saveResult is UiState.Error) {
                    ErrorBanner(message = (uiState.saveResult as UiState.Error).message)
                }
                Button(
                    onClick = { viewModel.saveEmployee(employeeId) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Text(if (employeeId == null) "Create Staff" else "Update Staff")
                }
            }
        }
    }
}

@Composable
fun EmployeeDetailScreen(
    employeeId: String,
    onNavigateToEdit: (String) -> Unit,
    onNavigateToPerformance: (String) -> Unit,
    onNavigateToTasks: () -> Unit,
    onBack: () -> Unit
) {
    val viewModel: EmployeeFormViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val listViewModel: EmployeeListViewModel = hiltViewModel()
    val listState by listViewModel.uiState.collectAsState()
    val leader = listState.employees.firstOrNull { it.id == uiState.managerId }
    val teamMembers = listState.employees.filter { it.managerId == employeeId || it.leaderId == employeeId }

    LaunchedEffect(employeeId) {
        viewModel.resetForm()
        viewModel.loadEmployee(employeeId)
    }

    Scaffold(topBar = { EptTopBar(title = "Staff Detail", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeaderCard(
                title = uiState.name.ifBlank { "Staff profile" },
                subtitle = "${uiState.role.ifBlank { "Role pending" }} | ${uiState.employeeId.ifBlank { "ID pending" }}",
                eyebrow = "Profile"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = "Department",
                    value = uiState.department.displayName,
                    icon = Icons.Default.Workspaces,
                    modifier = Modifier.weight(1f)
                )
                StatCard("Employee ID", uiState.employeeId.ifBlank { "-" }, Icons.Default.Badge, modifier = Modifier.weight(1f))
            }

            ListItemCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmployeeAvatar(
                        name = uiState.name.ifBlank { "?" },
                        imageUrl = uiState.profileImageUrl,
                        size = 72.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(uiState.name, style = MaterialTheme.typography.headlineSmall)
                        DepartmentBadge(uiState.department)
                    }
                }
                DetailRow("Employee ID", uiState.employeeId)
                DetailRow("Email", uiState.email)
                DetailRow("Contact", uiState.contact)
                DetailRow("Joining Date", uiState.joiningDateText)
            }

            ListItemCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Team & hierarchy", style = MaterialTheme.typography.titleLarge)
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                DetailRow("Reports To", leader?.name.orEmpty())
                if (teamMembers.isEmpty()) {
                    Text(
                        "No direct reports linked yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    teamMembers.forEach { member ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(member.name, style = MaterialTheme.typography.titleMedium)
                                Text(member.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onNavigateToEdit(employeeId) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                Text("Edit Profile")
            }

            Button(
                onClick = { onNavigateToPerformance(employeeId) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                Text("Review Performance")
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            OutlinedButton(
                onClick = onNavigateToTasks,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                Text("Open Tasks")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DepartmentDropdown(
    selected: String,
    placeholder: String = "Select department",
    onSelected: (Department) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        SelectorField(
            label = "Department",
            value = selected.takeIf { it.isNotBlank() }?.let { Department.fromString(it).displayName } ?: placeholder,
            onClick = { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 220.dp)
        ) {
            Department.entries.forEach { department ->
                DropdownMenuItem(
                    text = { Text(department.displayName) },
                    onClick = {
                        expanded = false
                        onSelected(department)
                    }
                )
            }
        }
    }
}
