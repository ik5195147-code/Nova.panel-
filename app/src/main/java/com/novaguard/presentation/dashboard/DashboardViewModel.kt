package com.novaguard.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novaguard.domain.model.ChildDeviceState
import com.novaguard.domain.repository.AppLimitsRepository
import com.novaguard.domain.repository.DeviceStatusRepository
import com.novaguard.domain.repository.NotificationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class DashboardViewModel(
    private val deviceStatusRepository: DeviceStatusRepository,
    appLimitsRepository: AppLimitsRepository,
    notificationRepository: NotificationRepository
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val deviceState: StateFlow<ChildDeviceState> = retryTrigger
        .flatMapLatest {
            deviceStatusRepository.observeChildDevice()
                .catch { error ->
                    emit(ChildDeviceState.Error(error.message ?: "Unable to read the child device status."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChildDeviceState.Loading)

    val unreadCount: StateFlow<Int> = notificationRepository.notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val appLimitsEnabled: StateFlow<Boolean> = appLimitsRepository.settings
        .map { it.masterEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun retry() {
        retryTrigger.update { it + 1 }
    }
}
