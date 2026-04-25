package com.ept.tracker.data.model

import com.ept.tracker.domain.model.AppNotification
import com.ept.tracker.domain.model.NotificationType
import com.google.firebase.Timestamp

data class NotificationDto(
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = NotificationType.SYSTEM.firestoreValue,
    val taskId: String? = null,
    val createdBy: String = "",
    val createdByName: String = "",
    val isRead: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(documentId: String): AppNotification = AppNotification(
        id = documentId,
        userId = userId,
        title = title,
        message = message,
        type = NotificationType.fromValue(type),
        taskId = taskId,
        createdBy = createdBy,
        createdByName = createdByName,
        isRead = isRead,
        createdAt = createdAt?.toLocalDateTime(),
        updatedAt = updatedAt?.toLocalDateTime()
    )
}

fun AppNotification.toFirestoreMap(): Map<String, Any?> = mapOf(
    "userId" to userId,
    "title" to title,
    "message" to message,
    "type" to type.firestoreValue,
    "taskId" to taskId,
    "createdBy" to createdBy,
    "createdByName" to createdByName,
    "isRead" to isRead,
    "createdAt" to (createdAt?.toTimestamp() ?: Timestamp.now()),
    "updatedAt" to Timestamp.now()
)
