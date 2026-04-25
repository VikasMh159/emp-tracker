package com.ept.tracker.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AppFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var appNotificationManager: AppNotificationManager

    @Inject
    lateinit var notificationTokenSyncManager: NotificationTokenSyncManager

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        notificationTokenSyncManager.syncTokenInBackground()
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "New notification"
        val message = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: "You have a new workspace update."
        val targetRoute = remoteMessage.data["targetRoute"]
            ?: when (remoteMessage.data["type"]?.lowercase()) {
                "task_assigned", "task_updated" -> AppNotificationManager.ROUTE_TASKS
                else -> AppNotificationManager.ROUTE_NOTIFICATIONS
            }
        appNotificationManager.showWorkspaceNotification(
            title = title,
            message = message,
            targetRoute = targetRoute
        )
    }
}
