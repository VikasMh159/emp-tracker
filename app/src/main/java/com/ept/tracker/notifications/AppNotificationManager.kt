package com.ept.tracker.notifications

import android.Manifest
import android.app.PendingIntent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ept.tracker.R
import com.ept.tracker.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

private const val TASK_ALERTS_CHANNEL_ID = "task_alerts"

@Singleton
class AppNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val EXTRA_TARGET_ROUTE = "extra_target_route"
        const val ROUTE_NOTIFICATIONS = "notifications"
        const val ROUTE_TASKS = "tasks"
    }

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            TASK_ALERTS_CHANNEL_ID,
            "Task Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Task assignments and workspace alerts"
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun showTaskAssignedNotification(title: String, message: String) {
        showWorkspaceNotification(
            title = title,
            message = message,
            targetRoute = ROUTE_TASKS
        )
    }

    fun showWorkspaceNotification(
        title: String,
        message: String,
        targetRoute: String = ROUTE_NOTIFICATIONS
    ) {
        ensureChannels()
        if (!canPostNotifications()) return

        val pendingIntent = PendingIntent.getActivity(
            context,
            targetRoute.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_TARGET_ROUTE, targetRoute)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, TASK_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(Random.nextInt(), notification)
        }
    }

    private fun canPostNotifications(): Boolean {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!notificationsEnabled) return false

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
