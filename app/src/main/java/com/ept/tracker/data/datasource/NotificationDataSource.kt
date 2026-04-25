package com.ept.tracker.data.datasource

import com.ept.tracker.data.model.NotificationDto
import com.ept.tracker.data.model.toFirestoreMap
import com.ept.tracker.domain.model.AppNotification
import com.ept.tracker.domain.model.NotificationType
import com.ept.tracker.domain.repository.Resource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private fun DocumentSnapshot.toNotificationOrNull(): AppNotification? =
    runCatching { toObject(NotificationDto::class.java)?.toDomain(id) }.getOrNull()

@Singleton
class NotificationDataSource @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val messaging: FirebaseMessaging
) {
    private val notificationsCollection get() = db.collection(FirestoreCollections.NOTIFICATIONS)
    private val usersCollection get() = db.collection(FirestoreCollections.USERS)

    fun getNotifications(): Flow<Resource<List<AppNotification>>> = callbackFlow {
        trySend(Resource.Loading)
        var listener: ListenerRegistration? = null
        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            listener?.remove()
            val currentUserId = firebaseAuth.currentUser?.uid
            if (currentUserId.isNullOrBlank()) {
                trySend(Resource.Success(emptyList()))
                return@AuthStateListener
            }

            listener = notificationsCollection
                .whereEqualTo("userId", currentUserId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(Resource.Error("Failed to load notifications: ${error.message}", error))
                        return@addSnapshotListener
                    }

                    val notifications = snapshot?.documents
                        ?.mapNotNull(DocumentSnapshot::toNotificationOrNull)
                        .orEmpty()
                    trySend(Resource.Success(notifications))
                }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            listener?.remove()
            auth.removeAuthStateListener(authListener)
        }
    }

    suspend fun addNotification(notification: AppNotification): Resource<String> = try {
        val docRef = notificationsCollection.add(notification.toFirestoreMap()).await()
        db.waitForPendingWrites().await()
        Resource.Success(docRef.id)
    } catch (e: Exception) {
        Resource.Error("Failed to create notification: ${e.message}", e)
    }

    suspend fun markAsRead(notificationId: String): Resource<Unit> = try {
        notificationsCollection.document(notificationId)
            .update(
                mapOf(
                    "isRead" to true,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            )
            .await()
        db.waitForPendingWrites().await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error("Failed to update notification: ${e.message}", e)
    }

    suspend fun syncCurrentUserFcmToken(): Resource<Unit> {
        val currentUserId = auth.currentUser?.uid ?: return Resource.Error("Authentication required")

        return try {
            val token = messaging.token.await().orEmpty()
            if (token.isBlank()) return Resource.Error("FCM token unavailable")

            usersCollection.document(currentUserId)
                .update(
                    mapOf(
                        "fcmTokens" to FieldValue.arrayUnion(token),
                        "updatedAt" to com.google.firebase.Timestamp.now()
                    )
                )
                .await()
            db.waitForPendingWrites().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Failed to sync notification token: ${e.message}", e)
        }
    }

    suspend fun createTaskAssignmentNotification(
        assigneeId: String,
        assignedBy: String,
        assignedByName: String,
        taskId: String,
        taskTitle: String
    ): Resource<String> {
        val notification = AppNotification(
            userId = assigneeId,
            title = "New task assigned",
            message = "$assignedByName assigned \"$taskTitle\" to you.",
            type = NotificationType.TASK_ASSIGNED,
            taskId = taskId,
            createdBy = assignedBy,
            createdByName = assignedByName
        )
        return addNotification(notification)
    }
}
