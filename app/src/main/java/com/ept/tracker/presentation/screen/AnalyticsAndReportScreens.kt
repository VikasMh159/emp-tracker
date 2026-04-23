package com.ept.tracker.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.domain.model.Department
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.EmployeeStats
import com.ept.tracker.domain.model.RoleDistribution
import com.ept.tracker.presentation.ui.components.EptTextField
import com.ept.tracker.presentation.ui.components.EptTopBar
import com.ept.tracker.presentation.ui.components.EmptyState
import com.ept.tracker.presentation.ui.components.ErrorBanner
import com.ept.tracker.presentation.ui.components.ListItemCard
import com.ept.tracker.presentation.ui.components.LoadingOverlay
import com.ept.tracker.presentation.ui.components.RatingBar
import com.ept.tracker.presentation.ui.components.ScreenHeaderCard
import com.ept.tracker.presentation.ui.components.SectionHeader
import com.ept.tracker.presentation.ui.components.SelectorField
import com.ept.tracker.presentation.ui.components.StatCard
import com.ept.tracker.presentation.viewmodel.AnalyticsViewModel
import com.ept.tracker.presentation.viewmodel.EmployeeListViewModel
import com.ept.tracker.presentation.viewmodel.ReportViewModel
import com.github.mikephil.charting.charts.BarChart as MpBarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import com.github.mikephil.charting.highlight.Highlight

@Composable
fun AnalyticsScreen(onBack: (() -> Unit)? = null) {
    val viewModel: AnalyticsViewModel = hiltViewModel()
    val employeeListViewModel: EmployeeListViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val employeeUiState by employeeListViewModel.uiState.collectAsState()

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold(topBar = { EptTopBar(title = "Stats", onBack = onBack) }) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ScreenHeaderCard(
                        title = "Analytics overview",
                        subtitle = "Track completed work, compare top performers, and monitor role distribution from Firestore task and user data.",
                        eyebrow = "Analytics"
                    )
                }
                item {
                    if (uiState.performanceMetrics.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.BarChart,
                            title = "No performance data",
                            message = "Completed task counts will appear here once tasks are assigned."
                        )
                    } else {
                        PerformanceBarChart(stats = uiState.performanceMetrics)
                    }
                }
                item {
                    ListItemCard {
                        Text("Leaderboard", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Swipe sideways to review more performers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            uiState.leaderboard.forEachIndexed { index, stat ->
                                LeaderboardCard(rank = index + 1, stat = stat)
                            }
                        }
                    }
                }
                item {
                    if (uiState.roleDistribution.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.PieChart,
                            title = "No role distribution",
                            message = "Active user roles will appear here once users are available."
                        )
                    } else {
                        RoleDistributionChart(
                            distribution = uiState.roleDistribution,
                            employees = employeeUiState.employees
                        )
                    }
                }
                uiState.error?.let { message ->
                    item { ErrorBanner(message = message) }
                }
            }
        }
    }
}

