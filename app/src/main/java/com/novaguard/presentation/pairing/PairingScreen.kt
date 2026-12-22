package com.novaguard.presentation.pairing

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.FirebaseApp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novaguard.domain.model.PairingFailure
import com.novaguard.domain.model.PairingSession
import com.novaguard.ui.components.GradientButton
import com.novaguard.ui.components.InfoBanner
import com.novaguard.ui.components.NovaCard
import com.novaguard.ui.components.ScreenHeader
import com.novaguard.ui.components.SectionTitle
import com.novaguard.ui.theme.NovaColors
import java.util.Locale

@Composable
fun PairingScreen(viewModel: PairingViewModel, onBack: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val state = ui.state
    val session = state.sessionOrNull()
    val expired = state is PairingState.Failed && state.failure == PairingFailure.EXPIRED
    val context = LocalContext.current
    val backendMissing = remember { FirebaseApp.getApps(context).isEmpty() }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Connect Child", subtitle = "Pair a child device", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (backendMissing) {
                InfoBanner(
                    text = "Server not set up. This build has no google-services.json, so the code " +
                        "below cannot be used by a child device yet. See FIREBASE_SETUP.md.",
                    icon = Icons.Filled.CloudOff,
                    color = NovaColors.Warning
                )
            }

            if (session != null && !expired) {
                QrCard(session = session, remainingSeconds = ui.remainingSeconds)
                CodeCard(code = session.code)
            }

            ProgressCard(state)
            ResultBanner(state)
            InstructionsCard()
            ActionButtons(
                state = state,
                onStart = viewModel::startPairing,
                onNewCode = viewModel::generateNewSession,
                onDone = onBack
            )
        }
    }
}

private fun PairingState.sessionOrNull(): PairingSession? = when (this) {
    is PairingState.SessionReady -> session
    is PairingState.WaitingForChild -> session
    is PairingState.Failed -> session
    else -> null
}

private fun formatCountdown(seconds: Long): String =
    String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)

@Composable
private fun QrCard(session: PairingSession, remainingSeconds: Long) {
    NovaCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = NovaColors.Cyan)
            Spacer(Modifier.width(8.dp))
            SectionTitle("QR code pairing")
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = remember(session.qrPayload) { QrCodeGenerator.generate(session.qrPayload, 600) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Pairing QR code",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("Unable to generate the QR code", color = Color.Black, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Expires in ${formatCountdown(remainingSeconds)}",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CodeCard(code: String) {
    val clipboard = LocalClipboardManager.current
    NovaCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NovaColors.Cyan)
            Spacer(Modifier.width(8.dp))
            SectionTitle("Secure pairing code")
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = code,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            letterSpacing = 4.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { clipboard.setText(AnnotatedString(code)) },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Copy code")
        }
    }
}

private enum class StepStatus { DONE, ACTIVE, FAILED, PENDING }

private val stepLabels = listOf(
    "Pairing code generated",
    "Child device scans the QR code or enters the code",
    "Secure handshake and consent on the child device",
    "Child device connected"
)

private fun stepStatuses(state: PairingState): List<StepStatus> = when (state) {
    PairingState.Idle -> List(4) { StepStatus.PENDING }
    is PairingState.SessionReady ->
        listOf(StepStatus.DONE, StepStatus.PENDING, StepStatus.PENDING, StepStatus.PENDING)
    is PairingState.WaitingForChild ->
        listOf(StepStatus.DONE, StepStatus.ACTIVE, StepStatus.PENDING, StepStatus.PENDING)
    is PairingState.Success -> List(4) { StepStatus.DONE }
    is PairingState.Failed ->
        listOf(StepStatus.DONE, StepStatus.FAILED, StepStatus.PENDING, StepStatus.PENDING)
}

@Composable
private fun ProgressCard(state: PairingState) {
    val statuses = stepStatuses(state)
    NovaCard(modifier = Modifier.fillMaxWidth()) {
        SectionTitle("Connection progress")
        Spacer(Modifier.height(8.dp))
        stepLabels.forEachIndexed { index, label ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (statuses[index]) {
                    StepStatus.DONE -> Icon(
                        Icons.Filled.CheckCircle, contentDescription = "Done",
                        tint = NovaColors.Success, modifier = Modifier.size(22.dp)
                    )
                    StepStatus.ACTIVE -> CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = NovaColors.Cyan
                    )
                    StepStatus.FAILED -> Icon(
                        Icons.Filled.Error, contentDescription = "Failed",
                        tint = NovaColors.Danger, modifier = Modifier.size(22.dp)
                    )
                    StepStatus.PENDING -> Icon(
                        Icons.Filled.RadioButtonUnchecked, contentDescription = "Pending",
                        tint = NovaColors.TextSecondary, modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (statuses[index] == StepStatus.PENDING) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

@Composable
private fun ResultBanner(state: PairingState) {
    when (state) {
        is PairingState.Success -> InfoBanner(
            text = "Connected to ${state.deviceName}.",
            icon = Icons.Filled.CheckCircle,
            color = NovaColors.Success
        )
        is PairingState.Failed -> InfoBanner(
            text = state.message,
            icon = Icons.Filled.Error,
            color = NovaColors.Danger
        )
        else -> Unit
    }
}

@Composable
private fun InstructionsCard() {
    NovaCard(modifier = Modifier.fillMaxWidth()) {
        SectionTitle("How to connect")
        Spacer(Modifier.height(8.dp))
        val steps = listOf(
            "Install the NOVA GUARD Child Application on the child's device (not released yet).",
            "Open it and choose \"Pair with parent\".",
            "Scan the QR code above, or type the secure code.",
            "Read and accept the consent screen on the child's device. Pairing cannot finish without it.",
            "Wait for the progress above to show \"Child device connected\"."
        )
        steps.forEachIndexed { index, text ->
            Row(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    "${index + 1}.",
                    color = NovaColors.Cyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(24.dp)
                )
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ActionButtons(
    state: PairingState,
    onStart: () -> Unit,
    onNewCode: () -> Unit,
    onDone: () -> Unit
) {
    val canStart = state is PairingState.SessionReady ||
        (state is PairingState.Failed && state.failure != PairingFailure.EXPIRED)
    when {
        state is PairingState.Success -> GradientButton(
            text = "DONE", icon = Icons.Filled.CheckCircle, onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
        else -> {
            if (canStart) {
                GradientButton(
                    text = if (state is PairingState.Failed) "TRY AGAIN" else "START PAIRING",
                    icon = Icons.Filled.Link,
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedButton(onClick = onNewCode, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (state is PairingState.WaitingForChild) "Cancel and new code" else "Generate new code")
            }
        }
    }
}
