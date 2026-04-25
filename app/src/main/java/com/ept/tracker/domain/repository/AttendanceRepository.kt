package com.ept.tracker.domain.repository

import com.ept.tracker.domain.model.AttendanceRecord
import com.ept.tracker.domain.model.AttendanceSheetEntry
import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Employee
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface AttendanceRepository {
    fun getAttendanceRecords(): Flow<Resource<List<AttendanceRecord>>>
    suspend fun markAttendance(employee: Employee, status: AttendanceStatus): Resource<Unit>
    suspend fun generateAttendancePdf(
        date: LocalDate,
        entries: List<AttendanceSheetEntry>,
        statusFilter: AttendanceStatus? = null
    ): Resource<String>
}
