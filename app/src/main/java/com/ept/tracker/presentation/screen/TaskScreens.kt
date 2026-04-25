package com.ept.tracker.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.TaskPriority
import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.domain.model.isAdmin
import com.ept.tracker.presentation.state.UiState
import com.ept.tracker.presentation.ui.components.EmptyState
import com.ept.tracker.presentation.ui.components.EptTextField
import com.ept.tracker.presentation.ui.components.EptTopBar
import com.ept.tracker.presentation.ui.components.ErrorBanner
import com.ept.tracker.presentation.ui.components.FilterPill
import com.ept.tracker.presentation.ui.components.ListItemCard
import com.ept.tracker.presentation.ui.components.LoadingOverlay
import com.ept.tracker.presentation.ui.components.PriorityChip
import com.ept.tracker.presentation.ui.components.ScreenHeaderCard
import com.ept.tracker.presentation.ui.components.SelectorField
import com.ept.tracker.presentation.ui.components.StatCard
import com.ept.tracker.presentation.ui.components.TaskStatusChip
import com.ept.tracker.presentation.viewmodel.TaskFormViewModel
import com.ept.tracker.presentation.viewmodel.TaskListViewModel
import com.ept.tracker.presentation.ui.theme.EptColors

@Composable
fun TaskListScreen(
    onNavigateToAdd: () -> Unit,
    onNavigateToEdit: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val viewModel: TaskListViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val completionRate = if (uiState.tasks.isNotEmpty()) {
        uiState.tasks.count { it.status == TaskStatus.COMPLETED }.toFloat() / uiState.tasks.size.toFloat()
    } else {
        0f
    }
    val completedCount = uiState.tasks.count { it.status == TaskStatus.COMPLETED }
    val totalCount = uiState.tasks.size

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold(
            topBar = { EptTopBar(title = if (uiState.currentUser?.accessRole == UserRole.EMPLOYEE) "My Tasks" else "Tasks", onBack = onBack) }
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
                        title = if (uiState.canAssignTasks) "Tasks" else "My Tasks",
                        subtitle = if (uiState.canAssignTasks) {
                            "Assign and track."
                        } else {
                            "Assigned work."
                        },
                        eyebrow = "Tasks"
                    )
                }
                if (uiState.canAssignTasks) {
                    item {
                        Button(
                            onClick = onNavigateToAdd,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(vertical = 16.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text(
                                text = "Add Task",
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
                item {
                    TaskEfficiencyCard(
                        title = "Efficiency Rate",
                        completionRate = completionRate,
                        completedCount = completedCount,
                        totalCount = totalCount
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill("All", uiState.statusFilter == null) { viewModel.onStatusFilterChange(null) }
                        listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED).forEach { status ->
                            FilterPill(status.displayName, uiState.statusFilter == status) {
                                viewModel.onStatusFilterChange(status)
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill("All roles", uiState.roleFilter == null) { viewModel.onRoleFilterChange(null) }
                        UserRole.entries.forEach { role ->
                            FilterPill(role.displayName, uiState.roleFilter == role) {
                                viewModel.onRoleFilterChange(role)
                            }
                        }
                    }
                }
                if (uiState.tasks.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyState(
                            icon = Icons.Default.TaskAlt,
                            title = "No tasks found",
                            message = if (uiState.canAssignTasks) "Assign the first task to start tracking work." else "No tasks are assigned to you yet.",
                            action = if (uiState.canAssignTasks) onNavigateToAdd else null,
                            actionLabel = "Add task"
                        )
                    }
                } else {
                    items(uiState.tasks, key = { it.id }) { task ->
                        val canManageTask = uiState.currentUser?.isAdmin == true || task.assignedBy == uiState.currentUser?.id
                        val assignmentLabel = when {
                            uiState.currentUser?.accessRole == UserRole.EMPLOYEE ->
                                "Assigned by ${task.assignedByName}"
                            canManageTask ->
                                "Assigned to ${task.assignedToName}"
                            else ->
                                "Assigned by ${task.assignedByName} to ${task.assignedToName}"
                        }
                        val accentColor = taskAccentColor(task.status)
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = accentColor.copy(alpha = 0.14f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TaskAlt,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = assignmentLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TaskStatusChip(task.status)
                                    if (canManageTask) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(onClick = { onNavigateToEdit(task.id) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit task")
                                        }
                                        IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete task")
                                        }
                                        }
                                    }
                                }
                            }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            task.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PriorityChip(task.priority)
                                            DeadlineBadge(task.deadline?.toString() ?: "-")
                                        }
                                    }
                                }
                                nextStatus(uiState.currentUser?.accessRole, task.status)?.let { next ->
                                    val actionLabel = when (next) {
                                        TaskStatus.IN_PROGRESS -> "Start Task"
                                        TaskStatus.COMPLETED -> "Mark Done"
                                        TaskStatus.REVIEWED -> "Send to Review"
                                        TaskStatus.PENDING -> "Move to Pending"
                                    }
                                    Button(
                                        onClick = { viewModel.updateStatus(task.id, next) },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                                    ) {
                                        Text(actionLabel)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskEfficiencyCard(
    title: String,
    completionRate: Float,
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    ListItemCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = "$completedCount of $totalCount tasks completed",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LinearProgressIndicator(
            progress = { completionRate.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        )
        Text(
            text = "${(completionRate * 100f).toInt()}% overall task efficiency",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeadlineBadge(deadlineText: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    ) {
        Text(
            text = "Deadline: $deadlineText",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun taskAccentColor(status: TaskStatus): Color = when (status) {
    TaskStatus.PENDING -> EptColors.StatusPending
    TaskStatus.IN_PROGRESS -> EptColors.StatusInProgress
    TaskStatus.COMPLETED -> EptColors.StatusCompleted
    TaskStatus.REVIEWED -> EptColors.StatusReviewed
}

@Composable
fun TaskFormScreen(
    taskId: String?,
    onSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val viewModel: TaskFormViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(taskId) {
        viewModel.resetForm()
        if (taskId != null) viewModel.loadTask(taskId)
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
                    title = if (taskId == null) "Add Task" else "Edit Task",
                    onBack = onBack
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 2.dp,
                    shadowElevation = 0.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (uiState.saveResult is UiState.Error) {
                            ErrorBanner(message = (uiState.saveResult as UiState.Error).message)
                        }
                        Button(
                            onClick = {
                                viewModel.saveTask(taskId)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = uiState.canAssignTasks,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 16.dp)
                        ) {
                            Text(if (taskId == null) "Create Task" else "Update Task")
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScreenHeaderCard(
                    title = if (taskId == null) "Create task" else "Update task",
                    subtitle = if (uiState.canAssignTasks) "Assign work." else "Staff only.",
                    eyebrow = "Task form"
                )
                if (!uiState.canAssignTasks) {
                    ListItemCard {
                        Text("Staff access required", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Open My Tasks instead.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                EptTextField(
                    value = uiState.title,
                    onValueChange = viewModel::onTitleChange,
                    label = "Title",
                    leadingIcon = Icons.Default.TaskAlt,
                    error = uiState.titleError,
                    enabled = uiState.canAssignTasks
                )
                EptTextField(
                    value = uiState.details,
                    onValueChange = viewModel::onDescriptionChange,
                    label = "Task Details",
                    error = uiState.descriptionError,
                    singleLine = false,
                    maxLines = 7,
                    placeholder = "Add the task summary, handoff context, and expected output.",
                    enabled = uiState.canAssignTasks
                )
                EmployeeDropdown(
                    employees = uiState.availableEmployees,
                    selectedId = uiState.assignedTo,
                    enabled = uiState.canAssignTasks,
                    onSelected = { employee ->
                        viewModel.onAssigneeChange(employee.id, employee.name)
                        viewModel.updateTaskField("targetRole", employee.accessRole.displayName)
                    }
                )
                PriorityDropdown(
                    selected = uiState.priority,
                    enabled = uiState.canAssignTasks,
                    onSelected = { viewModel.updateTaskField("priority", it.displayName) }
                )
                TaskStatusDropdown(
                    selected = uiState.status,
                    enabled = uiState.canAssignTasks,
                    onSelected = { viewModel.updateTaskField("status", it.name) }
                )
                EptTextField(
                    value = uiState.deadlineDateText,
                    onValueChange = viewModel::onDeadlineDateChange,
                    label = "Deadline Date",
                    leadingIcon = Icons.Default.CalendarMonth,
                    placeholder = "YYYY-MM-DD",
                    error = uiState.deadlineError,
                    enabled = uiState.canAssignTasks
                )
                EptTextField(
                    value = uiState.deadlineTimeText,
                    onValueChange = viewModel::onDeadlineTimeChange,
                    label = "Deadline Time (Optional)",
                    placeholder = "HH:MM",
                    error = uiState.deadlineError,
                    enabled = uiState.canAssignTasks
                )
                Spacer(modifier = Modifier.height(88.dp))
            }
        }
    }
}

private fun nextStatus(role: UserRole?, current: TaskStatus): TaskStatus? =
    if (role != UserRole.EMPLOYEE) null else when (current) {
        TaskStatus.PENDING -> TaskStatus.IN_PROGRESS
        TaskStatus.IN_PROGRESS -> TaskStatus.COMPLETED
        TaskStatus.COMPLETED, TaskStatus.REVIEWED -> null
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmployeeDropdown(
    employees: List<Employee>,
    selectedId: String,
    enabled: Boolean,
    onSelected: (Employee) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedEmployee = employees.firstOrNull { it.id == selectedId }

    Box {
        OutlinedButton(
            onClick = { if (enabled) expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Person, contentDescription = null)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Assignee", style = MaterialTheme.typography.labelMedium)
                    Text(selectedEmployee?.name ?: "Select employee", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            if (employees.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No employees available") },
                    onClick = { expanded = false }
                )
            } else {
                employees.forEach { employee ->
                    DropdownMenuItem(
                        text = { Text("${employee.name} (${employee.employeeId})") },
                        onClick = {
                            expanded = false
                            onSelected(employee)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriorityDropdown(
    selected: TaskPriority,
    enabled: Boolean,
    onSelected: (TaskPriority) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        SelectorField(
            label = "Priority",
            value = selected.displayName,
            leadingIcon = Icons.Default.Flag,
            onClick = { if (enabled) expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TaskPriority.entries.forEach { priority ->
                DropdownMenuItem(
                    text = { Text(priority.displayName) },
                    onClick = {
                        expanded = false
                        onSelected(priority)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskStatusDropdown(
    selected: TaskStatus,
    enabled: Boolean,
    onSelected: (TaskStatus) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        SelectorField(
            label = "Task Status",
            value = selected.displayName,
            leadingIcon = Icons.Default.Timelapse,
            onClick = { if (enabled) expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TaskStatus.entries.forEach { status ->
                DropdownMenuItem(
                    text = { Text(status.displayName) },
                    onClick = {
                        expanded = false
                        onSelected(status)
                    }
                )
            }
        }
    }
}
