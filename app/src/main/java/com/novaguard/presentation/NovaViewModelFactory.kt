package com.novaguard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.novaguard.AppContainer
import com.novaguard.presentation.applimits.AppLimitsViewModel
import com.novaguard.presentation.dashboard.DashboardViewModel
import com.novaguard.presentation.interaction.InteractionViewModel
import com.novaguard.presentation.navigation.ShellViewModel
import com.novaguard.presentation.notifications.NotificationsViewModel
import com.novaguard.presentation.pairing.PairingViewModel
import com.novaguard.presentation.settings.SettingsViewModel

class NovaViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(
            container.deviceStatusRepository,
            container.appLimitsRepository,
            container.notificationRepository
        ) as T
        modelClass.isAssignableFrom(PairingViewModel::class.java) ->
            PairingViewModel(container.pairingRepository) as T
        modelClass.isAssignableFrom(AppLimitsViewModel::class.java) -> AppLimitsViewModel(
            container.appLimitsRepository,
            container.appLimitsSyncService,
            container.appsCatalogRepository
        ) as T
        modelClass.isAssignableFrom(NotificationsViewModel::class.java) ->
            NotificationsViewModel(container.notificationRepository) as T
        modelClass.isAssignableFrom(InteractionViewModel::class.java) ->
            InteractionViewModel(container.interactionService) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(
            container.appLimitsRepository,
            container.notificationRepository,
            container.deviceStatusRepository
        ) as T
        modelClass.isAssignableFrom(ShellViewModel::class.java) ->
            ShellViewModel(container.notificationRepository) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
