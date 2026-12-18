package app.glose.ui.recording

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glose.ui.theme.GloseBottomSheet
import app.glose.ui.theme.GloseSwitch
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.RecordButton

/** Wraps the Recordings screen: consent sheet, microphone check, then opens S03 once recording runs. */
@Composable
fun RecordStartHost(
    viewModel: RecordStartViewModel,
    onOpenRecording: () -> Unit,
    onMicDenied: () -> Unit,
    content: @Composable (onRecord: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val showConsent by viewModel.showConsent.collectAsStateWithLifecycle()
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            // The notifications answer is ignored: recording works without it.
            if (result[Manifest.permission.RECORD_AUDIO] == true) viewModel.startRecording() else viewModel.onMicDenied()
        }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                RecordStartEvent.CheckMicAndStart -> {
                    val granted =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        viewModel.startRecording()
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        launcher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS))
                    } else {
                        launcher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                    }
                }

                RecordStartEvent.OpenRecording -> {
                    onOpenRecording()
                }

                RecordStartEvent.MicDenied -> {
                    onMicDenied()
                }
            }
        }
    }
    content(viewModel::onRecord)
    if (showConsent) ConsentSheet(viewModel::onConsentConfirmed, viewModel::onConsentCancelled)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsentSheet(
    onConfirm: (dontRemindAgain: Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    var dontRemind by rememberSaveable { mutableStateOf(false) }
    GloseBottomSheet(onDismissRequest = onCancel) {
        ConsentSheetContent(dontRemind, { dontRemind = it }, { onConfirm(dontRemind) }, onCancel)
    }
}

@Composable
fun ColumnScope.ConsentSheetContent(
    dontRemind: Boolean,
    onDontRemindChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    Text("Has everyone agreed?", style = type.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.ink)
    Spacer(Modifier.height(8.dp))
    Text(
        "Ask the people you're with before recording them. The rules depend on where you are.",
        style = type.bodyMedium,
        color = colors.muted,
    )
    Spacer(Modifier.height(20.dp))
    RecordButton("Yes, start recording", onConfirm, Modifier.fillMaxWidth().heightIn(min = 52.dp))
    Spacer(Modifier.height(8.dp))
    GloseTextButton("Cancel", onCancel, Modifier.align(Alignment.CenterHorizontally))
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.toggleable(dontRemind, role = Role.Switch, onValueChange = onDontRemindChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GloseSwitch(dontRemind, null)
        Text("Don't remind me again", style = type.bodySmall, color = colors.muted)
    }
}
