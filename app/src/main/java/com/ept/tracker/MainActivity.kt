package com.ept.tracker

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.HiltAndroidApp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.presentation.navigation.AppNavigation
import com.ept.tracker.presentation.ui.theme.EptTheme
import dagger.hilt.android.AndroidEntryPoint

// Application

@HiltAndroidApp
class EPTApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Firestore offline cache is configured in FirebaseModule
    }
}

// Main Activity

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Install splash screen before setContent
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EptTheme {
                AppNavigation()
            }
        }
    }
}
