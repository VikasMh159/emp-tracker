package com.ept.tracker.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.domain.model.Department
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
import com.ept.tracker.presentation.viewmodel.ReportViewModel
import com.github.mikephil.charting.charts.BarChart as MpBarChart
import com.github.mikephil.charting.charts.PieChart as MpPieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import com.github.mikephil.charting.highlight.Highlight

@Composable
fun AnalyticsScreen(onBack: (() -> Unit)? = null) {
    val viewModel: AnalyticsViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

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
                        title = "Analytics",
                        subtitle = "Stats and roles.",
                        eyebrow = "Analytics"
                    )
                }
                if (!uiState.canViewAnalytics && uiState.currentUser != null) {
                    item {
                        EmptyState(
                            icon = Icons.Default.BarChart,
                            title = "Analytics unavailable",
                            message = "Staff only."
                        )
                    }
                } else {
                    item {
                        if (uiState.performanceMetrics.isEmpty()) {
                            EmptyState(
                                icon = Icons.Default.BarChart,
                                title = "No performance data",
                                message = "No completed tasks yet."
                            )
                        } else {
                            PerformanceBarChart(stats = uiState.performanceMetrics)
                        }
                    }
                    item {
                        AnalyticsSolidCard {
                            Text("Leaderboard", style = MaterialTheme.typography.titleLarge)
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
                                message = "No active roles yet."
                            )
                        } else {
                            RoleDistributionChart(
                                distribution = uiState.roleDistribution,
                                employeeRoles = uiState.employeeRoleDistribution,
                                staffRoles = uiState.staffRoleDistribution,
                                totalUsers = uiState.totalUsers
                            )
                        }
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
    val labelColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val barColor = MaterialTheme.colorScheme.primary.toArgb()
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.toArgb()
    val labels = stats.map { compactChartLabel(it.employeeName) }
    var selectedLabel by remember { mutableStateOf(stats.first().employeeName.ifBlank { "Employee" }) }
    var selectedRating by remember { mutableStateOf(ratingOf(stats.first())) }
    var chartRef by remember { mutableStateOf<MpBarChart?>(null) }
    AnalyticsSolidCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Performance Metrics", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "$selectedLabel - ${String.format("%.1f", selectedRating)} rating",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(onClick = { chartRef?.moveViewToX((chartRef?.lowestVisibleX ?: 0f) - 1f) }) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous") }
                    IconButton(onClick = { chartRef?.moveViewToX((chartRef?.lowestVisibleX ?: 0f) + 1f) }) { Icon(Icons.Default.ChevronRight, contentDescription = "Next") }
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                AndroidView(
                    factory = { context: android.content.Context ->
                        MpBarChart(context).apply {
                            chartRef = this
                            description.setEnabled(false)
                            setFitBars(true)
                            setDrawGridBackground(false)
                            setDrawBarShadow(false)
                            setPinchZoom(false)
                            setScaleEnabled(false)
                            setDragEnabled(true)
                            setVisibleXRangeMinimum(2f)
                            setVisibleXRangeMaximum(2f)
                            setHighlightPerTapEnabled(true)
                            axisRight.setEnabled(false)
                            legend.setEnabled(false)
                            setExtraOffsets(24f, 10f, 12f, 72f)
                            axisLeft.apply {
                                setAxisMinimum(0f)
                                setAxisMaximum(5.2f)
                                granularity = 1f
                                setTextColor(labelColor)
                                setGridColor(gridLineColor)
                                axisLineColor = gridLineColor
                                textSize = 11f
                            }
                            xAxis.apply {
                                setPosition(XAxis.XAxisPosition.BOTTOM)
                                granularity = 1f
                                setDrawGridLines(false)
                                setTextColor(labelColor)
                                valueFormatter = IndexAxisValueFormatter(labels)
                                textSize = 13f
                                axisLineColor = gridLineColor
                                setLabelRotationAngle(0f)
                                setAvoidFirstLastClipping(true)
                                setAxisMinimum(-0.55f)
                                setAxisMaximum(stats.lastIndex.toFloat() + 0.55f)
                                yOffset = 12f
                            }
                            setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                                override fun onValueSelected(e: com.github.mikephil.charting.data.Entry?, h: Highlight?) {
                                    val index = e?.x?.toInt() ?: return
                                    selectedLabel = stats[index].employeeName.ifBlank { "Employee" }
                                    selectedRating = ratingOf(stats[index])
                                }
                                override fun onNothingSelected() = Unit
                            })
                        }
                    },
                    update = { chart: MpBarChart ->
                        val entries = stats.mapIndexed { index, stat -> BarEntry(index.toFloat(), ratingOf(stat)) }
                        val dataSet = BarDataSet(entries, "Ratings").apply {
                            setColor(barColor)
                            setValueTextColor(labelColor)
                            setValueTextSize(11f)
                        }
                        chart.data = BarData(dataSet).apply { barWidth = 0.24f }
                        chart.xAxis.apply {
                            valueFormatter = IndexAxisValueFormatter(labels)
                            setAxisMinimum(-0.55f)
                            setAxisMaximum(stats.lastIndex.toFloat() + 0.55f)
                        }
                        chart.setVisibleXRangeMinimum(2.15f)
                        chart.setVisibleXRangeMaximum(2.15f)
                        chart.notifyDataSetChanged()
                        chart.post {
                            chart.moveViewToX(-0.55f)
                            chart.invalidate()
                        }
                        chart.invalidate()
                    },
                    modifier = Modifier.fillMaxWidth().height(300.dp).padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun RoleDistributionChart(
    distribution: List<RoleDistribution>,
    employeeRoles: List<RoleDistribution>,
    staffRoles: List<RoleDistribution>,
    totalUsers: Int
) {
    val palette = listOf(
        Color(0xFF0F766E),
        Color(0xFF2563EB),
        Color(0xFFF59E0B),
        Color(0xFFDC2626),
        Color(0xFF7C3AED),
        Color(0xFFEA580C)
    )
    val sliceColors = distribution.mapIndexed { index, item ->
        RoleSlice(
            roleName = item.roleName,
            count = item.count,
            color = palette.getOrElse(index) { palette[index % palette.size] }
        )
    }
    val totalCount = distribution.sumOf { it.count }.coerceAtLeast(1)

    AnalyticsSolidCard(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.30f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                label = "Active users",
                value = totalUsers.toString(),
                icon = Icons.Default.People,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Role groups",
                value = distribution.size.toString(),
                icon = Icons.Default.PieChart,
                modifier = Modifier.weight(1f)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    DonutChart(
                        slices = sliceColors,
                        total = totalCount,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = totalCount.toString(),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Total roles",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Role Breakdown", style = MaterialTheme.typography.titleLarge)
                    sliceColors.forEach { slice ->
                        RoleBreakdownRow(
                            roleName = slice.roleName,
                            count = slice.count,
                            percentage = slice.count.toFloat() / totalCount.toFloat() * 100f,
                            color = slice.color
                        )
                    }
                }
            }
        }
        Text("Active Roles", style = MaterialTheme.typography.titleMedium)
        ActiveRoleSection(
            title = "Employee Roles",
            roles = employeeRoles.mapIndexed { index, item ->
                ActiveRoleItem(
                    roleName = item.roleName,
                    count = item.count,
                    color = palette.getOrElse(index) { palette[index % palette.size] }
                )
            }
        )
        ActiveRoleSection(
            title = "Staff Roles",
            roles = staffRoles.mapIndexed { index, item ->
                ActiveRoleItem(
                    roleName = item.roleName,
                    count = item.count,
                    color = palette.getOrElse(index + 1) { palette[(index + 1) % palette.size] }
                )
            }
        )
    }
}

