package com.ept.tracker.presentation.screen

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.domain.model.AttendanceRecord
import com.ept.tracker.domain.model.AttendanceSheetEntry
import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.presentation.ui.components.EmptyState
import com.ept.tracker.presentation.ui.components.EmployeeAvatar
import com.ept.tracker.presentation.ui.components.ErrorBanner
import com.ept.tracker.presentation.ui.components.EptTopBar
import com.ept.tracker.presentation.ui.components.EptTextField
import com.ept.tracker.presentation.ui.components.ListItemCard
import com.ept.tracker.presentation.ui.components.LoadingOverlay
import com.ept.tracker.presentation.ui.components.ScreenHeaderCard
import com.ept.tracker.presentation.ui.components.SelectorField
import com.ept.tracker.presentation.viewmodel.AttendanceViewModel
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private data class AttendanceSheetRow(
    val employeeId: String,
    val employeeCode: String,
    val name: String,
    val roleName: String,
    val departmentName: String,
    val status: AttendanceStatus,
    val checkIn: String,
    val checkOut: String,
    val halfDay: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(onBack: (() -> Unit)? = null) {
    val viewModel: AttendanceViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val today = remember {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
    val selectedDate = uiState.selectedDate ?: today
    val statusFilter = uiState.statusFilter
    val isTodaySheet = selectedDate == today
    val sheetRows = remember(uiState.records, uiState.employees, selectedDate, today) {
        buildAttendanceSheetRows(
            selectedDate = selectedDate,
            today = today,
            employees = uiState.employees,
            records = uiState.records
        )
    }
    val searchedRows = remember(sheetRows, uiState.searchQuery, uiState.canManageAttendance) {
        if (!uiState.canManageAttendance) {
            sheetRows
        } else {
            val query = uiState.searchQuery.trim()
            if (query.isBlank()) {
                sheetRows
            } else {
                sheetRows.filter { row ->
                    row.name.contains(query, ignoreCase = true) ||
                        row.employeeCode.contains(query, ignoreCase = true) ||
                        row.roleName.contains(query, ignoreCase = true) ||
                        row.departmentName.contains(query, ignoreCase = true)
                }
            }
        }
    }
    val filteredRows = remember(searchedRows, uiState.statusFilter) {
        statusFilter?.let { status ->
            searchedRows.filter { it.status == status }
        } ?: searchedRows
    }
    val countsByStatus = remember(searchedRows) { searchedRows.groupingBy { it.status }.eachCount() }

    LaunchedEffect(uiState.generatedFilePath) {
        val path = uiState.generatedFilePath
        if (!path.isNullOrBlank()) {
            Toast.makeText(context, "Attendance PDF downloaded", Toast.LENGTH_LONG).show()
            viewModel.clearGeneratedFilePath()
        }
    }

    LoadingOverlay(isLoading = uiState.isLoading || uiState.isExporting) {
        Scaffold(topBar = { EptTopBar(title = "Attendance", onBack = onBack) }) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    ScreenHeaderCard(
                        title = "Attendance",
                        subtitle = "Daily sheet and archive.",
                        eyebrow = "Attendance"
                    )
                }
                uiState.error?.let { message ->
                    item { ErrorBanner(message = message) }
                }
                item {
                    ListItemCard {
                        Text(if (isTodaySheet) "Today" else selectedDate.toString(), style = MaterialTheme.typography.titleLarge)
                        if (uiState.canManageAttendance) {
                            EptTextField(
                                value = uiState.searchQuery,
                                onValueChange = viewModel::onSearchQueryChange,
                                label = "Search employee",
                                placeholder = "Name, ID, role, or department",
                                leadingIcon = Icons.Default.Search
                            )
                        }
                        EptTextField(
                            value = uiState.selectedDateText,
                            onValueChange = viewModel::onDateTextChange,
                            label = "Date",
                            placeholder = "YYYY-MM-DD",
                            leadingIcon = Icons.Default.CalendarMonth,
                            trailingIcon = {
                                OutlinedButton(onClick = viewModel::applyTypedDate) {
                                    Text("Apply")
                                }
                            }
                        )
                        AttendanceDateDropdown(
                            availableDates = uiState.availableDates,
                            selectedDate = selectedDate,
                            onSelected = viewModel::onDateSelected
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.exportSelectedDate(
                                        filteredRows.map { it.toSheetEntry(selectedDate) }
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                enabled = filteredRows.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 14.dp)
                            ) {
                                androidx.compose.material3.Icon(Icons.Default.Download, contentDescription = null)
                                Text("Download PDF", modifier = Modifier.padding(start = 8.dp))
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Selected filter", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        statusFilter?.displayName ?: "All statuses",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    ListItemCard {
                        Text("Sheet summary", style = MaterialTheme.typography.titleLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AttendanceSummaryPill(
                                label = "All",
                                count = searchedRows.size,
                                status = null,
                                selected = statusFilter == null,
                                onClick = { viewModel.onStatusFilterChange(null) }
                            )
                            AttendanceSummaryPill(
                                "Present",
                                countsByStatus[AttendanceStatus.PRESENT] ?: 0,
                                AttendanceStatus.PRESENT,
                                statusFilter == AttendanceStatus.PRESENT,
                                onClick = { viewModel.onStatusFilterChange(AttendanceStatus.PRESENT) }
                            )
                            AttendanceSummaryPill(
                                "Late",
                                countsByStatus[AttendanceStatus.LATE] ?: 0,
                                AttendanceStatus.LATE,
                                statusFilter == AttendanceStatus.LATE,
                                onClick = { viewModel.onStatusFilterChange(AttendanceStatus.LATE) }
                            )
                            AttendanceSummaryPill(
                                "Absent",
                                countsByStatus[AttendanceStatus.ABSENT] ?: 0,
                                AttendanceStatus.ABSENT,
                                statusFilter == AttendanceStatus.ABSENT,
                                onClick = { viewModel.onStatusFilterChange(AttendanceStatus.ABSENT) }
                            )
                            AttendanceSummaryPill(
                                "Half Day",
                                countsByStatus[AttendanceStatus.HALF_DAY] ?: 0,
                                AttendanceStatus.HALF_DAY,
                                statusFilter == AttendanceStatus.HALF_DAY,
                                onClick = { viewModel.onStatusFilterChange(AttendanceStatus.HALF_DAY) }
                            )
                        }
                    }
                }
                if (filteredRows.isEmpty()) {
                    item {
                        EmptyState(
                            icon = if (isTodaySheet) Icons.AutoMirrored.Filled.FactCheck else Icons.Default.History,
                            title = if (statusFilter != null) {
                                "No ${statusFilter.displayName.lowercase()} employees"
                            } else if (uiState.searchQuery.isNotBlank() && uiState.canManageAttendance) {
                                "No matching employees"
                            } else if (isTodaySheet) {
                                "No profiles available"
                            } else {
                                "No attendance history for $selectedDate"
                            },
                            message = if (statusFilter != null) {
                                "Clear the filter."
                            } else if (uiState.searchQuery.isNotBlank() && uiState.canManageAttendance) {
                                "Try another search."
                            } else if (isTodaySheet) {
                                "No profiles loaded."
                            } else {
                                "Pick another date."
                            }
                        )
                    }
                } else {
                    items(filteredRows, key = { "${selectedDate}_${it.employeeId}" }) { row ->
                        AttendanceRowCard(
                            row = row,
                            editable = uiState.canManageAttendance && isTodaySheet,
                            onUpdateStatus = { status -> viewModel.markAttendance(row.employeeId, status) }
                        )
                    }
                }
            }
        }
    }
}

