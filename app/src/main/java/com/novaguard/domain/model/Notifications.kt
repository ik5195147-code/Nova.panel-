package com.novaguard.domain.model

enum class NotificationType {
    CHILD_CONNECTED,
    CHILD_DISCONNECTED,
    BATTERY_ALERT,
    SCREEN_TIME_WARNING,
    TIME_LIMIT_REACHED,
    EXTENSION_REQUEST,
    SYNC_ERROR,
    PERMISSION_REVOKED
}

data class NotificationItem(
    val id: String,
    val type: NotificationType,
    val title: String,
    val message: String,
    val timestampMillis: Long,
    val isRead: Boolean
)
