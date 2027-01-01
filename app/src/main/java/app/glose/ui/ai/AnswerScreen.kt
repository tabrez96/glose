package app.glose.ui.ai

import android.content.Intent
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.domain.ai.AiAnswerStatus
import app.glose.domain.ai.AiFailure
import app.glose.domain.ai.AnswerPosition
import app.glose.domain.ai.MarkdownBlock
import app.glose.domain.ai.MarkdownSpan
import app.glose.domain.ai.parseAnswerMarkdown
import app.glose.ui.theme.GloseCard
import app.glose.ui.theme.GloseSnackbarHost
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.PrimaryButton
import app.glose.ui.theme.SecondaryButton
import app.glose.ui.theme.Spacing
import app.glose.ui.transcript.copyRequest
import app.glose.ui.transcript.shareRequestIntent
import kotlinx.coroutines.launch

private const val COPIED = "Copied."

@Composable
fun AnswerRoute(
    viewModel: AnswerViewModel,
    answerId: Long,
    onBack: () -> Unit,
    onOpenApiKeys: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Saved, so rotating the phone keeps the answer paged to rather than going back to the one opened.
    var shownId by rememberSaveable(answerId) { mutableLongStateOf(answerId) }
    LaunchedEffect(answerId) { viewModel.load(shownId) }
    // The view model is shared, so ignore a "missing" left over from another answer.
    LaunchedEffect(state.missing, state.id) { if (state.missing && state.id == shownId) onBack() }
    AnswerScreen(
        state = state,
        snackbarHostState = snackbar,
        onBack = onBack,
        onCopy = { text ->
            copyRequest(context, text)
            scope.launch { snackbar.showSnackbar(COPIED) }
        },
        onShare = { text -> context.startActivity(Intent.createChooser(shareRequestIntent(text), null)) },
        onOpenAnswer = {
            shownId = it
            viewModel.onOpenAnswer(it)
        },
        onTryAgain = viewModel::onTryAgain,
        onCancel = viewModel::onCancelOrDelete,
        onDelete = viewModel::onCancelOrDelete,
        onReplaceKey = onOpenApiKeys,
    )
}

@Composable
fun AnswerScreen(
    state: AnswerUiState,
    onBack: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onTryAgain: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onReplaceKey: () -> Unit,
    onOpenAnswer: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    var menuOpen by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    // The dialog acts on the answer on screen. Close it when that answer changes.
    LaunchedEffect(state.id) { confirmingDelete = false }
    Box(modifier.fillMaxSize().background(colors.paper)) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(start = 8.dp, top = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack, Modifier.size(Spacing.TouchTarget)) {
                    Text("←", fontSize = 22.sp, color = colors.ink, modifier = Modifier.semantics { contentDescription = "Back" })
                }
                Spacer(Modifier.width(8.dp))
                Text("Answer", Modifier.weight(1f), style = type.titleMedium, color = colors.ink)
                if (state.status == AiAnswerStatus.DONE) {
                    Box {
                        IconButton({ menuOpen = true }, Modifier.size(Spacing.TouchTarget)) {
                            Text(
                                "⋮",
                                fontSize = 22.sp,
                                color = colors.ink,
                                modifier = Modifier.semantics { contentDescription = "More options" },
                            )
                        }
                        DropdownMenu(menuOpen, { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Delete answer") },
                                onClick = {
                                    menuOpen = false
                                    confirmingDelete = true
                                },
                            )
                        }
                    }
                }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Screen),
            ) {
                Text(state.recordingTitle, style = type.titleMedium, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(state.sourceLine, style = type.bodySmall, color = colors.muted)
                state.position?.let { Pager(it, onOpenAnswer) }
                Spacer(Modifier.height(16.dp))
                when (state.status) {
                    AiAnswerStatus.SENDING -> Sending(state, onCancel)
                    AiAnswerStatus.FAILED -> Failed(state, onReplaceKey, onTryAgain, onCopy)
                    AiAnswerStatus.DONE -> SelectionContainer { MarkdownText(state.text) }
                }
                Spacer(Modifier.height(16.dp))
            }
            if (state.status == AiAnswerStatus.DONE) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton("Copy", { onCopy(state.text) }, Modifier.weight(1f))
                    PrimaryButton("Share…", { onShare(state.text) }, Modifier.weight(1f))
                }
            }
        }
        GloseSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            containerColor = colors.surface,
            title = { Text("Delete this answer?") },
            text = { Text("The recording and transcript stay. You can send the request again any time.") },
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
private fun Sending(
    state: AnswerUiState,
    onCancel: () -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    Text("Asking ${state.provider.displayName}…", style = type.titleMedium, color = colors.ink)
    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(Modifier.fillMaxWidth(), color = colors.primary, trackColor = colors.line)
    Spacer(Modifier.height(12.dp))
    Text(
        "Long transcripts can take a minute. You can leave this screen: the answer is saved with the recording when it arrives.",
        style = type.bodySmall,
        color = colors.muted,
    )
    Spacer(Modifier.height(16.dp))
    SecondaryButton("Cancel", onCancel, Modifier.fillMaxWidth())
}

