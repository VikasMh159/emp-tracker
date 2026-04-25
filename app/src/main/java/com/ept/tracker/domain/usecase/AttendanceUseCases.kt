package com.ept.tracker.domain.usecase

import com.ept.tracker.domain.model.AttendanceSheetEntry
import com.ept.tracker.domain.model.AttendanceStatus
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.repository.AttendanceRepository
import kotlinx.datetime.LocalDate
import javax.inject.Inject

class GetAttendanceRecordsUseCase @Inject constructor(
    private val attendanceRepository: AttendanceRepository
) {
    operator fun invoke() = attendanceRepository.getAttendanceRecords()
}

class MarkAttendanceUseCase @Inject constructor(
    private val attendanceRepository: AttendanceRepository
) {
    suspend operator fun invoke(employee: Employee, status: AttendanceStatus) =
        attendanceRepository.markAttendance(employee, status)
}

class GenerateAttendancePdfUseCase @Inject constructor(
    private val attendanceRepository: AttendanceRepository
) {
    suspend operator fun invoke(
        date: LocalDate,
        entries: List<AttendanceSheetEntry>,
        statusFilter: AttendanceStatus? = null
    ) = attendanceRepository.generateAttendancePdf(date, entries, statusFilter)
}