private data class RoleSlice(
    val roleName: String,
    val count: Int,
    val color: Color
)

@Composable
private fun DonutChart(
    slices: List<RoleSlice>,
    total: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(8.dp)) {
        if (slices.isEmpty()) return@Canvas

        val strokeWidth = size.minDimension * 0.17f
        val diameter = size.minDimension - strokeWidth
        val topLeft = androidx.compose.ui.geometry.Offset(
            (size.width - diameter) / 2f,
            (size.height - diameter) / 2f
        )
        var startAngle = -90f
        slices.forEach { slice ->
            val sweepAngle = 360f * (slice.count.toFloat() / total.toFloat())
            drawArc(
                color = slice.color,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            startAngle += sweepAngle
        }
    }
}

@Composable
private fun RoleBreakdownRow(
    roleName: String,
    count: Int,
    percentage: Float,
    color: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.10f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.24f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = color,
                    modifier = Modifier.size(12.dp)
                ) {}
                Text(
                    text = roleName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium,
                    color = color
                )
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { (percentage / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = color,
                trackColor = color.copy(alpha = 0.14f)
            )
            Text(
                text = "${String.format("%.1f", percentage)}% of active roles",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class ActiveRoleItem(
    val roleName: String,
    val count: Int,
    val color: Color
)

@Composable
private fun ActiveRoleSection(
    title: String,
    roles: List<ActiveRoleItem>
) {
    ListItemCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (roles.isEmpty()) {
                Text(
                    "No active roles found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    roles.forEach { role ->
                        ActiveRoleRow(role = role)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveRoleRow(
    role: ActiveRoleItem
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = role.color.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, role.color.copy(alpha = 0.36f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = role.color,
                modifier = Modifier.width(10.dp).height(10.dp)
            ) {}
            Text(
                role.roleName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${role.count} active",
                style = MaterialTheme.typography.titleSmall,
                color = role.color
            )
        }
    }
}

private fun compactChartLabel(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return "Employee"

    val parts = trimmed.split(Regex("\\s+"))
    return when {
        parts.size == 1 -> shortenChartToken(parts.first(), maxLength = 10)
        else -> {
            val first = shortenChartToken(parts.first(), maxLength = 8)
            val initial = parts[1].firstOrNull()?.uppercaseChar()?.toString().orEmpty()
            "$first $initial".trim()
        }
    }
}

private fun shortenChartToken(value: String, maxLength: Int): String {
    return if (value.length <= maxLength) value else value.take(maxLength - 3) + "..."
}

private fun ratingOf(stat: EmployeeStats): Float = (stat.taskCompletionRate / 100f * 5f).coerceIn(0f, 5f)

@Composable
private fun LeaderboardCard(rank: Int, stat: EmployeeStats) {
    val rating = ratingOf(stat)
    Surface(
        modifier = Modifier.width(240.dp).height(200.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (rank <= 3) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (rank <= 3) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        "#$rank",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Text(String.format("%.1f", rating), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stat.employeeName, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stat.role.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { (stat.taskCompletionRate / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
                Text("${String.format("%.1f", rating)} rating", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AnalyticsSolidCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
fun ReportsScreen(onBack: (() -> Unit)? = null) {
    val viewModel: ReportViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val exportType = uiState.exportFormat
    val context = LocalContext.current

    LaunchedEffect(uiState.generatedFilePath) {
        if (!uiState.generatedFilePath.isNullOrBlank()) {
            android.widget.Toast.makeText(context, "PDF report downloaded", android.widget.Toast.LENGTH_LONG).show()
        }
    }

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
                    title = "Reports",
                    subtitle = "Filtered PDF exports.",
                    eyebrow = "Exports"
                )
                ListItemCard {
                    Text("Export options", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.onExportFormatChange("CSV") },
                            modifier = Modifier.weight(1f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (exportType == "CSV") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                contentColor = if (exportType == "CSV") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null)
                            Text("CSV", modifier = Modifier.padding(start = 8.dp))
                        }
                        Button(
                            onClick = { viewModel.onExportFormatChange("Text") },
                            modifier = Modifier.weight(1f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (exportType == "Text") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                contentColor = if (exportType == "Text") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Default.Summarize, contentDescription = null)
                            Text("Text", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    Text("Selected: $exportType", style = MaterialTheme.typography.bodyMedium)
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
                    Text("Generate ${exportType.lowercase().replaceFirstChar { it.uppercase() }}", modifier = Modifier.padding(start = 8.dp))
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
            Column(
                modifier = Modifier
                    .heightIn(max = 168.dp)
                    .verticalScroll(rememberScrollState())
            ) {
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
}
