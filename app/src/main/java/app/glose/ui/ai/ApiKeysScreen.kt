package app.glose.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.data.ai.ProviderConfig
import app.glose.domain.ai.AiModel
import app.glose.domain.ai.AiProvider
import app.glose.ui.theme.ChipTone
import app.glose.ui.theme.GloseBottomSheet
import app.glose.ui.theme.GloseCard
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.PrimaryButton
import app.glose.ui.theme.SecondaryButton
import app.glose.ui.theme.Spacing

@Composable
fun ApiKeysRoute(
    viewModel: ApiKeysViewModel,
    onBack: () -> Unit,
) {
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    ApiKeysScreen(providers, onBack, viewModel::onSaveKey, viewModel::onSelectModel, viewModel::onRemove)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeysScreen(
    providers: List<ProviderConfig>,
    onBack: () -> Unit,
    onSaveKey: (AiProvider, String, AiModel) -> Unit,
    onSelectModel: (AiProvider, AiModel) -> Unit,
    onRemove: (AiProvider) -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    // Only the provider's name is saved across rotation; the key being typed never is.
    var adding by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(colors.paper).verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(start = 8.dp, top = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack, Modifier.size(Spacing.TouchTarget)) {
                Text("←", fontSize = 22.sp, color = colors.ink, modifier = Modifier.semantics { contentDescription = "Back" })
            }
            Spacer(Modifier.width(8.dp))
            Text("Your API keys", style = type.titleLarge, color = colors.ink)
        }
        Column(Modifier.padding(horizontal = Spacing.Screen)) {
            Text(
                "Optional. With your own key, Glose can send a request straight to Claude or OpenAI and keep the answer " +
                    "with the recording. You pay the provider for what you use.",
                style = type.bodyMedium,
                color = colors.muted,
            )
            Text(
                "PROVIDERS",
                Modifier.padding(top = 20.dp, bottom = 8.dp),
                style = type.labelMedium,
                color = colors.muted,
            )
            providers.forEach { config ->
                ProviderCard(
                    config,
                    onAdd = { adding = config.provider.name },
                    onRemove = { removing = config.provider.name },
                    onSelectModel = { onSelectModel(config.provider, it) },
                )
                Spacer(Modifier.height(12.dp))
            }
            Text(
                "Keys are encrypted on this phone and never shared. Glose only goes online when you tap Send.",
                Modifier.padding(top = 4.dp, bottom = 24.dp),
                style = type.bodySmall,
                color = colors.muted,
            )
        }
    }
    providers.firstOrNull { it.provider.name == adding }?.let { config ->
        AddKeySheet(config, onDismiss = { adding = null }) { key, model ->
            onSaveKey(config.provider, key, model)
            adding = null
        }
    }
    providers.firstOrNull { it.provider.name == removing }?.let { config ->
        AlertDialog(
            onDismissRequest = { removing = null },
            containerColor = colors.surface,
            title = { Text("Remove your ${config.provider.displayName} key?") },
            text = {
                Text("It's deleted from this phone. Answers you already have stay with their recordings. You can add a key again any time.")
            },
            confirmButton = {
                TextButton({
                    onRemove(config.provider)
                    removing = null
                }) { Text("Remove", color = colors.danger) }
            },
            dismissButton = { TextButton({ removing = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderCard(
    config: ProviderConfig,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onSelectModel: (AiModel) -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    val name = if (config.provider == AiProvider.CLAUDE) "Claude (Anthropic)" else "OpenAI"
    GloseCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = type.bodyLarge, color = colors.ink)
                Text(
                    config.maskedKey ?: "No key yet",
                    style = type.bodySmall,
                    color = colors.muted,
                    fontFamily = if (config.hasKey) FontFamily.Monospace else null,
                )
            }
            if (config.hasKey) GloseChip("Saved", tone = ChipTone.Success)
        }
        if (config.hasKey) {
            Text("Model", Modifier.padding(top = 14.dp, bottom = 8.dp), style = type.labelLarge, color = colors.ink)
            ModelChips(config.provider, config.model, onSelectModel)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Replace key", onAdd, Modifier.weight(1f))
                GloseTextButton("Remove", onRemove)
            }
        } else {
            SecondaryButton("Add key", onAdd, Modifier.fillMaxWidth().padding(top = 12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelChips(
    provider: AiProvider,
    selected: AiModel,
    onSelect: (AiModel) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        provider.models.forEach { model ->
            val isSelected = model == selected
            GloseChip(
                model.label,
                modifier = Modifier.semantics { this.selected = isSelected },
                tone = if (isSelected) ChipTone.Selected else ChipTone.Neutral,
                onClick = { onSelect(model) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddKeySheet(
    config: ProviderConfig,
    onDismiss: () -> Unit,
    onSave: (String, AiModel) -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    val provider = config.provider
    var key by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(false) }
    var model by remember { mutableStateOf(config.model) }
    val account = if (provider == AiProvider.CLAUDE) "Anthropic" else "OpenAI"
    GloseBottomSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                if (config.hasKey) "Replace your ${provider.displayName} key" else "Add your ${provider.displayName} key",
                style = type.titleMedium,
                color = colors.ink,
            )
            Text("Create a key in your $account account, then paste it here.", style = type.bodySmall, color = colors.muted)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                key,
                { key = it },
                Modifier.fillMaxWidth(),
                label = { Text("API key") },
                singleLine = true,
                shape = GloseShapes.Card,
                visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                trailingIcon = { TextButton({ shown = !shown }) { Text(if (shown) "Hide" else "Show") } },
            )
            if (provider.models.size > 1) {
                Text("Model", Modifier.padding(top = 12.dp, bottom = 8.dp), style = type.labelLarge, color = colors.ink)
                ModelChips(provider, model) { model = it }
            }
            Text(
                "Glose doesn't check the key now. It's used the first time you send, and you'll see a clear message if it doesn't work.",
                Modifier.padding(top = 12.dp),
                style = type.bodySmall,
                color = colors.muted,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GloseTextButton("Cancel", onDismiss)
                PrimaryButton("Save key", { onSave(key, model) }, enabled = key.isNotBlank())
            }
        }
    }
}
