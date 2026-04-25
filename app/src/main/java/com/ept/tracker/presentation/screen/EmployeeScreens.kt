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
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.domain.model.Department
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.Gender
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.domain.model.isEffectiveTeamLeader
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
    "Admin", "Administrator", "CEO", "CTO", "COO", "CFO", "Engineering Lead", "Engineering Manager", "Android Team Lead", "Product Manager", "Project Manager", "HR Manager", "Marketing Manager", "Account Manager", "Office Admin"
)
private val employeeRoleOptions = listOf(
    "Android Developer", "Frontend Developer", "Backend Developer", "Full Stack Developer", "Senior Developer", "Junior Developer", "Mobile App Developer", "DevOps Engineer", "Cloud Architect", "Security Engineer", "QA Engineer", "Automation Tester", "UX Designer", "UI Designer", "Product Designer", "UX Researcher", "Data Scientist", "Data Analyst", "Machine Learning Engineer", "Content Writer", "SEO Specialist", "Sales Executive", "Customer Success", "Recruiter"
)
private const val MIN_TEAM_MEMBERS = 3
private const val MAX_TEAM_MEMBERS = 7

private fun normalizeContactInput(value: String): String = value.filter(Char::isDigit).take(10)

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
                title = "People",
                subtitle = "Staff and employees.",
                eyebrow = "Workspace"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard("Staff", staffCount.toString(), Icons.Default.Badge, modifier = Modifier.weight(1f))
                StatCard("Employees", employeeCount.toString(), Icons.Default.Groups, modifier = Modifier.weight(1f))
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Text("Staff")
                }
                Button(
                    onClick = onOpenEmployeeSection,
                    modifier = Modifier
                        .weight(1f)
                        .height(68.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Text("Employees")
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
    var selectedLeaderForAdd by remember { mutableStateOf<Employee?>(null) }
    val isTeamsMode = mode.equals("teams", ignoreCase = true)
    val screenMode = when {
        isTeamsMode -> StaffScreenMode.ALL
        mode.equals("employee", ignoreCase = true) -> StaffScreenMode.EMPLOYEE
        else -> StaffScreenMode.STAFF
    }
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
    val dynamicStaffRoles = remember(uiState.employees) {
        mergeRoleOptions(
            baseOptions = staffRoleOptions,
            employees = uiState.employees,
            targetAccessRole = UserRole.EMPLOYEE,
            includeMatchingAccessRole = false
        )
    }
    val dynamicEmployeeRoles = remember(uiState.employees) {
        mergeRoleOptions(
            baseOptions = employeeRoleOptions,
            employees = uiState.employees,
            targetAccessRole = UserRole.EMPLOYEE,
            includeMatchingAccessRole = true
        )
    }
    val teamGroups = remember(
        uiState.employees,
        uiState.searchQuery,
        uiState.selectedDepartment,
        uiState.selectedRole,
        uiState.selectedRoleName,
        screenMode
    ) {
        viewModel.getLeaders(screenMode).associateWith { leader ->
            viewModel.getMembers(leader.id, screenMode)
        }
    }
    val roleMentions = remember(screenMode, isTeamsMode, dynamicEmployeeRoles, dynamicStaffRoles) {
        when {
            isTeamsMode -> emptyList()
            screenMode == StaffScreenMode.EMPLOYEE -> dynamicEmployeeRoles
            else -> dynamicStaffRoles
        }
    }
    val configuredTeamGroups = remember(teamGroups) {
        teamGroups.filterValues { reports -> reports.size >= MIN_TEAM_MEMBERS }
    }
    val setupTeamGroups = remember(teamGroups) {
        teamGroups.filterValues { reports -> reports.size < MIN_TEAM_MEMBERS }
    }
    val leaderCandidates = remember(uiState.employees) {
        uiState.employees.filter { it.isEffectiveTeamLeader }
    }
    val dialogMode = when {
        isTeamsMode -> StaffScreenMode.EMPLOYEE
        addProfileType == AddProfileType.STAFF -> StaffScreenMode.STAFF
        else -> StaffScreenMode.EMPLOYEE
    }
    val dialogRoleOptions = if (dialogMode == StaffScreenMode.EMPLOYEE) dynamicEmployeeRoles else dynamicStaffRoles
    val assignableEmployees = remember(uiState.employees, selectedLeaderForAdd?.id) {
        selectedLeaderForAdd?.id?.let(viewModel::getAssignableEmployeesForLeader).orEmpty()
    }

    LaunchedEffect(screenMode) {
        viewModel.onSectionChange(
            if (screenMode == StaffScreenMode.EMPLOYEE) DirectorySection.EMPLOYEES else DirectorySection.ALL
        )
    }
    LaunchedEffect(uiState.addState) {
        if (uiState.addState is UiState.Success) {
            selectedLeaderForAdd = null
            showAddDialog = false
            viewModel.clearAddState()
        }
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
                            isTeamsMode -> "Leaders and members."
                            screenMode == StaffScreenMode.EMPLOYEE -> "Search and manage."
                            else -> "Search and manage."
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
                            if (screenMode == StaffScreenMode.STAFF && uiState.currentUser?.accessRole == UserRole.ADMIN) {
                                Button(
                                    onClick = {
                                        viewModel.clearAddState()
                                        addProfileType = AddProfileType.STAFF
                                        selectedLeaderForAdd = null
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
                                        viewModel.clearAddState()
                                        addProfileType = AddProfileType.EMPLOYEE
                                        selectedLeaderForAdd = null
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
                if (((isTeamsMode && teamGroups.isEmpty()) || (!isTeamsMode && uiState.employees.isEmpty())) && !uiState.isLoading) {
                    item {
                        EmptyState(
                            icon = Icons.Default.Groups,
                            title = when {
                                isTeamsMode -> "No teams yet"
                                screenMode == StaffScreenMode.EMPLOYEE -> "No employees yet"
                                else -> "No staff yet"
                            },
                            message = if (isTeamsMode) "No team structure yet." else "No profiles yet."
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
                                    text = if (isTeamsMode) (configuredTeamGroups.size + setupTeamGroups.size).toString() else displayedEmployees.size.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (!isTeamsMode && displayedEmployees.isEmpty()) {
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
                        if (configuredTeamGroups.isNotEmpty()) {
                            item {
                                ListItemCard {
                                    Text("Active Teams", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "Teams become visible here after they reach at least $MIN_TEAM_MEMBERS members. The add button disables automatically at $MAX_TEAM_MEMBERS members.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(configuredTeamGroups.entries.toList(), key = { "leader-${it.key.id}" }) { (leader, reports) ->
                                HierarchyGroupCard(
                                    leader = leader,
                                    reports = reports,
                                    onNavigateToDetail = onNavigateToDetail,
                                    onNavigateToEdit = onNavigateToEdit,
                                    onDelete = viewModel::onDeleteClick,
                                    canAddMember = uiState.canManageUsers && reports.size < MAX_TEAM_MEMBERS,
                                    teamStatusMessage = null,
                                    onAddMember = {
                                        addProfileType = AddProfileType.EMPLOYEE
                                        selectedLeaderForAdd = leader
                                        showAddDialog = true
                                    }
                                )
                            }
                        }
                        if (setupTeamGroups.isNotEmpty()) {
                            item {
                                ListItemCard {
                                    Text("Teams In Setup", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "These leaders are below the minimum size. Add members until the team reaches $MIN_TEAM_MEMBERS and it will move into Active Teams automatically.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(setupTeamGroups.entries.toList(), key = { "setup-leader-${it.key.id}" }) { (leader, reports) ->
                                HierarchyGroupCard(
                                    leader = leader,
                                    reports = reports,
                                    onNavigateToDetail = onNavigateToDetail,
                                    onNavigateToEdit = onNavigateToEdit,
                                    onDelete = viewModel::onDeleteClick,
                                    canAddMember = uiState.canManageUsers && reports.size < MAX_TEAM_MEMBERS,
                                    teamStatusMessage = if (reports.size == 0) {
                                        "Add at least $MIN_TEAM_MEMBERS members before this team appears in Active Teams."
                                    } else {
                                        "${MIN_TEAM_MEMBERS - reports.size} more member${if (MIN_TEAM_MEMBERS - reports.size == 1) "" else "s"} needed for this team to go live."
                                    },
                                    onAddMember = {
                                        addProfileType = AddProfileType.EMPLOYEE
                                        selectedLeaderForAdd = leader
                                        showAddDialog = true
                                    }
                                )
                            }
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

    if (showAddDialog && selectedLeaderForAdd != null) {
        AssignExistingEmployeeDialog(
            leader = selectedLeaderForAdd!!,
            employees = assignableEmployees,
            onDismiss = {
                viewModel.clearAddState()
                selectedLeaderForAdd = null
                showAddDialog = false
            },
            onAssign = { employeeId ->
                viewModel.assignExistingEmployeeToLeader(employeeId = employeeId, leaderId = selectedLeaderForAdd!!.id)
                selectedLeaderForAdd = null
                showAddDialog = false
            }
        )
    } else if (showAddDialog) {
        AddEmployeeDialog(
            title = addDialogTitle,
            mode = dialogMode,
            canCreateAdmin = uiState.currentUser?.accessRole == UserRole.ADMIN,
            roleOptions = dialogRoleOptions,
            leaders = leaderCandidates,
            presetDepartment = selectedLeaderForAdd?.department,
            presetLeaderId = selectedLeaderForAdd?.id,
            errorMessage = uiState.error,
            onDismiss = {
                viewModel.clearAddState()
                selectedLeaderForAdd = null
                showAddDialog = false
            },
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
                    mode = dialogMode
                )
            }
        )
    }

    if (uiState.showDeleteDialog && uiState.employeeToDelete != null) {
        ConfirmationDialog(
            title = "Delete Profile",
            message = "Delete ${uiState.employeeToDelete?.name} from the app and Firebase?",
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
    onDelete: (Employee) -> Unit,
    canAddMember: Boolean,
    teamStatusMessage: String?,
    onAddMember: () -> Unit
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { expanded = !expanded },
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
                        DepartmentBadge(leader.department)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onAddMember,
                        enabled = canAddMember
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (canAddMember) "Add member" else "Team full",
                            tint = if (canAddMember) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse team" else "Expand team",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (teamStatusMessage != null || !canAddMember) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = teamStatusMessage ?: "Team is full. Remove a member before adding another.",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
    ListItemCard(onClick = { onNavigateToDetail(employee.id) }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                EmployeeAvatar(
                    name = employee.name,
                    imageUrl = employee.avatar.ifBlank { employee.profileImageUrl.orEmpty() },
                    size = 48.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(employee.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        employee.role.ifBlank { employee.accessRole.displayName },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = "ID: ${employee.employeeId.ifBlank { "-" }}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    IconButton(onClick = { onNavigateToEdit(employee.id) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit member")
                    }
                    IconButton(onClick = { onDelete(employee) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete member")
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TeamMemberDetail(
                        label = "Email",
                        value = employee.email.ifBlank { "-" }
                    )
                    TeamMemberDetail(
                        label = "Department",
                        value = employee.department.displayName
                    )
                    TeamMemberDetail(
                        label = "Contact",
                        value = employee.contact.ifBlank { "-" }
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamMemberDetail(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value.ifBlank { "-" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AssignExistingEmployeeDialog(
    leader: Employee,
    employees: List<Employee>,
    onDismiss: () -> Unit,
    onAssign: (String) -> Unit
) {
    var selectedEmployeeId by rememberSaveable(leader.id) { mutableStateOf("") }
    val selectedEmployee = employees.firstOrNull { it.id == selectedEmployeeId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Existing Employee") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Assign an existing employee to ${leader.name}. No new account is created here, and only employees without a team are shown.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SelectorField(
                    label = "Team Leader",
                    value = leader.name,
                    onClick = {}
                )
                if (employees.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "No unassigned employees are available right now.",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    ExistingEmployeeDropdown(
                        employees = employees,
                        selectedEmployeeId = selectedEmployeeId,
                        onSelected = { selectedEmployeeId = it }
                    )
                    selectedEmployee?.let { employee ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(employee.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    employee.role.ifBlank { employee.accessRole.displayName },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    employee.employeeId.ifBlank { "-" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedEmployeeId.isNotBlank(),
                onClick = { onAssign(selectedEmployeeId) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add To Team")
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
private fun ExistingEmployeeDropdown(
    employees: List<Employee>,
    selectedEmployeeId: String,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedEmployee = employees.firstOrNull { it.id == selectedEmployeeId }

    Box {
        SelectorField(
            label = "Employee",
            value = selectedEmployee?.let { "${it.name} (${it.employeeId})" } ?: "Select existing employee",
            onClick = { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 240.dp)
        ) {
            employees.forEach { employee ->
                DropdownMenuItem(
                    text = { Text("${employee.name} (${employee.employeeId})") },
                    onClick = {
                        expanded = false
                        onSelected(employee.id)
                    }
                )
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

private fun mergeRoleOptions(
    baseOptions: List<String>,
    employees: List<Employee>,
    targetAccessRole: UserRole,
    includeMatchingAccessRole: Boolean
): List<String> {
    val discovered = employees
        .filter { employee ->
            if (includeMatchingAccessRole) {
                employee.accessRole == targetAccessRole
            } else {
                employee.accessRole != targetAccessRole
            }
        }
        .mapNotNull { employee ->
            employee.role.trim().takeIf { it.isNotBlank() }
        }

    return (baseOptions + discovered)
        .distinctBy { it.lowercase() }
        .sortedBy { it.lowercase() }
}

@Composable
private fun AddEmployeeDialog(
    title: String,
    mode: StaffScreenMode,
    canCreateAdmin: Boolean,
    roleOptions: List<String>,
    leaders: List<Employee>,
    presetDepartment: Department? = null,
    presetLeaderId: String? = null,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Department, String, String, Gender, Boolean, String) -> Unit
) {
    val isEmployeeMode = mode == StaffScreenMode.EMPLOYEE
    var name by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var department by rememberSaveable { mutableStateOf(presetDepartment?.name.orEmpty()) }
    var gender by rememberSaveable { mutableStateOf("") }
    var isTeamLeader by rememberSaveable { mutableStateOf(false) }
    var leaderId by rememberSaveable { mutableStateOf(presetLeaderId.orEmpty()) }
    val filteredLeaders = remember(leaders, department, presetLeaderId) {
        leaders.filter { leader ->
            presetLeaderId != null || department.isBlank() || leader.department == Department.fromString(department)
        }
    }
    val lockedLeader = leaders.firstOrNull { it.id == presetLeaderId }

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
                errorMessage?.let { message ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = message,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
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
                if (presetDepartment != null) {
                    SelectorField(
                        label = "Department",
                        value = presetDepartment.displayName,
                        onClick = {}
                    )
                } else {
                    DepartmentDropdown(
                        selected = department,
                        placeholder = "Select department",
                        onSelected = {
                            department = it.name
                            leaderId = ""
                        }
                    )
                }
                if (isEmployeeMode) {
                    if (lockedLeader != null) {
                        SelectorField(
                            label = "Team Leader",
                            value = lockedLeader.name,
                            onClick = {}
                        )
                    } else {
                        LeaderDropdown(
                            leaders = filteredLeaders,
                            selectedLeaderId = leaderId,
                            onSelected = { leaderId = it }
                        )
                    }
                }
                EptTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email",
                    leadingIcon = Icons.Default.Email
                )
                EptTextField(
                    value = contact,
                    onValueChange = { contact = normalizeContactInput(it) },
                    label = "Contact",
                    leadingIcon = Icons.Default.Call,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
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
                    contact.length == 10,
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
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                EmployeeAvatar(
                    name = employee.name,
                    imageUrl = employee.avatar.ifBlank { employee.profileImageUrl.orEmpty() },
                    size = 52.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        employee.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        employee.role.ifBlank { employee.accessRole.displayName },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        employee.employeeId,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onNavigateToEdit(employee.id) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit staff")
                    }
                    IconButton(onClick = { onDelete(employee) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete staff")
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StaffInfoChip(employee.accessRole.displayName, Modifier.weight(1f))
                StaffInfoChip(employee.department.displayName, Modifier.weight(1f))
            }
            InlineActionHint("View details")
        }
    }
}

@Composable
private fun StaffInfoChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = text.ifBlank { "-" },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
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
                    subtitle = "Identity and contact.",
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
                    error = uiState.contactError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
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
