package app.glose.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.domain.prompt.ALL_TAGS
import app.glose.domain.prompt.tagDisplayText
import app.glose.domain.prompt.tagLabel
import app.glose.domain.prompt.tagRanges
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseSwitch
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.Spacing

@Composable
fun ModeEditorRoute(
    viewModel: ModeEditorViewModel,
    modeId: Long,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Per back-stack entry: survives rotation (keeps the draft), but a new visit loads afresh.
    // A fresh ViewModel (process death) has not loaded, whatever the restored flag says.
    var loaded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(modeId) {
        if (!loaded || !viewModel.hasLoaded) {
            viewModel.load(modeId)
            loaded = true
        }
    }
    LaunchedEffect(state.done) {
        if (state.done) {
            onBack()
            viewModel.onClosed()
        }
    }
    ModeEditorScreen(
        state = state,
        onBack = onBack,
        onSave = viewModel::onSave,
        onNameChange = viewModel::onNameChange,
        onInstructionsChange = viewModel::onInstructionsChange,
        onInsertTag = viewModel::onInsertTag,
        onUseForNewRecordingsChange = viewModel::onUseForNewRecordingsChange,
        onReset = viewModel::onReset,
        onDelete = viewModel::onDelete,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModeEditorScreen(
    state: ModeEditorUiState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onNameChange: (String) -> Unit,
    onInstructionsChange: (TextFieldValue) -> Unit,
    onInsertTag: (String) -> Unit,
    onUseForNewRecordingsChange: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GloseTheme.colors
    Column(modifier.fillMaxSize().background(colors.paper).verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(start = 8.dp, top = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack, Modifier.size(Spacing.TouchTarget)) {
                Text("←", fontSize = 22.sp, color = colors.ink, modifier = Modifier.semantics { contentDescription = "Back" })
            }
            Spacer(Modifier.width(8.dp))
            Text(
                state.title,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            GloseTextButton("Save", onSave, enabled = state.canSave)
        }
        Column(Modifier.padding(horizontal = Spacing.Screen)) {
            FieldLabel("Name")
            OutlinedTextField(state.name, onNameChange, Modifier.fillMaxWidth(), singleLine = true, shape = GloseShapes.Card)
            Spacer(Modifier.height(16.dp))
            FieldLabel("Instructions for the AI")
            OutlinedTextField(
                state.instructions,
                onInstructionsChange,
                Modifier.fillMaxWidth(),
                minLines = 8,
                shape = GloseShapes.Card,
                isError = state.showTranscriptError,
                visualTransformation = TagVisualTransformation(colors.highlightedWord, colors.highlightedWordText),
                colors = OutlinedTextFieldDefaults.colors(errorBorderColor = colors.danger),
            )
            if (state.showTranscriptError) {
                Text(
                    "Add the transcript tag so the AI gets the conversation.",
                    Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.danger,
                )
            }
            Text(
                "Tap an orange tag to move it. Glose fills them in when you send.",
                Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ALL_TAGS.forEach { tag -> GloseChip("+ " + tagLabel(tag), onClick = { onInsertTag(tag) }) }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Spacing.TouchTarget)
                    .toggleable(
                        state.useForNewRecordings,
                        enabled = !state.isDefault,
                        role = Role.Switch,
                        onValueChange = onUseForNewRecordingsChange,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GloseSwitch(state.useForNewRecordings, null)
                Spacer(Modifier.width(16.dp))
                Text("Use for new recordings", style = MaterialTheme.typography.bodyLarge, color = colors.ink)
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (state.loading) {
                    // Wait for the mode: until then built-in and custom modes look the same.
                } else if (state.builtIn != null) {
                    GloseTextButton("Reset to original", onReset)
                } else if (!state.isNew) {
                    TextButton(
                        onDelete,
                        Modifier.heightIn(min = Spacing.ButtonHeight),
                        shape = GloseShapes.Pill,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.danger),
                    ) { Text("Delete mode", style = MaterialTheme.typography.labelLarge) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp), color = GloseTheme.colors.ink)
    Spacer(Modifier.height(8.dp))
}

/** Shows each known tag as a coloured, padded word without changing the text length. */
data class TagVisualTransformation(
    val background: Color,
    val text: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val annotated =
            buildAnnotatedString {
                append(tagDisplayText(raw))
                val style = SpanStyle(background = background, color = this@TagVisualTransformation.text)
                tagRanges(raw).forEach { addStyle(style, it.first, it.last + 1) }
            }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}
