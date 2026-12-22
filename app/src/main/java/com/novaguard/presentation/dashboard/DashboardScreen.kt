package com.novaguard.presentation.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novaguard.domain.model.ChargingState
import com.novaguard.domain.model.ChildDeviceInfo
import com.novaguard.domain.model.ChildDeviceState
import com.novaguard.ui.components.GradientButton
import com.novaguard.ui.components.InfoBanner
import com.novaguard.ui.components.InfoRow
import com.novaguard.ui.components.NovaCard
import com.novaguard.ui.theme.NovaColors
import com.novaguard.ui.theme.NovaGradients
import java.text.DateFormat
import java.util.Date

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onConnectChild: () -> Unit,
    onOpenAppLimits: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val deviceState by viewModel.deviceState.collectAsStateWithLifecycle()
    val unread by viewModel.unreadCount.collectAsStateWithLifecycle()
    val limitsEnabled by viewModel.appLimitsEnabled.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BrandHeader()
        ChildDeviceCard(state = deviceState, onRetry = viewModel::retry)
        GradientButton(
            text = "CONNECT CHILD",
            icon = Icons.Filled.Link,
            onClick = onConnectChild,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Timer,
                title = "App Limits",
                value = if (limitsEnabled) "Enabled" else "Off",
                caption = "Saved on this phone",
                onClick = onOpenAppLimits
            )
            SummaryTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Notifications,
                title = "Notifications",
                value = if (unread == 0) "All read" else "$unread unread",
                caption = "History",
                onClick = onOpenNotifications
            )
        }
        val current = deviceState
        InfoBanner(
            text = when (current) {
                is ChildDeviceState.NotPaired ->
                    "No child phone is connected. Tap CONNECT CHILD, then scan the QR code in " +
                        "the NOVA GUARD Child app."
                is ChildDeviceState.Connected, is ChildDeviceState.Disconnected ->
                    "Child phone paired. Open Limits and tap Send to child device to apply your " +
                        "limits. Interaction sessions (camera, screen, voice) are not available yet."
                else ->
                    "Remote interaction features (camera, screen, voice) are not available yet."
            },
            icon = Icons.Filled.Info,
            color = NovaColors.Blue
        )
    }
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(NovaGradients.accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Shield, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = "NOVA GUARD",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "CONTROL PANEL",
                style = MaterialTheme.typography.labelMedium,
                color = NovaColors.Cyan,
                letterSpacing = 3.sp
            )
        }
    }
}

@Composable
private fun SummaryTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    caption: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NovaCard(modifier = modifier, onClick = onClick) {
        Icon(icon, contentDescription = null, tint = NovaColors.Cyan)
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(caption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** What the status card shows. Every unavailable field is labelled as such, never invented. */
private data class DeviceDisplay(
    val name: String,
    val subtitle: String,
    val statusText: String,
    val statusColor: Color,
    val pulsing: Boolean,
    val batteryPercent: Int?,
    val batteryText: String,
    val chargingText: String,
    val wifiText: String,
    val lastSyncText: String
)

private const val UNAVAILABLE = "Unavailable"

private fun ChildDeviceInfo.toDisplay(online: Boolean): DeviceDisplay = DeviceDisplay(
    name = deviceName,
    subtitle = if (online) "Paired child device" else "Paired child device · showing last known values",
    statusText = if (online) "Online" else "Offline",
    statusColor = if (online) NovaColors.Success else NovaColors.Warning,
    pulsing = online,
    batteryPercent = batteryPercent,
    batteryText = batteryPercent?.let { "$it%" } ?: UNAVAILABLE,
    chargingText = when (chargingState) {
        ChargingState.CHARGING -> "Charging"
        ChargingState.NOT_CHARGING -> "Not charging"
        ChargingState.UNKNOWN -> UNAVAILABLE
    },
    wifiText = wifiName ?: "Unavailable (not shared or not permitted)",
    lastSyncText = lastSyncEpochMillis?.let { formatDateTime(it) } ?: "Never"
)

private fun formatDateTime(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))

@Composable
private fun ChildDeviceCard(state: ChildDeviceState, onRetry: () -> Unit) {
    NovaCard(modifier = Modifier
        .fillMaxWidth()
        .animateContentSize()) {
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "childDeviceState"
        ) { current ->
            Column {
                when (current) {
                    is ChildDeviceState.Loading -> LoadingContent()
                    is ChildDeviceState.NotPaired -> DeviceContent(
                        DeviceDisplay(
                            name = current.expectedDeviceName,
                            subtitle = "No child device is paired yet",
                            statusText = "Not paired",
                            statusColor = NovaColors.TextSecondary,
                            pulsing = false,
                            batteryPercent = null,
                            batteryText = UNAVAILABLE,
                            chargingText = UNAVAILABLE,
                            wifiText = UNAVAILABLE,
                            lastSyncText = "Never synchronized"
                        )
                    )
                    is ChildDeviceState.Connected -> DeviceContent(current.info.toDisplay(online = true))
                    is ChildDeviceState.Disconnected -> DeviceContent(current.info.toDisplay(online = false))
                    is ChildDeviceState.Error -> ErrorContent(current.message, onRetry)
                }
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Text("Child device", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Text(
        "Checking pairing status…",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(
        modifier = Modifier.fillMaxWidth(),
        color = NovaColors.Cyan,
        trackColor = NovaColors.Outline
    )
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = NovaColors.Danger)
        Spacer(Modifier.width(10.dp))
        Text("Status unavailable", style = MaterialTheme.typography.titleMedium)
    }
    Spacer(Modifier.height(8.dp))
    Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(12.dp))
    OutlinedButton(onClick = onRetry, border = BorderStroke(1.dp, NovaColors.Cyan)) {
        Icon(Icons.Filled.Refresh, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Retry")
    }
}

@Composable
private fun DeviceContent(display: DeviceDisplay) {
    val animatedBattery by animateFloatAsState(
        targetValue = (display.batteryPercent ?: 0) / 100f,
        animationSpec = tween(600),
        label = "batteryProgress"
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(NovaColors.Cyan.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = NovaColors.Cyan)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(display.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                display.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StatusPill(display.statusText, display.statusColor, display.pulsing)
    }
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = NovaColors.Outline)
    InfoRow(Icons.Filled.BatteryFull, "Battery", display.batteryText)
    if (display.batteryPercent != null) {
        LinearProgressIndicator(
            progress = { animatedBattery },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (display.batteryPercent <= 20) NovaColors.Danger else NovaColors.Cyan,
            trackColor = NovaColors.Outline
        )
    }
    InfoRow(Icons.Filled.BatteryChargingFull, "Charging", display.chargingText)
    InfoRow(Icons.Filled.Wifi, "Wi-Fi network", display.wifiText)
    InfoRow(Icons.Filled.Sync, "Last synchronization", display.lastSyncText)
}

@Composable
private fun StatusPill(text: String, color: Color, pulsing: Boolean) {
    val transition = rememberInfiniteTransition(label = "statusPulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "statusPulseAlpha"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = if (pulsing) pulse else 1f))
            )
            Spacer(Modifier.width(6.dp))
            Text(text, color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}
