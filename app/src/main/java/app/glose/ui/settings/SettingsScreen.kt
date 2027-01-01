package app.glose.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import app.glose.domain.settings.modeSubtitle
import app.glose.domain.settings.speechModelRow
import app.glose.domain.settings.vocabularySubtitle
import app.glose.ui.model.ModelPicker
import app.glose.ui.theme.GloseBottomSheet
import app.glose.ui.theme.GloseProgressBar
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseSwitch
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.PrimaryButton
import app.glose.ui.theme.Spacing

enum class SettingsSheet { MODEL, WORDS, ONE_TAP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onOpenMode: (Long) -> Unit,
    onNewMode: () -> Unit,
    onOpenPeople: () -> Unit,
    onOpenApiKeys: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<SettingsSheet?>(null) }
    SettingsScreen(
        state = state,
        onOpenMode = onOpenMode,
        onNewMode = onNewMode,
        onOpenModel = { sheet = SettingsSheet.MODEL },
        onOpenWords = { sheet = SettingsSheet.WORDS },
        onConsentReminderChange = viewModel::onConsentReminderChange,
        onOpenOneTap = { sheet = SettingsSheet.ONE_TAP },
        onOpenPeople = onOpenPeople,
        onOpenApiKeys = onOpenApiKeys,
    )
    sheet?.let { open ->
        GloseBottomSheet(onDismissRequest = { sheet = null }) {
            when (open) {
                SettingsSheet.MODEL -> {
                    SpeechModelSheet(
                        state,
                        viewModel::onSelectModel,
                        viewModel::onRetryModel,
                        viewModel::onDeleteModel,
                        viewModel::onDownloadModel,
                    )
                }

                SettingsSheet.WORDS -> {
                    VocabularySheet(state.globalVocabulary, state.loaded) {
                        viewModel.onSaveVocabulary(it)
                        sheet = null
                    }
                }

                SettingsSheet.ONE_TAP -> {
                    OneTapSheet()
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenMode: (Long) -> Unit,
    onNewMode: () -> Unit,
    onOpenModel: () -> Unit,
    onOpenWords: () -> Unit,
    onConsentReminderChange: (Boolean) -> Unit,
    onOpenOneTap: () -> Unit,
    onOpenPeople: () -> Unit,
    onOpenApiKeys: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    Column(
        modifier
            .fillMaxSize()
            .background(colors.paper)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.Screen),
    ) {
        Text("Settings", Modifier.padding(top = 16.dp, bottom = 8.dp), style = type.titleLarge, color = colors.ink)
        SectionLabel("Modes")
        state.modes.forEach { mode ->
            SettingsRow(
                title = mode.name,
                subtitle = modeSubtitle(mode.builtIn),
                onClick = { onOpenMode(mode.id) },
                trailing = {
                    if (mode.isDefault) {
                        Text("Default", Modifier.padding(end = 6.dp), style = type.bodySmall, color = colors.muted)
                    }
                    Chevron()
                },
            )
        }
        Text(
            "+ New mode",
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onNewMode)
                .padding(vertical = 14.dp),
            style = type.titleSmall,
            color = colors.ink,
        )
        SectionLabel("Transcription")
        val model = speechModelRow(state.speechModel, state.speechModelStatus, state.pendingModel, state.pendingStatus)
        SettingsRow(
            title = "Speech model",
            subtitle = model.subtitle,
            onClick = onOpenModel,
            below = { model.fraction?.let { GloseProgressBar(it, Modifier.padding(top = 6.dp)) } },
        )
        SettingsRow(
            title = "Words to listen for",
            subtitle = vocabularySubtitle(state.globalVocabulary),
            onClick = onOpenWords,
            subtitleSingleLine = true,
        )
        SectionLabel("Recording")
        SettingsRow(
            title = "Consent reminder",
            subtitle = "Ask before each recording",
            onClick = null,
            modifier =
                Modifier.toggleable(
                    state.consentReminder,
                    role = Role.Switch,
                    onValueChange = onConsentReminderChange,
                ),
            trailing = { GloseSwitch(state.consentReminder, null) },
        )
        SettingsRow(
            title = "One-tap recording",
            subtitle = "Add the Quick Settings tile or home screen widget",
            onClick = onOpenOneTap,
        )
        SectionLabel("Privacy")
        SettingsRow(
            title = "People and voices",
            subtitle = "Names and voices Glose recognises",
            onClick = onOpenPeople,
        )
        Text(
            "Audio, transcripts and voices stay on this phone unless you send a request with your own key. The only download is the speech model.",
            Modifier.padding(top = 8.dp),
            style = type.bodySmall,
            color = colors.muted,
        )
        SectionLabel("AI answers")
        SettingsRow(
            title = "Your API keys",
            subtitle = state.aiKeysSummary,
            onClick = onOpenApiKeys,
        )
        Text(
            "Optional. Send requests straight to Claude or OpenAI with your own key.",
            Modifier.padding(top = 8.dp, bottom = 24.dp),
            style = type.bodySmall,
            color = colors.muted,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        Modifier.padding(top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = GloseTheme.colors.muted,
    )
}

@Composable
private fun Chevron() {
    Text("›", color = GloseTheme.colors.muted, fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {})
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitleSingleLine: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = { Chevron() },
    below: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = GloseTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = if (subtitleSingleLine) 1 else Int.MAX_VALUE,
                    overflow = if (subtitleSingleLine) TextOverflow.Ellipsis else TextOverflow.Clip,
                )
            }
            below()
        }
        trailing()
    }
    HorizontalDivider(color = colors.line)
}

