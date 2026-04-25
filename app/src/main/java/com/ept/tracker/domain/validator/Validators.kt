package com.ept.tracker.domain.validator

import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

private val EMAIL_REGEX = Regex(
    pattern = "^[A-Za-z0-9+_.%\\-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
)

private fun isValidEmailAddress(value: String): Boolean = EMAIL_REGEX.matches(value.trim())

// Validation result

sealed class ValidationResult {
    object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()

    val isValid get() = this is Valid
    val errorOrNull get() = (this as? Invalid)?.message
}

// Employee validator

@Singleton
class EmployeeValidator @Inject constructor() {

    fun validateName(name: String): ValidationResult {
        if (name.isBlank()) return ValidationResult.Invalid("Name is required")
        if (name.trim().length < 3) return ValidationResult.Invalid("Name must be at least 3 characters")
        return ValidationResult.Valid
    }

    fun validateEmployeeId(id: String): ValidationResult {
        if (id.isBlank()) return ValidationResult.Invalid("Employee ID is required")
        if (!id.matches(Regex("[A-Za-z0-9_-]+"))) {
            return ValidationResult.Invalid("Employee ID can only contain letters, numbers, hyphens and underscores")
        }
        return ValidationResult.Valid
    }

    fun validateRole(role: String): ValidationResult {
        if (role.isBlank()) return ValidationResult.Invalid("Role is required")
        return ValidationResult.Valid
    }

    fun validateEmail(email: String): ValidationResult {
        if (email.isBlank()) return ValidationResult.Invalid("Email is required")
        if (!isValidEmailAddress(email)) {
            return ValidationResult.Invalid("Please enter a valid email address")
        }
        return ValidationResult.Valid
    }

    fun validateContact(contact: String): ValidationResult {
        if (contact.isBlank()) return ValidationResult.Invalid("Contact is required")
        if (!contact.matches(Regex("\\d{10}"))) {
            return ValidationResult.Invalid("Contact must be a 10-digit number")
        }
        return ValidationResult.Valid
    }

    fun validateJoiningDate(date: LocalDate?): ValidationResult {
        if (date == null) return ValidationResult.Invalid("Joining date is required")
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        if (date > today) return ValidationResult.Invalid("Joining date cannot be in the future")
        return ValidationResult.Valid
    }
}

// Task validator

@Singleton
class TaskValidator @Inject constructor() {

    fun validateTitle(title: String): ValidationResult {
        if (title.isBlank()) return ValidationResult.Invalid("Task title is required")
        if (title.trim().length < 3) return ValidationResult.Invalid("Title must be at least 3 characters")
        return ValidationResult.Valid
    }

    fun validateDescription(desc: String): ValidationResult {
        if (desc.isBlank()) return ValidationResult.Invalid("Description is required")
        if (desc.trim().length < 10) return ValidationResult.Invalid("Description must be at least 10 characters")
        return ValidationResult.Valid
    }

    fun validateDeadline(deadline: LocalDateTime?): ValidationResult {
        if (deadline == null) return ValidationResult.Invalid("Deadline is required")
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        if (deadline <= now) return ValidationResult.Invalid("Deadline must be a future date and time")
        return ValidationResult.Valid
    }

    fun validateAssignee(employeeId: String): ValidationResult {
        if (employeeId.isBlank()) return ValidationResult.Invalid("Please assign a task to an employee")
        return ValidationResult.Valid
    }

    /**
     * Business rule: "Reviewed" status can only be set if current status is "Completed"
     */
    fun validateStatusTransition(current: com.ept.tracker.domain.model.TaskStatus,
                                  next: com.ept.tracker.domain.model.TaskStatus): ValidationResult {
        if (next == com.ept.tracker.domain.model.TaskStatus.REVIEWED &&
            current != com.ept.tracker.domain.model.TaskStatus.COMPLETED) {
            return ValidationResult.Invalid("Task must be Completed before it can be Reviewed")
        }
        return ValidationResult.Valid
    }
}

// Performance validator

@Singleton
class PerformanceValidator @Inject constructor() {

    fun validateScore(score: Int, fieldName: String): ValidationResult {
        if (score < 1 || score > 5) {
            return ValidationResult.Invalid("$fieldName must be between 1 and 5")
        }
        return ValidationResult.Valid
    }

    fun validateRemarks(remarks: String): ValidationResult {
        if (remarks.length > 300) {
            return ValidationResult.Invalid("Remarks cannot exceed 300 characters (${remarks.length}/300)")
        }
        return ValidationResult.Valid
    }

    fun validateAllScores(q: Int, t: Int, a: Int, c: Int, i: Int): ValidationResult {
        listOf(
            validateScore(q, "Quality of Work"),
            validateScore(t, "Timeliness"),
            validateScore(a, "Attendance"),
            validateScore(c, "Communication"),
            validateScore(i, "Innovation")
        ).forEach { result ->
            if (result is ValidationResult.Invalid) return result
        }
        return ValidationResult.Valid
    }
}

// Auth validator

@Singleton
class AuthValidator @Inject constructor() {

    fun validateIdentifier(identifier: String): ValidationResult {
        if (identifier.isBlank()) return ValidationResult.Invalid("Email address is required")
        if (!isValidEmailAddress(identifier)) {
            return ValidationResult.Invalid("Please enter a valid email address")
        }
        return ValidationResult.Valid
    }

    fun validateEmail(email: String): ValidationResult = validateIdentifier(email)

    fun validatePassword(password: String): ValidationResult {
        if (password.isBlank()) return ValidationResult.Invalid("Password is required")
        return ValidationResult.Valid
    }
}
