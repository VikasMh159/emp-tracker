package com.ept.tracker.data.repository

import android.content.Context
import com.ept.tracker.data.datasource.EmployeeDataSource
import com.ept.tracker.data.datasource.FirebaseAuthDataSource
import com.ept.tracker.data.datasource.PerformanceDataSource
import com.ept.tracker.domain.model.isAdmin
import com.ept.tracker.domain.model.isManagerLike
import com.ept.tracker.domain.model.ReportFilter
import com.ept.tracker.domain.repository.ReportRepository
import com.ept.tracker.domain.repository.Resource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.io.File
import java.io.FileWriter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val performanceDataSource: PerformanceDataSource,
    private val employeeDataSource: EmployeeDataSource,
    private val authDataSource: FirebaseAuthDataSource
) : ReportRepository {

    override suspend fun generateReport(filter: ReportFilter): Resource<String> =
        withContext(Dispatchers.IO) {
            try {
                val viewer = authDataSource.currentUser.value ?: return@withContext Resource.Error("Authentication required")
                if (!viewer.accessRole.canViewReports) return@withContext Resource.Error("Access denied")

                val accessibleEmployeeIds = when {
                    viewer.isAdmin -> employeeDataSource.getAllActiveEmployeesOnce().getOrNull().orEmpty().map { it.id }.toSet()
                    viewer.isManagerLike -> employeeDataSource.getManagedEmployees(viewer.id).getOrNull().orEmpty().map { it.id }.toSet()
                    else -> setOf(viewer.id)
                }

                val evalsResource = performanceDataSource.getAllEvaluations()
                    .filterNot { it is Resource.Loading }
                    .first()
                if (evalsResource is Resource.Error) {
                    return@withContext Resource.Error(evalsResource.message, evalsResource.exception)
                }
                val allEvals = (evalsResource as Resource.Success).data.filter { it.employeeId in accessibleEmployeeIds }

                val filtered = allEvals.filter { eval ->
                    var include = true
                    filter.department?.let { include = include && eval.department == it }
                    filter.startDate?.let { start: kotlinx.datetime.LocalDate ->
                        val evalDate = eval.evaluatedAt?.date
                        include = include && (evalDate != null && evalDate >= start)
                    }
                    filter.endDate?.let { end: kotlinx.datetime.LocalDate ->
                        val evalDate = eval.evaluatedAt?.date
                        include = include && (evalDate != null && evalDate <= end)
                    }
                    filter.minRating?.let { include = include && eval.overallRating >= it }
                    filter.maxRating?.let { include = include && eval.overallRating <= it }
                    include
                }

                if (filtered.isEmpty()) {
                    return@withContext Resource.Error("No data found for the selected filters")
                }

                val reportsDir = File(context.getExternalFilesDir(null), "reports").also { it.mkdirs() }
                val timestamp = Clock.System.now()
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                    .toString()
                    .replace(":", "-")
                    .replace(".", "-")
                val file = File(reportsDir, "performance_report_$timestamp.csv")

                FileWriter(file).use { writer ->
                    writer.appendLine(
                        "Employee ID,Employee Name,Department,Quality of Work,Timeliness," +
                            "Attendance,Communication,Innovation,Overall Rating,Remarks,Period,Evaluated At"
                    )

                    filtered.forEach { eval ->
                        writer.appendLine(
                            listOf(
                                eval.employeeId,
                                eval.employeeName.csvEscape(),
                                eval.department.displayName,
                                eval.qualityOfWork,
                                eval.timeliness,
                                eval.attendance,
                                eval.communication,
                                eval.innovation,
                                String.format("%.2f", eval.overallRating),
                                eval.remarks.csvEscape(),
                                eval.period,
                                eval.evaluatedAt?.toString().orEmpty()
                            ).joinToString(",")
                        )
                    }
                }

                Resource.Success(file.absolutePath)
            } catch (e: Exception) {
                Resource.Error("Failed to generate report: ${e.message}", e)
            }
        }

    private fun String.csvEscape(): String {
        return if (contains(",") || contains("\"") || contains("\n")) {
            "\"${replace("\"", "\"\"")}\""
        } else this
    }
}
