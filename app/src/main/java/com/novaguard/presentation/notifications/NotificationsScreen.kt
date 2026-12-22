package com.novaguard.presentation.notifications

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novaguard.domain.model.NotificationItem
import com.novaguard.domain.model.NotificationType
import com.novaguard.ui.components.EmptyState
import com.novaguard.ui.components.InfoBanner
import com.novaguard.ui.components.NovaCard
import com.novaguard.ui.components.ScreenHeader
import com.novaguard.ui.theme.NovaColors

@Composable
fun NotificationsScreen(viewModel: NotificationsViewModel) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    val history = notifications
    val unread = history?.count { !it.isRead } ?: 0

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Notifications",
            subtitle = if (unread > 0) "$unread unread" else "Notification history",
            actions = {
                IconButton(onClick = viewModel::markAllRead, enabled = unread > 0) {
                    Icon(Icons.Filled.DoneAll, contentDescription = "Mark all as read")
                }
                IconButton(onClick = { confirmClear = true }, enabled = !history.isNullOrEmpty()) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear history")
                }
            }
        )
        if (error != null) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                InfoBanner(
                    text = error.orEmpty(),
                    icon = Icons.Filled.Warning,
                    color = NovaColors.Danger,
                    onDismiss = viewModel::dismissError
                )
            }
        }
        when {
            history == null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NovaColors.Cyan)
            }
            history.isEmpty() -> EmptyState(
                icon = Icons.Filled.Notifications,
                title = "No notifications yet",
                message = "Connection changes, battery alerts, time limit events and extension " +
                    "requests from the child device will appear here once a child device is connected."
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(history, key = { it.id }) { item ->
                    NotificationRow(item = item, onClick = { viewModel.markRead(item.id) })
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear notification history?") },
            text = { Text("All notifications will be removed from this phone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    confirmClear = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun NotificationRow(item: NotificationItem, onClick: () -> Unit) {
    val (icon, color) = item.type.visuals()
    NovaCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.Bold
                )
                Text(
                    item.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    DateUtils.getRelativeTimeSpanString(
                        item.timestampMillis,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS
                    ).toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!item.isRead) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(NovaColors.Cyan)
                )
            }
        }
    }
}

private fun NotificationType.visuals(): Pair<ImageVector, Color> = when (this) {
    NotificationType.CHILD_CONNECTED -> Icons.Filled.Link to NovaColors.Success
    NotificationType.CHILD_DISCONNECTED -> Icons.Filled.LinkOff to NovaColors.Warning
    NotificationType.BATTERY_ALERT -> Icons.Filled.BatteryAlert to NovaColors.Danger
    NotificationType.SCREEN_TIME_WARNING -> Icons.Filled.Timer to NovaColors.Warning
    NotificationType.TIME_LIMIT_REACHED -> Icons.Filled.TimerOff to NovaColors.Danger
    NotificationType.EXTENSION_REQUEST -> Icons.Filled.MoreTime to NovaColors.Blue
    NotificationType.SYNC_ERROR -> Icons.Filled.SyncProblem to NovaColors.Danger
    NotificationType.PERMISSION_REVOKED -> Icons.Filled.GppBad to NovaColors.Danger
}