@Composable
private fun Failed(
    state: AnswerUiState,
    onReplaceKey: () -> Unit,
    onTryAgain: () -> Unit,
    onCopy: (String) -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    val failure = state.failure ?: return
    GloseCard(Modifier.fillMaxWidth()) {
        Text(failure.title(state.provider), style = type.titleSmall, color = colors.danger)
        Spacer(Modifier.height(4.dp))
        Text(failure.detail(state.provider), style = type.bodyMedium, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(failure.reassurance, style = type.bodyMedium, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(failure.hint(state.provider), style = type.bodySmall, color = colors.muted)
    }
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (failure == AiFailure.BAD_KEY || failure == AiFailure.NO_KEY) {
            SecondaryButton("Replace key", onReplaceKey, Modifier.weight(1f))
        }
        PrimaryButton("Try again", onTryAgain, Modifier.weight(1f))
    }
    GloseTextButton("Copy the request instead", { onCopy(state.request) }, Modifier.fillMaxWidth())
}

@Composable
private fun Pager(
    position: AnswerPosition,
    onOpenAnswer: (Long) -> Unit,
) {
    val colors = GloseTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        PagerButton("‹", "Earlier answer", position.earlierId, onOpenAnswer)
        Text(
            "Answer ${position.number} of ${position.total}",
            Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = colors.ink,
        )
        PagerButton("›", "Later answer", position.laterId, onOpenAnswer)
    }
}

@Composable
private fun PagerButton(
    glyph: String,
    description: String,
    target: Long?,
    onOpenAnswer: (Long) -> Unit,
) {
    val colors = GloseTheme.colors
    IconButton({ target?.let(onOpenAnswer) }, Modifier.size(Spacing.TouchTarget), enabled = target != null) {
        Text(
            glyph,
            fontSize = 22.sp,
            color = if (target != null) colors.ink else colors.muted.copy(alpha = 0.4f),
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

/** The answer as the small Markdown subset the providers use; Copy and Share keep the original text. */
@Composable
private fun MarkdownText(text: String) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    val blocks = remember(text) { parseAnswerMarkdown(text) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    Text(block.spans.toAnnotated(), Modifier.padding(top = 8.dp), style = type.titleSmall, color = colors.ink)
                }

                is MarkdownBlock.Paragraph -> {
                    Text(block.spans.toAnnotated(), style = type.bodyLarge, color = colors.ink)
                }

                is MarkdownBlock.ListItem -> {
                    Row {
                        Text(block.marker, Modifier.width(24.dp), style = type.bodyLarge, color = colors.ink)
                        Text(block.spans.toAnnotated(), Modifier.weight(1f), style = type.bodyLarge, color = colors.ink)
                    }
                }
            }
        }
    }
}

private fun List<MarkdownSpan>.toAnnotated(): AnnotatedString =
    buildAnnotatedString {
        forEach { span ->
            if (span.bold) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(span.text) } else append(span.text)
        }
    }
