package com.ept.tracker.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ept.tracker.domain.repository.Resource
import com.ept.tracker.domain.usecase.GetNotificationsUseCase
import com.ept.tracker.domain.usecase.MarkNotificationAsReadUseCase
import com.ept.tracker.domain.usecase.SyncCurrentUserFcmTokenUseCase
import com.ept.tracker.presentation.state.NotificationUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    getNotificationsUseCase: GetNotificationsUseCase,
    private val markNotificationAsReadUseCase: MarkNotificationAsReadUseCase,
    private val syncCurrentUserFcmTokenUseCase: SyncCurrentUserFcmTokenUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    init {
        getNotificationsUseCase().onEach { resource ->
            _uiState.update { state ->
                when (resource) {
                    is Resource.Loading -> state.copy(isLoading = true, error = null)
                    is Resource.Success -> state.copy(
                        isLoading = false,
                        notifications = resource.data,
                        unreadCount = resource.data.count { !it.isRead },
                        error = null
                    )
                    is Resource.Error -> state.copy(isLoading = false, error = resource.message)
                }
            }
        }.launchIn(viewModelScope)

        viewModelScope.launch {
            syncCurrentUserFcmTokenUseCase()
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            markNotificationAsReadUseCase(notificationId)
        }
    }
}
