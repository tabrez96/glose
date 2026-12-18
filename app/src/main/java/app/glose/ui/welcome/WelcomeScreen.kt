package app.glose.ui.welcome

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.domain.model.SpeechModel
import app.glose.domain.onboarding.modelProgressText
import app.glose.ui.theme.ChipTone
import app.glose.ui.theme.GloseCard
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseMark
import app.glose.ui.theme.GloseProgressBar
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseSwitch
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.PrimaryButton
import app.glose.ui.theme.Spacing
import app.glose.ui.theme.TabularFigures

@Composable
fun WelcomeRoute(
    viewModel: WelcomeViewModel,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    fun micGranted() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            // The notifications answer is ignored: recording works without it.
            viewModel.onMicResult(result[Manifest.permission.RECORD_AUDIO] == true)
        }
    LifecycleResumeEffect(state.step) {
        // Back from system settings with the microphone allowed: carry on.
        if (state.step == WelcomeStep.MIC_DENIED && micGranted()) viewModel.onMicResult(true)
        onPauseOrDispose {}
    }
    BackHandler(enabled = state.step != WelcomeStep.CONSENT) { viewModel.onBack() }
    WelcomeScreen(
        state = state,
        onConsentReminderChange = viewModel::onConsentReminderChange,
        onContinue = {
            if (micGranted()) {
                viewModel.onMicResult(true)
            } else {
                val permissions =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        arrayOf(Manifest.permission.RECORD_AUDIO)
                    }
                launcher.launch(permissions)
            }
        },
        onOpenSettings = {
            context.startActivity(appSettingsIntent(context))
        },
        onNotNow = viewModel::onNotNow,
        onBack = viewModel::onBack,
        onSelectModel = viewModel::onSelectModel,
        onRetry = viewModel::onRetry,
        onFinish = { viewModel.finish(onDone) },
    )
}

fun appSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

/** The microphone-denied step as its own screen, for when recording is refused after onboarding. */
@Composable
fun MicDeniedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(GloseTheme.colors.paper)
            .verticalScroll(rememberScrollState())
            .padding(Spacing.Screen),
    ) {
        MicDeniedStep(onBack, { context.startActivity(appSettingsIntent(context)) }, onBack, caption = null)
    }
}

@Composable
fun WelcomeScreen(
    state: WelcomeUiState,
    onConsentReminderChange: (Boolean) -> Unit,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
    onNotNow: () -> Unit,
    onBack: () -> Unit,
    onSelectModel: (SpeechModel) -> Unit,
    onRetry: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(GloseTheme.colors.paper)
            .verticalScroll(key(state.step) { rememberScrollState() })
            .padding(Spacing.Screen),
    ) {
        when (state.step) {
            WelcomeStep.CONSENT -> ConsentStep(state.consentReminder, onConsentReminderChange, onContinue)
            WelcomeStep.MIC_DENIED -> MicDeniedStep(onBack, onOpenSettings, onNotNow)
            WelcomeStep.MODEL -> ModelStep(state, onBack, onSelectModel, onRetry, onFinish)
        }
    }
}

