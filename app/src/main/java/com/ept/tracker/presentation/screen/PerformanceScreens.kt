package com.ept.tracker.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.presentation.state.UiState
import com.ept.tracker.presentation.ui.components.EmptyState
import com.ept.tracker.presentation.ui.components.EptTextField
import com.ept.tracker.presentation.ui.components.EptTopBar
import com.ept.tracker.presentation.ui.components.ErrorBanner
import com.ept.tracker.presentation.ui.components.ListItemCard
import com.ept.tracker.presentation.ui.components.LoadingOverlay
import com.ept.tracker.presentation.ui.components.RatingBar
import com.ept.tracker.presentation.ui.components.ScoreSlider
import com.ept.tracker.presentation.ui.components.ScreenHeaderCard
import com.ept.tracker.presentation.ui.components.StatCard
import com.ept.tracker.presentation.viewmodel.EmployeeFormViewModel
import com.ept.tracker.presentation.viewmodel.PerformanceViewModel
import kotlinx.datetime.LocalDate

@Composable
fun PerformanceScreen(
    employeeId: String,
    onNavigateToAdd: (String) -> Unit,
    onBack: () -> Unit
) {
    val employeeViewModel: EmployeeFormViewModel = hiltViewModel()
    val performanceViewModel: PerformanceViewModel = hiltViewModel()
    val employeeState by employeeViewModel.uiState.collectAsState()
    val uiState by performanceViewModel.listState.collectAsState()

    LaunchedEffect(employeeId) {
        employeeViewModel.resetForm()
        employeeViewModel.loadEmployee(employeeId)
        performanceViewModel.loadEvaluations(employeeId)
    }

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold(topBar = { EptTopBar(title = "Performance", onBack = onBack) }) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    val latestRating = uiState.evaluations.firstOrNull()?.overallRating ?: 0f
                    val averageRating = if (uiState.evaluations.isNotEmpty()) {
                        uiState.evaluations.map { it.overallRating }.average().toFloat()
                    } else {
                        0f
                    }
                    ScreenHeaderCard(
                        title = employeeState.name.ifBlank { "Performance history" },
                        subtitle = "${employeeState.role.ifBlank { "Role pending" }} | Evaluation history and rating snapshots.",
                        eyebrow = "Reviews"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            label = "Latest Rating",
                            value = String.format("%.1f", latestRating),
                            icon = Icons.Default.Star,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Average",
                            value = String.format("%.1f", averageRating),
                            icon = Icons.Default.Insights,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (uiState.evaluations.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyState(
                            icon = Icons.Default.Star,
                            title = "No evaluations yet",
                            message = "Add the first evaluation to begin tracking employee performance trends.",
                            action = { onNavigateToAdd(employeeId) },
                            actionLabel = "Add evaluation"
                        )
                    }
                } else {
                    items(uiState.evaluations, key = { it.id }) { evaluation ->
                        ListItemCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(evaluation.period, style = MaterialTheme.typography.titleLarge)
                                    RatingBar(evaluation.overallRating)
                                }
                                Text(
                                    text = evaluation.remarks.ifBlank { "No remarks added." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Evaluated at: ${evaluation.evaluatedAt ?: "-"}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                item {
                    androidx.compose.material3.Button(
                        onClick = { onNavigateToAdd(employeeId) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
                    ) {
                        Text("Add Evaluation")
                    }
                }
            }
        }
    }
}

@Composable
fun EvaluationFormScreen(
    employeeId: String,
    onSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val employeeViewModel: EmployeeFormViewModel = hiltViewModel()
    val performanceViewModel: PerformanceViewModel = hiltViewModel()
    val employeeState by employeeViewModel.uiState.collectAsState()
    val uiState by performanceViewModel.formState.collectAsState()

    LaunchedEffect(employeeId) {
        employeeViewModel.resetForm()
        performanceViewModel.resetForm()
        employeeViewModel.loadEmployee(employeeId)
    }
    LaunchedEffect(employeeState.employeeId, employeeState.name) {
        if (employeeState.name.isNotBlank() && uiState.employeeId.isBlank()) {
            performanceViewModel.initForm(
                Employee(
                    id = employeeId,
                    employeeId = employeeState.employeeId,
                    name = employeeState.name,
                    department = employeeState.department,
                    role = employeeState.role,
                    joiningDate = LocalDate.parse(employeeState.joiningDateText)
                )
            )
        }
    }
    LaunchedEffect(uiState.saveResult) {
        if (uiState.saveResult is UiState.Success) {
            performanceViewModel.clearSaveResult()
            onSuccess()
        }
    }

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold(topBar = { EptTopBar(title = "Add Evaluation", onBack = onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScreenHeaderCard(
                    title = employeeState.name.ifBlank { "Employee evaluation" },
                    subtitle = "${uiState.period.ifBlank { "Current review cycle" }} | Capture a balanced performance review.",
                    eyebrow = "Evaluation form"
                )
                ScoreSlider("Quality of Work", uiState.qualityOfWork, performanceViewModel::onQualityChange, Icons.Default.Star)
                ScoreSlider("Timeliness", uiState.timeliness, performanceViewModel::onTimelinessChange, Icons.Default.Schedule)
                ScoreSlider("Attendance", uiState.attendance, performanceViewModel::onAttendanceChange, Icons.Default.CheckCircle)
                ScoreSlider("Communication", uiState.communication, performanceViewModel::onCommunicationChange, Icons.Default.RecordVoiceOver)
                ScoreSlider("Innovation", uiState.innovation, performanceViewModel::onInnovationChange, Icons.Default.TipsAndUpdates)
                ListItemCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Overall rating", style = MaterialTheme.typography.titleMedium)
                        RatingBar(uiState.overallRating)
                    }
                }
                EptTextField(
                    value = uiState.remarks,
                    onValueChange = performanceViewModel::onRemarksChange,
                    label = "Remarks",
                    singleLine = false,
                    maxLines = 5,
                    error = uiState.remarksError,
                    placeholder = "Summarize achievements, concerns, and next steps."
                )
                if (uiState.saveResult is UiState.Error) {
                    ErrorBanner(message = (uiState.saveResult as UiState.Error).message)
                }
                androidx.compose.material3.Button(
                    onClick = performanceViewModel::saveEvaluation,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Text("Save Evaluation")
                }
            }
        }
    }
}
