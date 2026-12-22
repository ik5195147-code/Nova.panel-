package com.novaguard.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novaguard.domain.model.AppLimitSettings
import com.novaguard.domain.model.ChildDeviceState
import com.novaguard.domain.repository.AppLimitsRepository
import com.novaguard.domain.repository.DeviceStatusRepository
import com.novaguard.domain.repository.NotificationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appLimitsRepository: AppLimitsRepository,
    private val notificationRepository: NotificationRepository,
    deviceStatusRepository: DeviceStatusRepository
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Live child-connection state, the same one the Dashboard shows. */
    val connectionState: StateFlow<ChildDeviceState> = deviceStatusRepository.observeChildDevice()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChildDeviceState.Loading)

    fun dismissMessage() {
        _message.value = null
    }

    fun resetAppLimits() = execute("App limit settings were reset.") {
        appLimitsRepository.update { AppLimitSettings() }
    }

    fun clearNotifications() = execute("Notification history was cleared.") {
        notificationRepository.clear()
    }

    private fun execute(successMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            _message.value = try {
                block()
                successMessage
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Something went wrong: ${e.message ?: "unknown error"}"
            }
        }
    }
}
