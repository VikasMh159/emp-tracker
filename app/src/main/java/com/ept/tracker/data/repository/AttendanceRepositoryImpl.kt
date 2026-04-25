package com.ept.tracker.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.ept.tracker.data.datasource.AttendanceDataSource
import com.ept.tracker.domain.model.AttendanceRecord
import com.ept.tracker.domain.model.AttendanceSheetEntry
import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.repository.AttendanceRepository
import com.ept.tracker.domain.repository.Resource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AttendanceRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataSource: AttendanceDataSource
) : AttendanceRepository {

    override fun getAttendanceRecords() = dataSource.getAttendanceRecords()

    override suspend fun markAttendance(employee: Employee, status: AttendanceStatus): Resource<Unit> =
        dataSource.markAttendance(employee, status)

    override suspend fun generateAttendancePdf(
        date: LocalDate,
        entries: List<AttendanceSheetEntry>,
        statusFilter: AttendanceStatus?
    ): Resource<String> =
        withContext(Dispatchers.IO) {
            try {
                if (entries.isEmpty()) {
                    return@withContext Resource.Error("No attendance rows found for $date")
                }

                val suffix = statusFilter?.firestoreValue
                    ?.replace(" ", "_")
                    ?.lowercase()
                    ?.let { "_$it" }
                    .orEmpty()
                val fileName = "attendance_sheet_${date}${suffix}.pdf"
                val savedPath = savePdfToDownloads(fileName) { output ->
                    writeAttendancePdf(output, date, entries, statusFilter)
                }
                Resource.Success(savedPath)
            } catch (e: Exception) {
                Resource.Error("Failed to export attendance PDF: ${e.message}", e)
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
            resolver.openOutputStream(uri)?.use(writer) ?: error("Unable to open download file")
            uri.toString()
        } else {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            downloads.mkdirs()
            val file = File(downloads, fileName)
            FileOutputStream(file).use(writer)
            file.absolutePath
        }
    }

    private fun writeAttendancePdf(
        output: OutputStream,
        date: LocalDate,
        entries: List<AttendanceSheetEntry>,
        statusFilter: AttendanceStatus?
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
        val headerPaint = Paint().apply {
            textSize = 8.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val cellPaint = Paint().apply {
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
        val left = 24f
        val bottom = pageHeight - 24f
        val lineHeight = 10f
        val headerLineHeight = 10f
        val columns = listOf("Code", "Name", "Department", "Role", "Status", "Check In", "Check Out", "Half Day")
        val columnWidths = listOf(60f, 110f, 82f, 138f, 58f, 58f, 58f, 58f)
        val generatedAt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).toString().replace("T", " ")
        val headerLines = listOf(
            "Sheet Date: $date",
            "Status Filter: ${statusFilter?.displayName ?: "All"}",
            "Generated: $generatedAt",
            "Total Records: ${entries.size}"
        )
        val wrappedHeaders = columns.mapIndexed { index, label ->
            wrapText(label, headerPaint, columnWidths[index] - 8f)
        }
        val headerRowHeight = wrappedHeaders.maxOfOrNull { it.size }?.let { (it * headerLineHeight) + 10f } ?: 24f

        var pageNumber = 1
        var page: PdfDocument.Page? = null
        lateinit var canvas: android.graphics.Canvas
        var y = 0f

        fun drawHeader() {
            canvas.drawText("Attendance Sheet", left, y, titlePaint)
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
                    canvas.drawText(line, x + 4f, textY, headerPaint)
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
            drawHeader()
            drawTableHeader()
        }

        startPage()
        entries.forEach { record ->
            val values = listOf(
                record.employeeCode.ifBlank { "-" },
                record.employeeName.ifBlank { "-" },
                record.departmentName.ifBlank { "-" },
                record.roleName.ifBlank { "-" },
                record.status.displayName,
                record.checkIn.ifBlank { "-" },
                record.checkOut.ifBlank { "-" },
                if (record.halfDay) "Yes" else "No"
            )
            val wrappedCells = values.mapIndexed { index, value ->
                wrapText(value, cellPaint, columnWidths[index] - 8f)
            }
            val rowLineCount = wrappedCells.maxOfOrNull { it.size } ?: 1
            val rowHeight = (rowLineCount * lineHeight) + 10f

            if (y + rowHeight > bottom) {
                startPage()
            }

            var x = left
            wrappedCells.forEachIndexed { index, lines ->
                val nextX = x + columnWidths[index]
                canvas.drawRect(x, y, nextX, y + rowHeight, borderPaint)
                var textY = y + 12f
                lines.forEach { line ->
                    canvas.drawText(line, x + 4f, textY, cellPaint)
                    textY += lineHeight
                }
                x = nextX
            }
            y += rowHeight
        }

        page?.let(document::finishPage)
        document.writeTo(output)
        document.close()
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
}
