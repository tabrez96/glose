package app.glose.ui.transcript

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.domain.time.formatElapsed
import app.glose.ui.recording.DetailsFields
import app.glose.ui.theme.GloseBottomSheet
import app.glose.ui.theme.GloseCard
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseProgressBar
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseSnackbarHost
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.HighlightedText
import app.glose.ui.theme.PrimaryButton
import app.glose.ui.theme.Spacing
import app.glose.ui.theme.TabularFigures
import kotlinx.coroutines.launch

@Composable
fun TranscriptRoute(
    viewModel: TranscriptViewModel,
    recordingId: Long,
    onBack: () -> Unit,
    onNameSpeakers: (Long) -> Unit,
    onOpenAnswer: (Long) -> Unit = {},
    onOpenApiKeys: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var sendingToAi by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(recordingId) { viewModel.load(recordingId) }
    DisposableEffect(Unit) { onDispose { viewModel.stopPlayback() } }
    LaunchedEffect(state.missing) { if (state.missing) onBack() }
    TranscriptScreen(
        state = state,
        onBack = onBack,
        onSegmentTap = viewModel::onSegmentTap,
        onPlayPause = viewModel::onPlayPause,
        onEditText = viewModel::onEditText,
        onSaveDetails = viewModel::onSaveDetails,
        onTryAgain = viewModel::onTryAgain,
        onExport = {
            scope.launch {
                val text = viewModel.shareText()
                val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(intent, null))
            }
        },
        onDelete = viewModel::onDelete,
        onSendToAi = {
            viewModel.openSendToAi()
            sendingToAi = true
        },
        onChangeSpeaker = viewModel::onChangeSpeaker,
        onSomeoneElse = viewModel::onSomeoneElse,
        onNameSpeakers = { onNameSpeakers(recordingId) },
        onOpenAnswers = { state.answers?.let { onOpenAnswer(it.latestId) } },
        snackbarHostState = snackbarHostState,
    )
    if (sendingToAi) {
        val send by viewModel.sendToAi.collectAsStateWithLifecycle()
        SendToAiSheet(
            state = send,
            onDismiss = { sendingToAi = false },
            onModeSelected = viewModel::onSendModeSelected,
            onCopy = { text ->
                copyRequest(context, text)
                sendingToAi = false
                scope.launch { snackbarHostState.showSnackbar(COPIED_MESSAGE) }
            },
            // Share keeps the sheet open, so a cancelled share returns to the preview.
            onShare = { text -> context.startActivity(Intent.createChooser(shareRequestIntent(text), null)) },
            onSend = { provider ->
                sendingToAi = false
                viewModel.onSend(provider, onOpenAnswer)
            },
            onOpenApiKeys = {
                sendingToAi = false
                onOpenApiKeys()
            },
        )
    }
}