private fun buildAttendanceSheetRows(
    selectedDate: LocalDate,
    today: LocalDate,
    employees: List<Employee>,
    records: List<AttendanceRecord>
): List<AttendanceSheetRow> {
    val profileById = employees.associateBy { it.id }
    val selectedRecords = records.filter { it.date == selectedDate }
    val recordByEmployeeId = selectedRecords.associateBy { it.employeeId }

    return if (selectedDate == today) {
        employees
            .sortedBy { it.name.lowercase() }
            .map { employee ->
                val record = recordByEmployeeId[employee.id]
                AttendanceSheetRow(
                    employeeId = employee.id,
                    employeeCode = employee.employeeId.ifBlank { record?.employeeCode.orEmpty() },
                    name = employee.name,
                    roleName = employee.role.ifBlank { employee.accessRole.displayName },
                    departmentName = employee.department.displayName,
                    status = record?.status ?: employee.attendanceStatus,
                    checkIn = record?.checkIn.orEmpty(),
                    checkOut = record?.checkOut.orEmpty(),
                    halfDay = record?.halfDay ?: (employee.attendanceStatus == AttendanceStatus.HALF_DAY)
                )
            }
    } else {
        val recordOnlyRows = selectedRecords
            .filter { it.employeeId !in profileById }
            .sortedBy { it.employeeName.lowercase() }
            .map { record ->
                AttendanceSheetRow(
                    employeeId = record.employeeId,
                    employeeCode = record.employeeCode,
                    name = record.employeeName.ifBlank { "Unknown Employee" },
                    roleName = record.roleName.ifBlank { "Employee" },
                    departmentName = record.department?.displayName.orEmpty().ifBlank { "-" },
                    status = record.status,
                    checkIn = record.checkIn,
                    checkOut = record.checkOut,
                    halfDay = record.halfDay
                )
            }
        val employeeRows = employees
            .sortedBy { it.name.lowercase() }
            .map { employee ->
                val record = recordByEmployeeId[employee.id]
                AttendanceSheetRow(
                    employeeId = employee.id,
                    employeeCode = employee.employeeId.ifBlank { record?.employeeCode.orEmpty() },
                    name = employee.name,
                    roleName = employee.role.ifBlank { employee.accessRole.displayName },
                    departmentName = employee.department.displayName,
                    status = record?.status ?: AttendanceStatus.ABSENT,
                    checkIn = record?.checkIn.orEmpty(),
                    checkOut = record?.checkOut.orEmpty(),
                    halfDay = record?.halfDay ?: false
                )
            }
        (employeeRows + recordOnlyRows)
            .distinctBy { it.employeeId }
            .sortedBy { it.name.lowercase() }
    }
}

