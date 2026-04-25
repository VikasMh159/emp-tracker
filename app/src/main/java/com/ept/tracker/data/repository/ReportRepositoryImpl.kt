package com.ept.tracker.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.ept.tracker.data.datasource.EmployeeDataSource
import com.ept.tracker.data.datasource.FirebaseAuthDataSource
import com.ept.tracker.data.datasource.PerformanceDataSource
import com.ept.tracker.domain.model.PerformanceEvaluation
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
import java.io.FileOutputStream
import java.io.OutputStream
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

                val filtered = allEvals
                    .filter { eval ->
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
                    .sortedWith(
                        compareByDescending<PerformanceEvaluation> {
                            it.evaluatedAt ?: kotlinx.datetime.LocalDateTime.parse("1970-01-01T00:00:00")
                        }.thenBy { it.employeeName.lowercase() }
                    )

                if (filtered.isEmpty()) {
                    return@withContext Resource.Error("No data found for the selected filters")
                }

                val timestamp = Clock.System.now()
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                    .toString()
                    .replace(":", "-")
                    .replace(".", "-")
                val isText = filter.format.equals("TEXT", ignoreCase = true) ||
                    filter.format.equals("Text", ignoreCase = true)
                val variant = if (isText) "text" else "csv"
                val fileName = "performance_${variant}_report_$timestamp.pdf"
                val savedPath = savePdfToDownloads(fileName) { output ->
                    if (isText) {
                        writeDetailedPdf(
                            output = output,
                            title = "Performance TEXT Report",
                            filter = filter,
                            evaluations = filtered
                        )
                    } else {
                        writeTabularPdf(
                            output = output,
                            title = "Performance CSV Report",
                            filter = filter,
                            evaluations = filtered
                        )
                    }
                }

                Resource.Success(savedPath)
            } catch (e: Exception) {
                Resource.Error("Failed to generate report: ${e.message}", e)
            }
        }

    private fun savePdfToDownloads(
        fileName: String,
        writer: (OutputStream) -> Unit
    ): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create download file")
            resolver.openOutputStream(uri)?.use { output ->
                writer(output)
            } ?: error("Unable to open download file")
            uri.toString()
        } else {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            downloads.mkdirs()
            val file = File(downloads, fileName)
            FileOutputStream(file).use { output ->
                writer(output)
            }
            file.absolutePath
        }
    }

    private fun writeTabularPdf(
        output: OutputStream,
        title: String,
        filter: ReportFilter,
        evaluations: List<PerformanceEvaluation>
    ) {
        val document = PdfDocument()
        val titlePaint = Paint().apply {
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val metaPaint = Paint().apply {
            textSize = 9f
            isAntiAlias = true
        }
        val headerTextPaint = Paint().apply {
            textSize = 8.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val cellTextPaint = Paint().apply {
            textSize = 8.5f
            isAntiAlias = true
        }
        val headerFillPaint = Paint().apply {
            style = Paint.Style.FILL
            color = android.graphics.Color.argb(20, 0, 0, 0)
        }
        val borderPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = android.graphics.Color.argb(60, 0, 0, 0)
        }
        val pageWidth = 842
        val pageHeight = 595
        val left = 26f
        val bottom = pageHeight - 26f
        val bodyLineHeight = 10f
        val headerLineHeight = 10f
        val headerLines = buildReportHeaderLines(filter, evaluations.size)
        val columns = listOf(
            "Employee ID",
            "Name",
            "Department",
            "Q",
            "T",
            "A",
            "C",
            "I",
            "Rating",
            "Period",
            "Remarks",
            "Evaluated"
        )
        val columnWidths = listOf(58f, 88f, 72f, 24f, 24f, 24f, 32f, 24f, 42f, 58f, 184f, 82f)
        val wrappedHeaders = columns.mapIndexed { index, label ->
            wrapText(label, headerTextPaint, columnWidths[index] - 8f)
        }
        val headerRowHeight = wrappedHeaders.maxOfOrNull { it.size }?.let { (it * headerLineHeight) + 10f } ?: 24f

        var pageNumber = 1
        var page: PdfDocument.Page? = null
        lateinit var canvas: android.graphics.Canvas
        var y = 0f

        fun drawHeaderBlock() {
            canvas.drawText(title, left, y, titlePaint)
            y += 18f
            headerLines.forEach { line ->
                canvas.drawText(line, left, y, metaPaint)
                y += 12f
            }
            y += 8f
        }

        fun drawTableHeader() {
            var x = left
            wrappedHeaders.forEachIndexed { index, lines ->
                val nextX = x + columnWidths[index]
                canvas.drawRect(x, y, nextX, y + headerRowHeight, headerFillPaint)
                canvas.drawRect(x, y, nextX, y + headerRowHeight, borderPaint)
                var textY = y + 12f
                lines.forEach { line ->
                    canvas.drawText(line, x + 4f, textY, headerTextPaint)
                    textY += headerLineHeight
                }
                x = nextX
            }
            y += headerRowHeight
        }

        fun startPage() {
            page?.let {
                document.finishPage(it)
                pageNumber += 1
            }
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page!!.canvas
            y = 30f
            drawHeaderBlock()
            drawTableHeader()
        }

        startPage()
        evaluations.forEach { eval ->
            val values = listOf(
                eval.employeeId.ifBlank { "-" },
                eval.employeeName.ifBlank { "Unknown Employee" },
                eval.department.displayName,
                eval.qualityOfWork.toString(),
                eval.timeliness.toString(),
                eval.attendance.toString(),
                eval.communication.toString(),
                eval.innovation.toString(),
                String.format("%.2f", eval.overallRating),
                eval.period.ifBlank { "-" },
                eval.remarks.ifBlank { "-" },
                formatDateTime(eval.evaluatedAt)
            )
            val wrappedCells = values.mapIndexed { index, value ->
                wrapText(value, cellTextPaint, columnWidths[index] - 8f)
            }
            val rowLineCount = wrappedCells.maxOfOrNull { it.size } ?: 1
            val rowHeight = (rowLineCount * bodyLineHeight) + 10f

            if (y + rowHeight > bottom) {
                startPage()
            }

            var x = left
            wrappedCells.forEachIndexed { index, lines ->
                val nextX = x + columnWidths[index]
                canvas.drawRect(x, y, nextX, y + rowHeight, borderPaint)
                var textY = y + 12f
                lines.forEach { line ->
                    canvas.drawText(line, x + 4f, textY, cellTextPaint)
                    textY += bodyLineHeight
                }
                x = nextX
            }
            y += rowHeight
        }
        page?.let(document::finishPage)
        document.writeTo(output)
        document.close()
    }

    private fun writeDetailedPdf(
        output: OutputStream,
        title: String,
        filter: ReportFilter,
        evaluations: List<PerformanceEvaluation>
    ) {
        val document = PdfDocument()
        val titlePaint = Paint().apply {
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val metaPaint = Paint().apply {
            textSize = 10f
            isAntiAlias = true
        }
        val sectionTitlePaint = Paint().apply {
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            textSize = 10f
            isAntiAlias = true
        }
        val cardFillPaint = Paint().apply {
            style = Paint.Style.FILL
            color = android.graphics.Color.argb(14, 0, 0, 0)
        }
        val borderPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = android.graphics.Color.argb(50, 0, 0, 0)
        }
        val pageWidth = 595
        val pageHeight = 842
        val left = 34f
        val right = pageWidth - left
        val bottom = pageHeight - 34f
        val lineHeight = 13f
        val cardPadding = 12f
        val contentWidth = right - left - (cardPadding * 2f)
        val headerLines = buildReportHeaderLines(filter, evaluations.size)

        var pageNumber = 1
        var page: PdfDocument.Page? = null
        lateinit var canvas: android.graphics.Canvas
        var y = 0f

        fun startPage() {
            page?.let {
                document.finishPage(it)
                pageNumber += 1
            }
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page!!.canvas
            y = 42f
            canvas.drawText(title, left, y, titlePaint)
            y += 22f
            headerLines.forEach { line ->
                canvas.drawText(line, left, y, metaPaint)
                y += 14f
            }
            y += 10f
        }

        startPage()
        evaluations.forEachIndexed { index, eval ->
            val remarksLines = wrapText("Remarks: ${eval.remarks.ifBlank { "-" }}", bodyPaint, contentWidth)
            val detailLines = listOf(
                "Department: ${eval.department.displayName}",
                "Period: ${eval.period.ifBlank { "-" }}",
                "Overall Rating: ${String.format("%.2f", eval.overallRating)}",
                "Scores: Quality ${eval.qualityOfWork}, Timeliness ${eval.timeliness}, Attendance ${eval.attendance}",
                "Communication ${eval.communication}, Innovation ${eval.innovation}",
                "Evaluated At: ${formatDateTime(eval.evaluatedAt)}"
            ).map { wrapText(it, bodyPaint, contentWidth) }

            val headerBlock = wrapText(
                "${index + 1}. ${eval.employeeName.ifBlank { "Unknown Employee" }} (${eval.employeeId.ifBlank { "-" }})",
                sectionTitlePaint,
                contentWidth
            )
            val blockHeight =
                (headerBlock.size * lineHeight) +
                    (detailLines.sumOf { it.size } * lineHeight) +
                    (remarksLines.size * lineHeight) +
                    34f

            if (y + blockHeight > bottom) {
                startPage()
            }

            canvas.drawRect(left, y, right, y + blockHeight, cardFillPaint)
            canvas.drawRect(left, y, right, y + blockHeight, borderPaint)
            var textY = y + 18f

            headerBlock.forEach { line ->
                canvas.drawText(line, left + cardPadding, textY, sectionTitlePaint)
                textY += lineHeight
            }
            detailLines.forEach { lines ->
                lines.forEach { line ->
                    canvas.drawText(line, left + cardPadding, textY, bodyPaint)
                    textY += lineHeight
                }
            }
            remarksLines.forEach { line ->
                canvas.drawText(line, left + cardPadding, textY, bodyPaint)
                textY += lineHeight
            }
            y += blockHeight + 12f
        }

        page?.let(document::finishPage)
        document.writeTo(output)
        document.close()
    }

    private fun buildReportHeaderLines(
        filter: ReportFilter,
        totalRecords: Int
    ): List<String> {
        val generatedAt = Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .toString()
            .replace("T", " ")

        return listOf(
            "Generated: $generatedAt",
            "Department: ${filter.department?.displayName ?: "All Departments"}",
            "Date Range: ${filter.startDate ?: "Any"} to ${filter.endDate ?: "Any"}",
            "Rating Range: ${filter.minRating?.let { String.format("%.1f", it) } ?: "Any"} to ${filter.maxRating?.let { String.format("%.1f", it) } ?: "Any"}",
            "Total Records: $totalRecords"
        )
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val source = text.replace("\r", "").ifBlank { "-" }
        val lines = mutableListOf<String>()

        source.split('\n').forEach { paragraph ->
            var remaining = paragraph.ifBlank { "-" }
            while (remaining.isNotEmpty()) {
                val measured = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                val proposedEnd = if (measured < remaining.length) {
                    remaining.take(measured).lastIndexOf(' ').takeIf { it > 0 } ?: measured
                } else {
                    measured
                }
                val line = remaining.take(proposedEnd).trim()
                if (line.isNotEmpty()) {
                    lines += line
                }
                remaining = remaining.drop(proposedEnd).trimStart()
            }
        }

        return lines.ifEmpty { listOf("-") }
    }

    private fun formatDateTime(value: kotlinx.datetime.LocalDateTime?): String {
        return value?.toString()?.replace("T", " ") ?: "-"
    }
}
