package com.ept.tracker.notifications

import com.ept.tracker.domain.usecase.SyncCurrentUserFcmTokenUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import com.ept.tracker.domain.repository.AuthRepository

@Singleton
class NotificationTokenSyncManager @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncCurrentUserFcmTokenUseCase: SyncCurrentUserFcmTokenUseCase,
    private val appNotificationManager: AppNotificationManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    fun start() {
        if (started) return
        started = true
        appNotificationManager.ensureChannels()
        scope.launch {
            authRepository.currentUser.collectLatest { user ->
                if (user != null) {
                    syncCurrentUserFcmTokenUseCase()
                }
            }
        }
    }

    fun syncTokenInBackground() {
        scope.launch {
            syncCurrentUserFcmTokenUseCase()
        }
    }
}
