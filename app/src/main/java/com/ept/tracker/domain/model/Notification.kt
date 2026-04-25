package com.ept.tracker.domain.model

import kotlinx.datetime.LocalDateTime

enum class NotificationType(
    val firestoreValue: String,
    val displayName: String
) {
    TASK_ASSIGNED("task_assigned", "Task Assigned"),
    TASK_UPDATED("task_updated", "Task Updated"),
    SYSTEM("system", "System");

    companion object {
        fun fromValue(value: String): NotificationType =
            entries.firstOrNull {
                it.firestoreValue.equals(value, ignoreCase = true) ||
                    it.name.equals(value, ignoreCase = true)
            } ?: SYSTEM
    }
}

data class AppNotification(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: NotificationType = NotificationType.SYSTEM,
    val taskId: String? = null,
    val createdBy: String = "",
    val createdByName: String = "",
    val isRead: Boolean = false,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null
)
