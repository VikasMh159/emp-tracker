package com.ept.tracker.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.presentation.ui.components.EptTextField
import com.ept.tracker.presentation.ui.components.EptTopBar
import com.ept.tracker.presentation.ui.components.EmployeeAvatar
import com.ept.tracker.presentation.ui.components.FilterPill
import com.ept.tracker.presentation.ui.components.ListItemCard
import com.ept.tracker.presentation.ui.components.LoadingOverlay
import com.ept.tracker.presentation.ui.components.ScreenHeaderCard
import com.ept.tracker.presentation.viewmodel.EmployeeListViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(onBack: (() -> Unit)? = null) {
    val viewModel: EmployeeListViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val selectedDate = rememberSaveable { mutableStateOf("2024-05-13") }
    val attendanceMap = remember { mutableStateMapOf<String, String>() }
    val employees = uiState.employees.filter { it.accessRole == UserRole.EMPLOYEE }

    LoadingOverlay(isLoading = uiState.isLoading) {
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
                    title = "Attendance register",
                    subtitle = "Pick a date, then toggle each employee as present or absent.",
                    eyebrow = "Attendance"
                    )
                }
                item {
                    EptTextField(
                    value = selectedDate.value,
                    onValueChange = { selectedDate.value = it },
                    label = "Selected Date",
                    leadingIcon = Icons.Default.CalendarMonth,
                    placeholder = "YYYY-MM-DD"
                    )
                }
                item {
                    FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("2024-05-13", "2024-05-14", "2024-05-15").forEach { quickDate ->
                        FilterPill(
                            label = quickDate,
                            selected = selectedDate.value == quickDate,
                            onClick = { selectedDate.value = quickDate }
                        )
                    }
                }
                }
                item {
                    ListItemCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Team attendance", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${employees.size} employees",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                }
                items(employees, key = { it.id }) { employee ->
                    val key = "${employee.id}-${selectedDate.value}"
                    val currentStatus = attendanceMap[key] ?: "Present"
                    ListItemCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EmployeeAvatar(
                                    name = employee.name,
                                    imageUrl = employee.profileImageUrl,
                                    size = 44.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(employee.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        employee.department.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { attendanceMap[key] = "Present" },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("P")
                                }
                                OutlinedButton(
                                    onClick = { attendanceMap[key] = "Absent" },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("A")
                                }
                            }
                        }
                        Text(
                            "Status for ${selectedDate.value}: $currentStatus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
