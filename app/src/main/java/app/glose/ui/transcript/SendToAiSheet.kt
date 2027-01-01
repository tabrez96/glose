package app.glose.ui.transcript

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.glose.data.ai.ProviderConfig
import app.glose.domain.ai.AiProvider
import app.glose.ui.theme.ChipTone
import app.glose.ui.theme.GloseBottomSheet
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.PrimaryButton
import app.glose.ui.theme.SecondaryButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SendToAiSheetContent(
    state: SendToAiState,
    onModeSelected: (Long) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSend: (AiProvider) -> Unit = {},
    onOpenApiKeys: () -> Unit = {},
) {
    val colors = GloseTheme.colors
    val typography = MaterialTheme.typography
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text("Send to AI", style = typography.titleMedium, color = colors.ink)
        Spacer(Modifier.height(4.dp))
        Text(
            if (state.providers.any { it.hasKey }) {
                val names = state.providers.filter { it.hasKey }.joinToString(" or ") { it.provider.displayName }
                "Send it to $names with your own key, or copy or share it into the AI app you already use."
            } else {
                "Glose writes the request. Paste or share it into the AI app you already use."
            },
            style = typography.bodySmall,
            color = colors.muted,
        )
        Spacer(Modifier.height(16.dp))
        Text("Mode", style = typography.labelLarge, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.modes.forEach { mode ->
                val isSelected = mode.id == state.selectedModeId
                GloseChip(
                    mode.name,
                    modifier = Modifier.semantics { selected = isSelected },
                    tone = if (isSelected) ChipTone.Selected else ChipTone.Neutral,
                    onClick = { onModeSelected(mode.id) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Request preview", style = typography.labelLarge, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        // Keyed on the mode so the preview's scroll restarts at the top when the mode changes.
        key(state.selectedModeId) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(GloseShapes.Card)
                    .background(colors.paper)
                    .border(1.dp, colors.line, GloseShapes.Card)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                Text(state.preview, color = colors.ink, fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 20.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(state.length, style = typography.bodySmall, color = colors.muted)
        Spacer(Modifier.height(16.dp))
        val hasPreview = state.preview.isNotEmpty()
        val keyed = state.providers.filter { it.hasKey }
        // Asked once per provider, before the first request leaves the phone.
        var confirming by remember { mutableStateOf<ProviderConfig?>(null) }
        keyed.forEach { config ->
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenApiKeys).padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Send with ${config.provider.displayName} · ${config.model.label}", style = typography.bodySmall, color = colors.muted)
                Text("Change ›", style = typography.bodySmall, color = colors.muted)
            }
            PrimaryButton(
                "✦ Send to ${config.provider.displayName}",
                { if (config.sendConfirmed) onSend(config.provider) else confirming = config },
                Modifier.fillMaxWidth(),
                enabled = hasPreview,
            )
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Copy", { onCopy(state.preview) }, Modifier.weight(1f), enabled = hasPreview)
            if (keyed.isEmpty()) {
                PrimaryButton("Share…", { onShare(state.preview) }, Modifier.weight(1f), enabled = hasPreview)
            } else {
                SecondaryButton("Share…", { onShare(state.preview) }, Modifier.weight(1f), enabled = hasPreview)
            }
        }
        if (keyed.isEmpty()) {
            GloseTextButton("Send directly with your own API key ›", onOpenApiKeys, Modifier.fillMaxWidth())
        }
        confirming?.let { config ->
            val company = config.provider.company
            AlertDialog(
                onDismissRequest = { confirming = null },
                containerColor = colors.surface,
                title = { Text("Send this to $company?") },
                text = {
                    Text(
                        "The request, with the whole transcript and the speakers' names, leaves your phone and goes to $company, " +
                            "using your key.\n\nYour recording stays on this phone. We only ask the first time for each provider.",
                    )
                },
                confirmButton = {
                    TextButton({
                        confirming = null
                        onSend(config.provider)
                    }) { Text("Send") }
                },
                dismissButton = { TextButton({ confirming = null }) { Text("Cancel") } },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendToAiSheet(
    state: SendToAiState,
    onDismiss: () -> Unit,
    onModeSelected: (Long) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSend: (AiProvider) -> Unit = {},
    onOpenApiKeys: () -> Unit = {},
) {
    GloseBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SendToAiSheetContent(state, onModeSelected, onCopy, onShare, onSend, onOpenApiKeys)
    }
}
