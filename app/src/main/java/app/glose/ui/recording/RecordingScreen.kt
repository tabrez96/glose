package app.glose.ui.recording

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.domain.recording.LEVEL_BARS
import app.glose.domain.recording.PauseReason
import app.glose.domain.recording.recordingStatusAnnouncement
import app.glose.domain.time.formatElapsed
import app.glose.ui.theme.ChipTone
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.RecordButton
import app.glose.ui.theme.RecordDot
import app.glose.ui.theme.Spacing
import app.glose.ui.theme.TabularFigures

@Composable
fun RecordingRoute(
    viewModel: RecordingViewModel,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.finished) { if (state.finished) onClose() }
    RecordingScreen(
        state = state,
        context = viewModel.context,
        vocabulary = viewModel.vocabulary,
        onContextChange = viewModel::onContextChange,
        onVocabularyChange = viewModel::onVocabularyChange,
        onModeSelected = viewModel::onModeSelected,
        onPauseResume = viewModel::onPauseResume,
        onStop = viewModel::onStop,
        onMinimise = onClose,
    )
}

@Composable
fun RecordingScreen(
    state: RecordingUiState,
    context: String,
    vocabulary: String,
    onContextChange: (String) -> Unit,
    onVocabularyChange: (String) -> Unit,
    onModeSelected: (ModeChoice) -> Unit,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onMinimise: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GloseTheme.colors
    val interrupted = state.paused && state.pauseReason == PauseReason.CALL
    Column(modifier.fillMaxSize().background(colors.paper)) {
        Row(
            Modifier.padding(start = 8.dp, top = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onMinimise, Modifier.size(Spacing.TouchTarget)) {
                Text("⌄", fontSize = 22.sp, color = colors.ink, modifier = Modifier.semantics { contentDescription = "Minimise" })
            }
            Spacer(Modifier.size(8.dp))
            Text("Recording", style = MaterialTheme.typography.titleMedium, color = colors.ink)
        }
        Spacer(Modifier.height(16.dp))
        Status(state, Modifier.align(Alignment.CenterHorizontally))
        Text(
            formatElapsed(state.elapsedMs),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("timer")
                    .clearAndSetSemantics { contentDescription = "Elapsed time ${formatElapsed(state.elapsedMs)}" },
            style =
                MaterialTheme.typography.displayLarge.copy(
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = TabularFigures,
                ),
            color = if (state.paused) colors.muted else colors.ink,
            textAlign = TextAlign.Center,
        )
        if (interrupted) {
            InterruptedBody(state.elapsedMs, onPauseResume, onStop)
        } else {
            if (!state.paused) LevelBars(state.levels, Modifier.align(Alignment.CenterHorizontally))
            Text(
                "Keeps recording with the screen off. Stop from the notification too.",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                textAlign = TextAlign.Center,
            )
            Details(state, context, vocabulary, onContextChange, onVocabularyChange, onModeSelected, Modifier.weight(1f))
            Controls(state.paused, onPauseResume, onStop)
        }
    }
}

@Composable
private fun Status(
    state: RecordingUiState,
    modifier: Modifier,
) {
    val colors = GloseTheme.colors
    Row(
        modifier
            .testTag("status")
            .clearAndSetSemantics {
                contentDescription = recordingStatusAnnouncement(state.paused, state.pauseReason)
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.paused) {
            PauseBars(12.dp, colors.muted)
            Text("Paused", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = colors.muted)
        } else {
            CompositionLocalProvider(LocalContentColor provides colors.record) { RecordDot(14.dp) }
            Text("Recording", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = colors.record)
        }
    }
}

@Composable
private fun LevelBars(
    levels: List<Float>,
    modifier: Modifier,
) {
    val colors = GloseTheme.colors
    val padded = List((LEVEL_BARS - levels.size).coerceAtLeast(0)) { 0f } + levels
    Row(
        modifier.height(64.dp).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        padded.forEach { level ->
            Box(Modifier.width(3.dp).height(maxOf(6.dp, 64.dp * level)).background(colors.record, RoundedCornerShape(2.dp)))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Details(
    state: RecordingUiState,
    context: String,
    vocabulary: String,
    onContextChange: (String) -> Unit,
    onVocabularyChange: (String) -> Unit,
    onModeSelected: (ModeChoice) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        FieldLabel("What's this about? (optional)")
        OutlinedTextField(context, onContextChange, Modifier.fillMaxWidth(), maxLines = 3, shape = GloseShapes.Card)
        Spacer(Modifier.height(16.dp))
        FieldLabel("Mode")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.modes.forEach { mode ->
                val isSelected = mode.id == state.selectedModeId
                GloseChip(
                    mode.name,
                    modifier = Modifier.semantics { selected = isSelected },
                    tone = if (isSelected) ChipTone.Selected else ChipTone.Neutral,
                    onClick = { onModeSelected(mode) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        FieldLabel("Words to listen for (optional)")
        OutlinedTextField(vocabulary, onVocabularyChange, Modifier.fillMaxWidth(), singleLine = true, shape = GloseShapes.Card)
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp), color = GloseTheme.colors.ink)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Controls(
    paused: Boolean,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = GloseTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(52.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        ControlColumn(if (paused) "Resume" else "Pause") {
            Surface(onClick = onPauseResume, modifier = Modifier.size(56.dp), shape = CircleShape, color = colors.neutral) {
                Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                    if (paused) {
                        CompositionLocalProvider(LocalContentColor provides colors.record) { RecordDot(16.dp) }
                    } else {
                        PauseBars(16.dp, colors.ink)
                    }
                }
            }
        }
        ControlColumn("Stop and save") {
            Surface(onClick = onStop, modifier = Modifier.size(80.dp), shape = CircleShape, color = colors.record) {
                Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(26.dp).background(colors.onRecord, RoundedCornerShape(4.dp)))
                }
            }
        }
    }
}

@Composable
private fun ControlColumn(
    label: String,
    button: @Composable () -> Unit,
) {
    Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        button()
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = GloseTheme.colors.muted)
    }
}

@Composable
private fun ColumnScope.InterruptedBody(
    elapsedMs: Long,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    Spacer(Modifier.height(24.dp))
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = GloseShapes.Card,
        color = colors.playingSegment,
        border = BorderStroke(1.dp, colors.playingSegmentBorder),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("Paused for a phone call", style = type.titleSmall, color = colors.ink)
            Spacer(Modifier.height(6.dp))
            Text(
                "Everything up to ${formatElapsed(elapsedMs)} is saved. Resume when you're back in the conversation.",
                style = type.bodySmall,
                color = colors.ink,
            )
        }
    }
    Spacer(Modifier.weight(1f))
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RecordButton("Resume", onResume, Modifier.weight(1f).heightIn(min = 64.dp))
        OutlinedButton(
            onStop,
            Modifier.weight(1f).heightIn(min = 64.dp),
            shape = GloseShapes.Pill,
            border = BorderStroke(1.dp, colors.ink),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface, contentColor = colors.ink),
        ) { Text("Stop and save", style = type.labelLarge) }
    }
}

@Composable
private fun PauseBars(
    height: Dp,
    color: Color,
) {
    Row(Modifier.height(height), horizontalArrangement = Arrangement.spacedBy(height / 4)) {
        repeat(2) {
            Box(
                Modifier
                    .width(height / 4)
                    .height(height)
                    .clip(RoundedCornerShape(1.dp))
                    .background(color),
            )
        }
    }
}
