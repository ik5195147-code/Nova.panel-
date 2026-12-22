package com.novaguard.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novaguard.ui.components.InfoBanner
import com.novaguard.ui.components.InfoRow
import com.novaguard.ui.components.NovaCard
import com.novaguard.ui.components.ScreenHeader
import com.novaguard.ui.components.SectionTitle
import com.novaguard.ui.theme.NovaColors

private enum class ConfirmAction { RESET_LIMITS, CLEAR_NOTIFICATIONS }

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val message by viewModel.message.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<ConfirmAction?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Settings", subtitle = "About and local data")
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (message != null) {
                InfoBanner(
                    text = message.orEmpty(),
                    icon = Icons.Filled.Info,
                    color = NovaColors.Blue,
                    onDismiss = viewModel::dismissMessage
                )
            }

            NovaCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle("About")
                Spacer(Modifier.height(8.dp))
                InfoRow(Icons.Filled.Shield, "Application", "NOVA GUARD Control Panel")
                InfoRow(Icons.Filled.Info, "Version", "1.0 (Parent Application)")
            }

            NovaCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle("Connection")
                Spacer(Modifier.height(8.dp))
                InfoRow(Icons.Filled.CloudOff, "Backend (Firebase)", "Not integrated")
                InfoRow(Icons.Filled.CloudOff, "Child Application", "Not connected")
                Text(
                    "Device status, pairing and remote limits become available after the backend " +
                        "and the Child Application are integrated.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            NovaCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle("Privacy principles")
                Spacer(Modifier.height(8.dp))
                Text(
                    "NOVA GUARD is built for open, consent-based family safety. It does not " +
                        "include hidden monitoring, covert recording or secret camera or " +
                        "microphone access.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            NovaCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle("Local data")
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirm = ConfirmAction.RESET_LIMITS },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Reset app limit settings") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirm = ConfirmAction.CLEAR_NOTIFICATIONS },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Clear notification history") }
            }
        }
    }

    confirm?.let { action ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = {
                Text(
                    if (action == ConfirmAction.RESET_LIMITS) "Reset app limit settings?"
                    else "Clear notification history?"
                )
            },
            text = { Text("This only affects data stored on this phone and cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    if (action == ConfirmAction.RESET_LIMITS) viewModel.resetAppLimits()
                    else viewModel.clearNotifications()
                    confirm = null
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } }
        )
    }
}
