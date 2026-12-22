package com.novaguard.presentation.interaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.novaguard.domain.model.InteractionAvailability
import com.novaguard.domain.model.InteractionType
import com.novaguard.ui.components.NovaCard
import com.novaguard.ui.components.ScreenHeader
import com.novaguard.ui.components.SectionTitle
import com.novaguard.ui.components.StatusChip
import com.novaguard.ui.theme.NovaColors

@Composable
fun InteractionScreen(viewModel: InteractionViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Device Interaction", subtitle = "Consent-based sessions (future)")
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrinciplesCard()
            viewModel.capabilities.forEach { capability ->
                CapabilityCard(capability)
            }
        }
    }
}

@Composable
private fun PrinciplesCard() {
    NovaCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NovaColors.Cyan)
            Spacer(Modifier.width(8.dp))
            SectionTitle("Built on consent and transparency")
        }
        Spacer(Modifier.height(8.dp))
        PrincipleLine(Icons.Filled.CheckCircle, "Every session needs explicit approval on the child's device.")
        PrincipleLine(Icons.Filled.Visibility, "A visible indicator is shown on the child's device for the whole session.")
        PrincipleLine(Icons.Filled.Stop, "A clear stop control is always available and ends the session immediately.")
        PrincipleLine(Icons.Filled.VerifiedUser, "No hidden or covert camera, microphone or recording access.")
    }
}

@Composable
private fun PrincipleLine(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = NovaColors.Success)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CapabilityCard(capability: InteractionCapability) {
    val (icon, title, description) = when (capability.type) {
        InteractionType.CAMERA_SESSION -> Triple(
            Icons.Filled.CameraAlt, "Camera session request",
            "Ask the child to start a camera session they can see and stop at any time."
        )
        InteractionType.SCREEN_SHARING -> Triple(
            Icons.Filled.ScreenShare, "Screen sharing request",
            "Ask the child to share their screen. A sharing indicator stays visible."
        )
        InteractionType.SCREEN_RECORDING -> Triple(
            Icons.Filled.FiberManualRecord, "Screen recording session",
            "A recording the child has agreed to, with a visible recording indicator."
        )
        InteractionType.VOICE_COMMUNICATION -> Triple(
            Icons.Filled.Mic, "Voice communication",
            "A voice session the child must accept, with a clear mute and stop control."
        )
    }
    val available = capability.availability is InteractionAvailability.Available
    NovaCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = NovaColors.Cyan)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            StatusChip(
                text = if (available) "Available" else "Not available yet",
                color = if (available) NovaColors.Success else NovaColors.TextSecondary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val reason = (capability.availability as? InteractionAvailability.Unavailable)?.reason
        if (reason != null) {
            Spacer(Modifier.height(6.dp))
            Text(reason, style = MaterialTheme.typography.labelMedium, color = NovaColors.Warning)
        }
        Spacer(Modifier.height(10.dp))
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Text("Request session")
        }
    }
}
