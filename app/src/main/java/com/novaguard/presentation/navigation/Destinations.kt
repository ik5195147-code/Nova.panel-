package com.novaguard.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.graphics.vector.ImageVector

/** Top-level destinations shown in the bottom navigation bar. */
enum class TopLevelDestination(val route: String, val label: String, val icon: ImageVector) {
    DASHBOARD("dashboard", "Dashboard", Icons.Filled.Dashboard),
    APP_LIMITS("app_limits", "Limits", Icons.Filled.Timer),
    NOTIFICATIONS("notifications", "Alerts", Icons.Filled.Notifications),
    INTERACTION("interaction", "Sessions", Icons.Filled.Videocam),
    SETTINGS("settings", "Settings", Icons.Filled.Settings)
}

object Routes {
    const val PAIRING = "pairing"
}
