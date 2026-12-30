package app.glose.ui.recordings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.domain.recordings.CardStatus
import app.glose.domain.recordings.DateGroup
import app.glose.domain.recordings.RecordingCard
import app.glose.domain.recordings.newVoicesText
import app.glose.ui.theme.ChipTone
import app.glose.ui.theme.ExtendedRecordButton
import app.glose.ui.theme.GloseCard
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseMark
import app.glose.ui.theme.GloseProgressBar
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.HighlightedText
import app.glose.ui.theme.Spacing
import app.glose.ui.theme.TabularFigures

@Composable
fun RecordingsRoute(
    viewModel: RecordingsViewModel,
    onOpenTranscript: (Long) -> Unit,
    onRecord: () -> Unit,
    onOpenRecording: () -> Unit,
    onNameSpeakers: (Long) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RecordingsScreen(state, viewModel::onQueryChange, onOpenTranscript, onRecord, onOpenRecording, onNameSpeakers = onNameSpeakers)
}

@Composable
fun RecordingsScreen(
    state: RecordingsUiState,
    onQueryChange: (String) -> Unit,
    onOpenTranscript: (Long) -> Unit,
    onRecord: () -> Unit,
    onOpenRecording: () -> Unit,
    modifier: Modifier = Modifier,
    onNameSpeakers: (Long) -> Unit = {},
) {
    val colors = GloseTheme.colors
    Box(modifier.fillMaxSize().background(colors.paper)) {
        Column(Modifier.fillMaxSize()) {
            Header(state, onQueryChange)
            when {
                state.loading -> {
                    Skeleton()
                }

                !state.hasRecordings -> {
                    EmptyState()
                }

                state.sections.isEmpty() -> {
                    Text(
                        "No recordings match “${state.query.trim()}”.",
                        modifier = Modifier.padding(Spacing.Screen),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.muted,
                    )
                }

                else -> {
                    RecordingList(state, onOpenTranscript, onOpenRecording, onNameSpeakers)
                }
            }
        }
        ExtendedRecordButton(onClick = onRecord, modifier = Modifier.align(Alignment.BottomEnd).padding(Spacing.Screen))
    }
}

@Composable
private fun Header(
    state: RecordingsUiState,
    onQueryChange: (String) -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    val colors = GloseTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (searching) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search recordings") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    onQueryChange("")
                    searching = false
                },
                modifier = Modifier.semantics { contentDescription = "Close search" },
            ) { Text("✕", color = colors.ink) }
        } else {
            Text("Recordings", style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Spacer(Modifier.weight(1f))
            if (state.hasRecordings) {
                IconButton(
                    onClick = { searching = true },
                    modifier = Modifier.semantics { contentDescription = "Search" },
                ) { Text("⌕", color = colors.ink) }
            }
        }
    }
}

@Composable
private fun Skeleton() {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) { GloseCard(Modifier.fillMaxWidth().height(72.dp)) {} }
    }
}

@Composable
private fun EmptyState() {
    val colors = GloseTheme.colors
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GloseMark()
        Spacer(Modifier.height(24.dp))
        Text(
            "Your first recording goes here",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Tap Record at your next meeting, lecture or appointment. " +
                "You can also add the Glose tile to Quick Settings for one-tap recording.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}

private fun DateGroup.label() =
    when (this) {
        DateGroup.TODAY -> "Today"
        DateGroup.THIS_WEEK -> "This week"
        DateGroup.EARLIER -> "Earlier"
    }

@Composable
private fun RecordingList(
    state: RecordingsUiState,
    onOpenTranscript: (Long) -> Unit,
    onOpenRecording: () -> Unit,
    onNameSpeakers: (Long) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
        state.sections.forEach { section ->
            item(key = "group-${section.group}") {
                Text(
                    section.group.label().uppercase(),
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = GloseTheme.colors.muted,
                )
            }
            items(section.cards, key = { it.id }) { card ->
                RecordingCardItem(
                    card,
                    onNameSpeakers = { onNameSpeakers(card.id) },
                    onClick = {
                        if (card.status == CardStatus.RECORDING || card.status == CardStatus.PAUSED) {
                            onOpenRecording()
                        } else {
                            onOpenTranscript(card.id)
                        }
                    },
                )
                Spacer(Modifier.height(Spacing.CardGap))
            }
        }
    }
}

@Composable
private fun RecordingCardItem(
    card: RecordingCard,
    onNameSpeakers: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    GloseCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    card.title,
                    style = type.titleSmall.copy(fontSize = 18.sp, lineHeight = 24.sp),
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    card.meta,
                    style = type.bodySmall.copy(fontFeatureSettings = TabularFigures),
                    color = colors.muted,
                )
            }
            Spacer(Modifier.padding(start = 8.dp))
            StatusChip(card, onNameSpeakers)
        }
        if (card.status == CardStatus.TRANSCRIBING) {
            Spacer(Modifier.height(12.dp))
            GloseProgressBar(card.progress / 100f)
        }
        card.excerpt?.let {
            Spacer(Modifier.height(8.dp))
            HighlightedText(it, card.words, style = type.bodyMedium, maxLines = 1)
        }
    }
}

@Composable
private fun StatusChip(
    card: RecordingCard,
    onNameSpeakers: () -> Unit,
) {
    when (card.status) {
        CardStatus.RECORDING -> {
            GloseChip("Recording", tone = ChipTone.Recording)
        }

        CardStatus.PAUSED -> {
            GloseChip("Paused", tone = ChipTone.Neutral)
        }

        CardStatus.TRANSCRIBING -> {
            GloseChip("Transcribing ${card.progress}%", tone = ChipTone.Progress)
        }

        CardStatus.READY -> {
            if (card.newVoices > 0) {
                GloseChip(newVoicesText(card.newVoices), tone = ChipTone.Voices, onClick = onNameSpeakers)
            } else {
                GloseChip("Ready", tone = ChipTone.Success)
            }
        }

        CardStatus.FAILED -> {
            GloseChip("Failed", tone = ChipTone.Danger)
        }
    }
}
