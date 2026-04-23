package com.ept.tracker

import com.ept.tracker.domain.model.TaskStatus
import com.ept.tracker.domain.validator.*
import kotlinx.datetime.*
import org.junit.Test
import org.junit.Assert.*

// ─── Auth Validator Tests ─────────────────────────────────────────────────────

class AuthValidatorTest {
    private val validator = AuthValidator()

    @Test fun `valid email passes`() {
        assertTrue(validator.validateEmail("admin@company.com").isValid)
    }

    @Test fun `blank email fails`() {
        assertFalse(validator.validateEmail("").isValid)
    }

    @Test fun `invalid email format fails`() {
        assertFalse(validator.validateEmail("notanemail").isValid)
    }

    @Test fun `valid password passes`() {
        assertTrue(validator.validatePassword("SecurePass1").isValid)
    }

    @Test fun `short password fails`() {
        assertFalse(validator.validatePassword("Short1").isValid)
    }

    @Test fun `no uppercase password fails`() {
        assertFalse(validator.validatePassword("lowercase1").isValid)
    }

    @Test fun `no digit password fails`() {
        assertFalse(validator.validatePassword("NoDigitsHere").isValid)
    }
}

// ─── Employee Validator Tests ─────────────────────────────────────────────────

class EmployeeValidatorTest {
    private val validator = EmployeeValidator()

    @Test fun `name with 3+ chars passes`() {
        assertTrue(validator.validateName("Alice").isValid)
    }

    @Test fun `short name fails`() {
        assertFalse(validator.validateName("Al").isValid)
    }

    @Test fun `blank name fails`() {
        assertFalse(validator.validateName("  ").isValid)
    }

    @Test fun `valid 10-digit contact passes`() {
        assertTrue(validator.validateContact("9876543210").isValid)
    }

    @Test fun `9-digit contact fails`() {
        assertFalse(validator.validateContact("987654321").isValid)
    }

    @Test fun `non-digit contact fails`() {
        assertFalse(validator.validateContact("9876ABC210").isValid)
    }

    @Test fun `past joining date passes`() {
        val pastDate = LocalDate(2020, 1, 1)
        assertTrue(validator.validateJoiningDate(pastDate).isValid)
    }

    @Test fun `future joining date fails`() {
        val futureDate = LocalDate(2099, 12, 31)
        assertFalse(validator.validateJoiningDate(futureDate).isValid)
    }

    @Test fun `null joining date fails`() {
        assertFalse(validator.validateJoiningDate(null).isValid)
    }
}

// ─── Task Validator Tests ─────────────────────────────────────────────────────

class TaskValidatorTest {
    private val validator = TaskValidator()

    @Test fun `description with 10+ chars passes`() {
        assertTrue(validator.validateDescription("This is a valid task description").isValid)
    }

    @Test fun `description with 9 chars fails`() {
        assertFalse(validator.validateDescription("Too short").isValid)
    }

    @Test fun `reviewed after completed is valid`() {
        assertTrue(
            validator.validateStatusTransition(TaskStatus.COMPLETED, TaskStatus.REVIEWED).isValid
        )
    }

    @Test fun `reviewed from pending is invalid`() {
        assertFalse(
            validator.validateStatusTransition(TaskStatus.PENDING, TaskStatus.REVIEWED).isValid
        )
    }

    @Test fun `reviewed from in-progress is invalid`() {
        assertFalse(
            validator.validateStatusTransition(TaskStatus.IN_PROGRESS, TaskStatus.REVIEWED).isValid
        )
    }

    @Test fun `transition to completed from in-progress is valid`() {
        assertTrue(
            validator.validateStatusTransition(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED).isValid
        )
    }
}

// ─── Performance Validator Tests ──────────────────────────────────────────────

class PerformanceValidatorTest {
    private val validator = PerformanceValidator()

    @Test fun `score of 1 passes`() = assertTrue(validator.validateScore(1, "Quality").isValid)
    @Test fun `score of 5 passes`() = assertTrue(validator.validateScore(5, "Quality").isValid)
    @Test fun `score of 0 fails`() = assertFalse(validator.validateScore(0, "Quality").isValid)
    @Test fun `score of 6 fails`() = assertFalse(validator.validateScore(6, "Quality").isValid)

    @Test fun `remarks under 300 chars passes`() {
        assertTrue(validator.validateRemarks("A".repeat(300)).isValid)
    }

    @Test fun `remarks over 300 chars fails`() {
        assertFalse(validator.validateRemarks("A".repeat(301)).isValid)
    }

    @Test fun `all valid scores passes`() {
        assertTrue(validator.validateAllScores(5, 4, 3, 5, 4).isValid)
    }

    @Test fun `one invalid score fails all`() {
        assertFalse(validator.validateAllScores(5, 0, 3, 5, 4).isValid)
    }
}
