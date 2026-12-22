package com.novaguard.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novaguard.domain.model.AppLimitSettings
import com.novaguard.domain.repository.AppLimitsRepository
import com.novaguard.domain.repository.NotificationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appLimitsRepository: AppLimitsRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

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
