package com.novaguard.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novaguard.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Drives the unread badge shown on the bottom navigation bar. */
class ShellViewModel(notificationRepository: NotificationRepository) : ViewModel() {
    val unreadCount: StateFlow<Int> = notificationRepository.notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