@Composable
private fun AttendanceDateDropdown(
    availableDates: List<LocalDate>,
    selectedDate: LocalDate,
    onSelected: (LocalDate) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        SelectorField(
            label = "Attendance Date",
            value = selectedDate.toString(),
            leadingIcon = Icons.Default.CalendarMonth,
            onClick = { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                availableDates.forEach { date ->
                    DropdownMenuItem(
                        text = { Text(date.toString()) },
                        onClick = {
                            expanded = false
                            onSelected(date)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendanceRowCard(
    row: AttendanceSheetRow,
    editable: Boolean,
    onUpdateStatus: (AttendanceStatus) -> Unit
) {
    ListItemCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmployeeAvatar(name = row.name, imageUrl = null, size = 46.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        row.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${row.roleName} | ${row.departmentName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        row.employeeCode.ifBlank { row.employeeId },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            AttendanceStatusPill(status = row.status)
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Check In", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(row.checkIn.ifBlank { "-" }, style = MaterialTheme.typography.bodyMedium)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Check Out", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(row.checkOut.ifBlank { "-" }, style = MaterialTheme.typography.bodyMedium)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Half Day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (row.halfDay) "Yes" else "No", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (editable) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttendanceActionButton("P", row.status == AttendanceStatus.PRESENT) {
                    onUpdateStatus(AttendanceStatus.PRESENT)
                }
                AttendanceActionButton("Late", row.status == AttendanceStatus.LATE) {
                    onUpdateStatus(AttendanceStatus.LATE)
                }
                AttendanceActionButton("A", row.status == AttendanceStatus.ABSENT) {
                    onUpdateStatus(AttendanceStatus.ABSENT)
                }
                AttendanceActionButton("Half Day", row.status == AttendanceStatus.HALF_DAY) {
                    onUpdateStatus(AttendanceStatus.HALF_DAY)
                }
            }
        }
    }
}

@Composable
private fun AttendanceActionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    if (selected) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(label)
        }
    }
}

@Composable
private fun AttendanceSummaryPill(
    label: String,
    count: Int,
    status: AttendanceStatus?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val (containerColor, contentColor) = if (status != null) {
        statusColors(status)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f) to MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) containerColor else containerColor.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = contentColor.copy(alpha = if (selected) 0.45f else 0.22f)
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor)
            Text(count.toString(), style = MaterialTheme.typography.titleSmall, color = contentColor)
        }
    }
}

private fun AttendanceSheetRow.toSheetEntry(date: LocalDate): AttendanceSheetEntry =
    AttendanceSheetEntry(
        employeeId = employeeId,
        employeeCode = employeeCode,
        employeeName = name,
        departmentName = departmentName,
        roleName = roleName,
        date = date,
        status = status,
        checkIn = checkIn,
        checkOut = checkOut,
        halfDay = halfDay
    )

@Composable
private fun AttendanceStatusPill(status: AttendanceStatus) {
    val (containerColor, contentColor) = statusColors(status)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            status.displayName,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor
        )
    }
}

@Composable
private fun statusColors(status: AttendanceStatus): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> {
    return when (status) {
        AttendanceStatus.PRESENT -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f) to MaterialTheme.colorScheme.primary
        AttendanceStatus.LATE -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.58f) to MaterialTheme.colorScheme.tertiary
        AttendanceStatus.ABSENT -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f) to MaterialTheme.colorScheme.error
        AttendanceStatus.HALF_DAY -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.58f) to MaterialTheme.colorScheme.secondary
    }
}