@Composable
fun TranscriptScreen(
    state: TranscriptUiState,
    onBack: () -> Unit,
    onSegmentTap: (SegmentRow) -> Unit,
    onPlayPause: () -> Unit,
    onEditText: (SegmentRow, String) -> Unit,
    onSaveDetails: (String, Long, String) -> Unit,
    onTryAgain: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onSendToAi: () -> Unit,
    onChangeSpeaker: (SegmentRow, Long) -> Unit = { _, _ -> },
    onSomeoneElse: (SegmentRow) -> Unit = {},
    onNameSpeakers: () -> Unit = {},
    onOpenAnswers: () -> Unit = {},
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val colors = GloseTheme.colors
    val ready = state.status == TranscriptStatus.READY
    val transcribing = state.status == TranscriptStatus.TRANSCRIBING
    val failed = state.status == TranscriptStatus.FAILED
    var editing by remember { mutableStateOf<SegmentRow?>(null) }
    val canFixSpeakers = ready && state.speakers.isNotEmpty()
    var fixing by remember { mutableStateOf<SegmentRow?>(null) }
    var editingDetails by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Items before the segments: the progress card and the "First part" label while transcribing.
    val showAnswers = state.answers != null && !failed
    val headerItemCount = (if (transcribing) (if (state.segments.isEmpty()) 1 else 2) else 0) + (if (showAnswers) 1 else 0)
    LaunchedEffect(state.playingSegmentId) {
        val id = state.playingSegmentId ?: return@LaunchedEffect
        val index = headerItemCount + state.segments.indexOfFirst { it.id == id }
        if (index >= headerItemCount && listState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            listState.animateScrollToItem(index)
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(colors.paper)) {
            TopBar(
                state,
                onBack,
                canFixSpeakers = canFixSpeakers,
                onEditDetails = { editingDetails = true },
                onNameSpeakers = onNameSpeakers,
                onExport = onExport,
                onDelete = { confirmingDelete = true },
            )
            if (!failed) {
                Text(
                    if (transcribing) "${state.meta} · ${state.modeName}" else state.meta,
                    Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
                if (ready) TranscriptChips(state.modeName, state.speakers)
            }
            LazyColumn(
                Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.CardGap),
            ) {
                state.answers?.let { answers -> if (showAnswers) item { AnswersCard(answers, onOpenAnswers) } }
                if (transcribing) {
                    item { ProgressCard(state) }
                    if (state.segments.isNotEmpty()) {
                        item { Text("First part of the transcript:", style = MaterialTheme.typography.bodySmall, color = colors.muted) }
                    }
                }
                if (failed) {
                    item { FailedCard(state.failureMessage, onTryAgain) }
                    item {
                        Text(
                            "Tip: allow Glose to run in the background in your phone's battery settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                        )
                    }
                } else {
                    items(state.segments, key = { it.id }) { segment ->
                        SegmentCard(
                            segment = segment,
                            words = state.words,
                            playing = segment.id == state.playingSegmentId,
                            onTap = { onSegmentTap(segment) },
                            canFixSpeaker = canFixSpeakers,
                            onChangeSpeaker = { fixing = segment },
                            onEdit = { editing = segment },
                        )
                    }
                }
            }
            if (!failed) BottomBar(state, onPlayPause, onSendToAi)
        }
        GloseSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    fixing?.let { segment ->
        FixSpeakerSheet(
            segment,
            state.speakers,
            onPick = { onChangeSpeaker(segment, it) },
            onSomeoneElse = { onSomeoneElse(segment) },
            onDismiss = { fixing = null },
        )
    }
    editing?.let { segment ->
        EditTextSheet(segment, onDismiss = { editing = null }, onSave = { onEditText(segment, it) })
    }
    if (editingDetails) {
        EditDetailsSheet(state, onDismiss = { editingDetails = false }, onSave = onSaveDetails)
    }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            containerColor = colors.surface,
            title = { Text("Delete this recording?") },
            text = { Text("The audio and transcript are removed from your phone.") },
            confirmButton = {
                TextButton({
                    confirmingDelete = false
                    onDelete()
                }) { Text("Delete", color = colors.danger) }
            },
            dismissButton = { TextButton({ confirmingDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TopBar(
    state: TranscriptUiState,
    onBack: () -> Unit,
    canFixSpeakers: Boolean,
    onEditDetails: () -> Unit,
    onNameSpeakers: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = GloseTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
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
        if (state.status != TranscriptStatus.FAILED) {
            Box {
                IconButton({ menuOpen = true }, Modifier.size(Spacing.TouchTarget)) {
                    Text("⋮", fontSize = 22.sp, color = colors.ink, modifier = Modifier.semantics { contentDescription = "More options" })
                }
                DropdownMenu(menuOpen, { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit details") },
                        onClick = {
                            menuOpen = false
                            onEditDetails()
                        },
                    )
                    if (canFixSpeakers) {
                        DropdownMenuItem(
                            text = { Text("Name speakers") },
                            onClick = {
                                menuOpen = false
                                onNameSpeakers()
                            },
                        )
                    }
                    if (state.status == TranscriptStatus.READY) {
                        DropdownMenuItem(
                            text = { Text("Export text") },
                            onClick = {
                                menuOpen = false
                                onExport()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete recording") },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TranscriptChips(
    modeName: String,
    speakers: List<SpeakerLabel>,
) {
    // One scrolling row, so many speakers can't take the height the transcript list needs.
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GloseChip(modeName)
        speakers.forEach { GloseChip(it.label) }
    }
}

@Composable
private fun AnswersCard(
    answers: AnswersSummary,
    onClick: () -> Unit,
) {
    val colors = GloseTheme.colors
    GloseCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("✦ ${answers.title}", style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                Text(answers.latest, style = MaterialTheme.typography.bodySmall, color = colors.muted)
            }
            Text("›", color = colors.muted, fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

@Composable
private fun ProgressCard(state: TranscriptUiState) {
    val colors = GloseTheme.colors
    GloseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Writing it down…",
                Modifier.weight(1f),
                color = colors.ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text("${state.progress}%", style = MaterialTheme.typography.bodySmall, color = colors.muted)
        }
        Spacer(Modifier.height(12.dp))
        GloseProgressBar(state.progress / 100f)
        Spacer(Modifier.height(12.dp))
        Text(
            "${state.timeLeft} This happens on your phone and keeps going if you leave Glose. You can listen to the audio now.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
        )
    }
}

@Composable
private fun FailedCard(
    message: String,
    onTryAgain: () -> Unit,
) {
    val colors = GloseTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.dangerSoft, GloseShapes.Card)
            .border(1.dp, colors.danger.copy(alpha = 0.3f), GloseShapes.Card)
            .padding(16.dp),
    ) {
        Text("Couldn't finish the transcript", color = colors.dangerText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = colors.dangerText)
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Try again", onTryAgain)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SegmentCard(
    segment: SegmentRow,
    words: List<String>,
    playing: Boolean,
    onTap: () -> Unit,
    canFixSpeaker: Boolean,
    onChangeSpeaker: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = GloseTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(GloseShapes.Card)
                .background(if (playing) colors.playingSegment else colors.surface)
                .border(if (playing) 2.dp else 1.dp, if (playing) colors.playingSegmentBorder else colors.line, GloseShapes.Card)
                .combinedClickable(onClick = onTap, onLongClick = { menuOpen = true }, onLongClickLabel = "Show actions")
                .semantics {
                    role = Role.Button
                    customActions =
                        listOfNotNull(
                            if (canFixSpeaker) {
                                CustomAccessibilityAction("Change speaker") {
                                    onChangeSpeaker()
                                    true
                                }
                            } else {
                                null
                            },
                            CustomAccessibilityAction("Edit text") {
                                onEdit()
                                true
                            },
                        )
                }.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    segment.speaker?.let { speaker ->
                        SpeakerAvatar(speaker, 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            speaker.label,
                            Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (speaker.named) colors.ink else colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (segment.edited) Spacer(Modifier.width(8.dp))
                    }
                    if (segment.edited) Text("Edited", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                }
                Text(
                    segment.time,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TabularFigures),
                    color = colors.muted,
                )
            }
            Spacer(Modifier.height(4.dp))
            HighlightedText(segment.text, words, style = MaterialTheme.typography.bodyMedium.copy(color = colors.ink))
        }
        DropdownMenu(menuOpen, { menuOpen = false }) {
            if (canFixSpeaker) {
                DropdownMenuItem(
                    text = { Text("Change speaker") },
                    onClick = {
                        menuOpen = false
                        onChangeSpeaker()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("Edit text") },
                onClick = {
                    menuOpen = false
                    onEdit()
                },
            )
        }
    }
}

@Composable
private fun BottomBar(
    state: TranscriptUiState,
    onPlayPause: () -> Unit,
    onSendToAi: () -> Unit,
) {
    val colors = GloseTheme.colors
    val ready = state.status == TranscriptStatus.READY
    HorizontalDivider(color = colors.line)
    Column(Modifier.padding(16.dp)) {
        if (ready) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .clickable(onClick = onPlayPause)
                        .semantics { contentDescription = if (state.playing) "Pause" else "Play" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.playing) {
                        Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(2) { Box(Modifier.size(4.dp, 16.dp).background(colors.onPrimary, RoundedCornerShape(1.dp))) }
                        }
                    } else {
                        PlayTriangle(colors.onPrimary)
                    }
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    val fraction = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth().height(3.dp).background(colors.line, GloseShapes.Pill)) {
                        Box(Modifier.fillMaxWidth(fraction).height(3.dp).background(colors.primary, GloseShapes.Pill))
                    }
                    Spacer(Modifier.height(6.dp))
                    val timeStyle = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TabularFigures)
                    Row {
                        Text(formatElapsed(state.positionMs), style = timeStyle, color = colors.muted)
                        Spacer(Modifier.weight(1f))
                        Text(formatElapsed(state.durationMs), style = timeStyle, color = colors.muted)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        PrimaryButton(
            text = if (ready) "Send to AI" else "Send to AI (after transcription)",
            onClick = onSendToAi,
            modifier = Modifier.fillMaxWidth(),
            enabled = ready,
            icon = { Text("✦") },
        )
    }
}

@Composable
private fun PlayTriangle(color: Color) {
    Canvas(Modifier.size(16.dp).clearAndSetSemantics {}) {
        val path =
            Path().apply {
                moveTo(size.width * 0.15f, 0f)
                lineTo(size.width, size.height / 2)
                lineTo(size.width * 0.15f, size.height)
                close()
            }
        drawPath(path, color)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTextSheet(
    segment: SegmentRow,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(segment.id) { mutableStateOf(segment.text) }
    GloseBottomSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Edit text", style = MaterialTheme.typography.titleSmall, color = GloseTheme.colors.ink)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), minLines = 3, shape = GloseShapes.Card)
            Spacer(Modifier.height(16.dp))
            SheetButtons(
                onCancel = onDismiss,
                saveEnabled = text.isNotBlank(),
                onSave = {
                    onSave(text)
                    onDismiss()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditDetailsSheet(
    state: TranscriptUiState,
    onDismiss: () -> Unit,
    onSave: (String, Long, String) -> Unit,
) {
    var context by remember { mutableStateOf(state.context) }
    var vocabulary by remember { mutableStateOf(state.vocabulary) }
    var modeId by remember { mutableStateOf(state.selectedModeId) }
    GloseBottomSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Edit details", style = MaterialTheme.typography.titleSmall, color = GloseTheme.colors.ink)
            DetailsFields(
                context = context,
                vocabulary = vocabulary,
                modes = state.modes,
                selectedModeId = modeId,
                onContextChange = { context = it },
                onVocabularyChange = { vocabulary = it },
                onModeSelected = { modeId = it.id },
            )
            Spacer(Modifier.height(16.dp))
            SheetButtons(
                onCancel = onDismiss,
                saveEnabled = true,
                onSave = {
                    onSave(context, modeId, vocabulary)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun SheetButtons(
    onCancel: () -> Unit,
    saveEnabled: Boolean,
    onSave: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GloseTextButton("Cancel", onCancel)
        PrimaryButton("Save", onSave, enabled = saveEnabled)
    }
}

@Composable
private fun SpeakerAvatar(
    speaker: SpeakerLabel,
    size: Dp,
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(speakerColor(GloseTheme.colors.speakers, speaker.number))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        // Same colours and white text in both themes (ux.md).
        Text(speaker.initial, color = Color.White, fontSize = if (size < 32.dp) 11.sp else 17.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FixSpeakerSheet(
    segment: SegmentRow,
    speakers: List<SpeakerLabel>,
    onPick: (Long) -> Unit,
    onSomeoneElse: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GloseTheme.colors
    GloseBottomSheet(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Who said this?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink)
            Spacer(Modifier.height(4.dp))
            Text(
                "${segment.time} · “${segment.text}”",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            speakers.forEach { speaker ->
                val current = segment.speaker?.id == speaker.id
                SheetRow(
                    Modifier
                        .background(colors.surface)
                        .border(if (current) 2.dp else 1.dp, if (current) colors.primary else colors.line, GloseShapes.Card)
                        .selectable(selected = current, role = Role.RadioButton) {
                            onPick(speaker.id)
                            onDismiss()
                        },
                ) {
                    SpeakerAvatar(speaker, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        speaker.label,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (speaker.named) colors.ink else colors.muted,
                    )
                    if (current) Text("✓", color = colors.ink, modifier = Modifier.clearAndSetSemantics {})
                }
                Spacer(Modifier.height(12.dp))
            }
            SheetRow(
                Modifier
                    .background(colors.surface)
                    .border(1.dp, colors.line, GloseShapes.Card)
                    .clickable(role = Role.Button) {
                        onSomeoneElse()
                        onDismiss()
                    },
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.line)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = colors.ink, fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Text("Someone else…", style = MaterialTheme.typography.bodyLarge, color = colors.ink)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { GloseTextButton("Cancel", onDismiss) }
        }
    }
}

@Composable
private fun SheetRow(
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(GloseShapes.Card)
            .then(modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
