package com.ept.tracker.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

data class AttendanceRecord(
    val id: String = "",
    val employeeId: String = "",
    val employeeCode: String = "",
    val employeeName: String = "",
    val department: Department? = null,
    val roleName: String = "",
    val date: LocalDate = LocalDate.fromEpochDays(0),
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val checkIn: String = "",
    val checkOut: String = "",
    val halfDay: Boolean = false,
    val markedBy: String = "",
    val updatedAt: LocalDateTime? = null
)

data class AttendanceSheetEntry(
    val employeeId: String = "",
    val employeeCode: String = "",
    val employeeName: String = "",
    val departmentName: String = "",
    val roleName: String = "",
    val date: LocalDate = LocalDate.fromEpochDays(0),
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val checkIn: String = "",
    val checkOut: String = "",
    val halfDay: Boolean = false
)

val AttendanceRecord.displayRoleName: String
    get() = roleName.ifBlank { "Employee" }