@Composable
internal fun SpeechModelSheet(
    state: SettingsUiState,
    onSelectModel: (SpeechModel) -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onDownload: () -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    val pending = state.pendingModel
    Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.Screen)) {
        Text("Speech model", style = type.titleMedium, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "Glose turns speech into text on your phone. Downloads use Wi-Fi only.",
            style = type.bodyMedium,
            color = colors.muted,
        )
        Spacer(Modifier.height(16.dp))
        ModelPicker(
            selected = pending ?: state.speechModel,
            status = if (pending != null) state.pendingStatus ?: ModelStatus.Waiting else state.speechModelStatus,
            onSelectModel = onSelectModel,
            onRetry = onRetry,
            showProgress = !(pending == null && state.speechModelStatus == ModelStatus.NotDownloaded),
        )
        Spacer(Modifier.height(12.dp))
        val label = state.speechModel.label
        when {
            pending != null -> {
                Text("$label stays in use until ${pending.label} has downloaded.", style = type.bodySmall, color = colors.muted)
            }

            state.speechModelStatus == ModelStatus.Ready -> {
                GloseTextButton("Delete $label from this phone", onDelete)
            }

            state.speechModelStatus == ModelStatus.NotDownloaded -> {
                PrimaryButton("Download $label", onDownload, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
internal fun VocabularySheet(
    initial: String,
    loaded: Boolean,
    onSave: (String) -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    val text = draft ?: initial
    Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.Screen)) {
        Text("Words to listen for", style = type.titleMedium, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "Names and terms Glose should expect in every recording. Separate them with commas.",
            style = type.bodyMedium,
            color = colors.muted,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(text, { draft = it }, Modifier.fillMaxWidth(), minLines = 3, shape = GloseShapes.Card)
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Save", { onSave(text) }, Modifier.fillMaxWidth(), enabled = loaded)
    }
}

@Composable
internal fun OneTapSheet() {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(Spacing.Screen),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("One-tap recording", style = type.titleMedium, color = colors.ink)
        Text(
            "Quick Settings tile: swipe down twice from the top of the screen, tap the pencil, and drag the Glose tile " +
                "into your tiles.",
            style = type.bodyMedium,
            color = colors.ink,
        )
        Text(
            "Home screen widget: touch and hold an empty spot on your home screen, tap Widgets, and pick Glose. On a " +
                "Nothing phone you can also pick the Nothing-style Glose widget.",
            style = type.bodyMedium,
            color = colors.ink,
        )
        Text("Both start recording straight away with your default mode.", style = type.bodySmall, color = colors.muted)
    }
}