@Composable
private fun PerformanceBarChart(stats: List<EmployeeStats>) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val barColor = MaterialTheme.colorScheme.primary.toArgb()
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.toArgb()
    val labels = stats.map { it.employeeName.take(10) }
    var selectedLabel by remember { mutableStateOf(stats.first().employeeName) }
    var selectedRating by remember { mutableStateOf(ratingOf(stats.first())) }
    var chartRef by remember { mutableStateOf<MpBarChart?>(null) }
    ListItemCard {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Performance Metrics", style = MaterialTheme.typography.titleLarge)
                    Text("$selectedLabel - ${String.format("%.1f", selectedRating)} rating", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row {
                    IconButton(onClick = { chartRef?.moveViewToX((chartRef?.lowestVisibleX ?: 0f) - 1f) }) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous") }
                    IconButton(onClick = { chartRef?.moveViewToX((chartRef?.lowestVisibleX ?: 0f) + 1f) }) { Icon(Icons.Default.ChevronRight, contentDescription = "Next") }
                }
            }
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                AndroidView(
                    factory = { context ->
                        MpBarChart(context).apply {
                            chartRef = this
                            description.isEnabled = false
                            setFitBars(true)
                            setDrawGridBackground(false)
                            setDrawBarShadow(false)
                            setPinchZoom(false)
                            setScaleEnabled(false)
                            setDragEnabled(true)
                            setVisibleXRangeMinimum(3f)
                            setVisibleXRangeMaximum(3f)
                            axisRight.isEnabled = false
                            legend.isEnabled = false
                            setExtraOffsets(8f, 8f, 8f, 8f)
                            axisLeft.apply {
                                axisMinimum = 0f
                                axisMaximum = 5.2f
                                granularity = 1f
                                textColor = labelColor
                                gridColor = gridLineColor
                            }
                            xAxis.apply {
                                position = XAxis.XAxisPosition.BOTTOM
                                granularity = 1f
                                setDrawGridLines(false)
                                textColor = labelColor
                                valueFormatter = IndexAxisValueFormatter(labels)
                            }
                            setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                                override fun onValueSelected(e: com.github.mikephil.charting.data.Entry?, h: Highlight?) {
                                    val index = e?.x?.toInt() ?: return
                                    selectedLabel = stats[index].employeeName
                                    selectedRating = ratingOf(stats[index])
                                }
                                override fun onNothingSelected() = Unit
                            })
                        }
                    },
                    update = { chart ->
                        val entries = stats.mapIndexed { index, stat -> BarEntry(index.toFloat(), ratingOf(stat)) }
                        val dataSet = BarDataSet(entries, "Ratings").apply {
                            color = barColor
                            valueTextColor = labelColor
                            valueTextSize = 11f
                        }
                        chart.data = BarData(dataSet).apply { barWidth = 0.58f }
                        chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
                        chart.invalidate()
                    },
                    modifier = Modifier.fillMaxWidth().height(260.dp).padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun RoleDistributionChart(distribution: List<RoleDistribution>, employees: List<Employee>) {
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer
    ).map { it.toArgb() }

    ListItemCard {
        Text("Role Distribution", style = MaterialTheme.typography.titleLarge)
        Text(
            "Role counts are shown as compact cards. Swipe sideways if needed.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            distribution.forEachIndexed { index, item ->
                    Surface(
                    modifier = Modifier.width(150.dp).height(110.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        palette.getOrElse(index) { MaterialTheme.colorScheme.primary.toArgb() }.let { androidx.compose.ui.graphics.Color(it).copy(alpha = 0.28f) }
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.role.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(item.count.toString(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        val staffRoles = employees.map { it.role }.filter { it.isNotBlank() && isStaff(it) }.distinct().sorted()
        val employeeRoles = employees.map { it.role }.filter { it.isNotBlank() && isEmployee(it) }.distinct().sorted()
        if (staffRoles.isNotEmpty()) {
            Text("Staff", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                staffRoles.forEach { role ->
                    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                        Text(role, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (employeeRoles.isNotEmpty()) {
            Text("Employee", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                employeeRoles.forEach { role ->
                    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                        Text(role, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun ratingOf(stat: EmployeeStats): Float = (stat.taskCompletionRate / 100f * 5f).coerceIn(0f, 5f)

@Composable
private fun LeaderboardCard(rank: Int, stat: EmployeeStats) {
    val rating = ratingOf(stat)
    Surface(
        modifier = Modifier.width(220.dp).height(190.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (rank <= 3) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("#$rank", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text(String.format("%.1f", rating), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stat.employeeName, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(stat.role.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { (stat.taskCompletionRate / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
                Text("${stat.completedTasks}/${stat.totalTasks} tasks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun isStaff(role: String): Boolean = role in setOf(
    "CEO", "CTO", "COO", "CFO", "Engineering Lead", "Product Manager", "Project Manager",
    "HR Manager", "Marketing Manager", "Account Manager", "Office Admin"
)

private fun isEmployee(role: String): Boolean = role in setOf(
    "Frontend Developer", "Backend Developer", "Full Stack Developer", "Senior Developer",
    "Junior Developer", "Mobile App Developer", "DevOps Engineer", "Cloud Architect",
    "Security Engineer", "QA Engineer", "Automation Tester", "UX Designer", "UI Designer",
    "Product Designer", "UX Researcher", "Data Scientist", "Data Analyst",
    "Machine Learning Engineer", "Content Writer", "SEO Specialist", "Sales Executive",
    "Customer Success", "Recruiter"
)

@Composable
fun ReportsScreen(onBack: (() -> Unit)? = null) {
    val viewModel: ReportViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    var exportType by remember { mutableStateOf("CSV") }

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold(topBar = { EptTopBar(title = "Reports", onBack = onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScreenHeaderCard(
                    title = "Reports and exports",
                    subtitle = "Generate filtered CSV exports for performance reviews, leadership reporting, or audit handoff.",
                    eyebrow = "Exports"
                )
                ListItemCard {
                    Text("Export options", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { exportType = "CSV"; viewModel.generateReport() },
                            modifier = Modifier.weight(1f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null)
                            Text("CSV", modifier = Modifier.padding(start = 8.dp))
                        }
                        OutlinedButton(
                            onClick = { exportType = "Text"; viewModel.generateReport() },
                            modifier = Modifier.weight(1f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Default.Summarize, contentDescription = null)
                            Text("Text", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    Text(
                        "Selected export: $exportType",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ListItemCard {
                    Text("Report filters", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Choose department, date window, and rating range to export the slice of review data you need.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DepartmentReportDropdown(uiState.selectedDepartment, viewModel::onDepartmentChange)
                EptTextField(
                    value = uiState.startDateText,
                    onValueChange = viewModel::onStartDateChange,
                    label = "Start Date",
                    placeholder = "YYYY-MM-DD"
                )
                EptTextField(
                    value = uiState.endDateText,
                    onValueChange = viewModel::onEndDateChange,
                    label = "End Date",
                    placeholder = "YYYY-MM-DD"
                )
                EptTextField(
                    value = uiState.minRating.toString(),
                    onValueChange = { it.toFloatOrNull()?.let(viewModel::onMinRatingChange) },
                    label = "Minimum Rating"
                )
                EptTextField(
                    value = uiState.maxRating.toString(),
                    onValueChange = { it.toFloatOrNull()?.let(viewModel::onMaxRatingChange) },
                    label = "Maximum Rating"
                )
                Button(
                    onClick = viewModel::generateReport,
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null)
                    Text("Generate $exportType Report", modifier = Modifier.padding(start = 8.dp))
                }
                ListItemCard {
                    Text("Recent and upcoming reports", style = MaterialTheme.typography.titleLarge)
                    ReportTimelineRow(
                        title = "Weekly performance digest",
                        subtitle = "Recent export for leadership review",
                        icon = Icons.Default.Description
                    )
                    ReportTimelineRow(
                        title = "Monthly workforce audit",
                        subtitle = "Upcoming compliance handoff",
                        icon = Icons.Default.Schedule
                    )
                }
                ListItemCard {
                    Text("Intelligence audit", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Executive summary: team output, rating thresholds, and department filters are aligned for management reporting.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                uiState.generatedFilePath?.let { path ->
                    ListItemCard {
                        Text("Report generated", style = MaterialTheme.typography.titleMedium)
                        Text(path, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                uiState.error?.let { message ->
                    ErrorBanner(message = message)
                }
            }
        }
    }
}

@Composable
private fun ReportTimelineRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DepartmentReportDropdown(
    selected: Department?,
    onSelected: (Department?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        SelectorField(
            label = "Department",
            value = selected?.displayName ?: "All Departments",
            onClick = { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("All Departments") },
                onClick = {
                    expanded = false
                    onSelected(null)
                }
            )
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
