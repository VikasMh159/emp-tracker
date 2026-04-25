package com.ept.tracker

import android.app.Application
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.HiltAndroidApp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ept.tracker.presentation.navigation.AppNavigation
import com.ept.tracker.presentation.ui.theme.EptTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.ept.tracker.notifications.AppNotificationManager
import com.ept.tracker.notifications.NotificationTokenSyncManager

// Application

@HiltAndroidApp
class EPTApplication : Application() {
    @Inject
    lateinit var notificationTokenSyncManager: NotificationTokenSyncManager

    override fun onCreate() {
        super.onCreate()
        notificationTokenSyncManager.start()
    }
}

// Main Activity

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var pendingNotificationRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install splash screen before setContent
        installSplashScreen()
        super.onCreate(savedInstanceState)
        pendingNotificationRoute = intent.toNotificationRoute()
        requestNotificationPermissionIfNeeded()
        enableEdgeToEdge()
        setContent {
            EptTheme {
                AppNavigation(
                    pendingRoute = pendingNotificationRoute,
                    onPendingRouteConsumed = { pendingNotificationRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNotificationRoute = intent.toNotificationRoute()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                101
            )
        }
    }

    private fun Intent?.toNotificationRoute(): String? =
        this?.getStringExtra(AppNotificationManager.EXTRA_TARGET_ROUTE)?.takeIf { it.isNotBlank() }
}