@Composable
private fun Caption(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodySmall,
        color = GloseTheme.colors.muted,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ConsentStep(
    consentReminder: Boolean,
    onConsentReminderChange: (Boolean) -> Unit,
    onContinue: () -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    Spacer(Modifier.height(32.dp))
    GloseMark(size = 56.dp)
    Spacer(Modifier.height(24.dp))
    Text("Understand every word you hear.", style = type.titleLarge, color = colors.ink)
    Spacer(Modifier.height(8.dp))
    Text(
        "Glose records a conversation, writes it down on your phone, and gets it ready for an AI to explain the " +
            "terms you didn't know.",
        style = type.bodyLarge,
        color = colors.muted,
    )
    Spacer(Modifier.height(24.dp))
    GloseCard(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🔒", fontSize = 24.sp, modifier = Modifier.clearAndSetSemantics {})
            Column {
                Text("Stays on your phone", style = type.labelLarge, color = colors.ink)
                Text(
                    "Audio, transcripts and voices never leave it. The only download is the speech model.",
                    style = type.bodySmall,
                    color = colors.muted,
                )
            }
        }
    }
    Spacer(Modifier.height(Spacing.CardGap))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = GloseShapes.Card,
        color = colors.playingSegment,
        border = BorderStroke(1.dp, colors.playingSegmentBorder),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("Before you record anyone", style = type.titleSmall, color = colors.ink)
            Spacer(Modifier.height(6.dp))
            Text(
                "In many places you need everyone's agreement to record them, and the rules depend on where you are. " +
                    "Glose can't decide that for you, so please ask first.",
                style = type.bodySmall,
                color = colors.ink,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(consentReminder, role = Role.Switch, onValueChange = onConsentReminderChange),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GloseSwitch(consentReminder, null)
                Text("Remind me each time I start recording", style = type.bodyMedium, color = colors.ink)
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    PrimaryButton("I understand, continue", onContinue, Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
    Caption("Step 1 of 3 · Next: microphone, then speech model")
}

@Composable
private fun StepHeader(
    title: String,
    onBack: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack, Modifier.size(Spacing.TouchTarget)) {
            Text("←", fontSize = 22.sp, modifier = Modifier.semantics { contentDescription = "Back" })
        }
        Spacer(Modifier.size(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = GloseTheme.colors.ink)
    }
}

@Composable
internal fun ColumnScope.MicDeniedStep(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onNotNow: () -> Unit,
    caption: String? = "Step 2 of 3",
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    StepHeader("Microphone", onBack)
    Spacer(Modifier.height(32.dp))
    Text("🎙", fontSize = 40.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().clearAndSetSemantics {})
    Spacer(Modifier.height(16.dp))
    Text(
        "Glose needs the microphone",
        modifier = Modifier.fillMaxWidth(),
        style = type.titleMedium,
        color = colors.ink,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        "Without it, Glose can't record. Audio stays on your phone.",
        modifier = Modifier.fillMaxWidth(),
        style = type.bodyMedium,
        color = colors.muted,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    PrimaryButton("Open phone settings", onOpenSettings, Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    GloseTextButton("Not now", onNotNow, Modifier.align(Alignment.CenterHorizontally))
    Spacer(Modifier.height(8.dp))
    caption?.let { Caption(it) }
}

@Composable
private fun ModelStep(
    state: WelcomeUiState,
    onBack: () -> Unit,
    onSelectModel: (SpeechModel) -> Unit,
    onRetry: () -> Unit,
    onFinish: () -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    StepHeader("Speech model", onBack)
    Spacer(Modifier.height(8.dp))
    Text(
        "Glose turns speech into text on your phone. Pick a model to download once; you can change it later in Settings.",
        style = type.bodyLarge,
        color = colors.muted,
    )
    Spacer(Modifier.height(16.dp))
    ModelCard(
        SpeechModel.BASE,
        "${SpeechModel.BASE.sizeMb} MB · faster, good for clear speech · about 10 min to process a 1-hour recording " +
            "on most phones",
        recommended = true,
        selected = state.model == SpeechModel.BASE,
        onClick = { onSelectModel(SpeechModel.BASE) },
    )
    Spacer(Modifier.height(12.dp))
    ModelCard(
        SpeechModel.SMALL,
        "${SpeechModel.SMALL.sizeMb} MB · slower, better with accents and specialist words · about 30 min per hour " +
            "of audio",
        recommended = false,
        selected = state.model == SpeechModel.SMALL,
        onClick = { onSelectModel(SpeechModel.SMALL) },
    )
    Spacer(Modifier.height(12.dp))
    val p = modelProgressText(state.model, state.modelStatus)
    GloseCard(Modifier.fillMaxWidth(), onClick = if (p.canRetry) onRetry else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.title, Modifier.weight(1f), style = type.labelLarge, color = colors.ink)
            p.amount?.let {
                Text(
                    it,
                    style = type.bodySmall.copy(fontFeatureSettings = TabularFigures),
                    color = colors.muted,
                )
            }
        }
        p.fraction?.let {
            Spacer(Modifier.height(8.dp))
            GloseProgressBar(it)
        }
        Spacer(Modifier.height(8.dp))
        Text(p.detail, style = type.bodySmall, color = colors.muted)
    }
    Spacer(Modifier.height(20.dp))
    PrimaryButton("Start using Glose", onFinish, Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
    Caption("Step 3 of 3")
}

@Composable
private fun ModelCard(
    model: SpeechModel,
    description: String,
    recommended: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = GloseTheme.colors
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(GloseShapes.Card)
                .selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = GloseShapes.Card,
        color = colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.ink else colors.line),
    ) {
        Column(Modifier.padding(PaddingValues(horizontal = 16.dp, vertical = 14.dp))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    model.label,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 18.sp),
                    color = colors.ink,
                )
                if (recommended) GloseChip("Recommended", tone = ChipTone.Progress)
            }
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        }
    }
}
