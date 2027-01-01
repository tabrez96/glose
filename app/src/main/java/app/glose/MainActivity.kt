package app.glose

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import app.glose.data.SettingsRepository
import app.glose.ui.GloseApp
import app.glose.ui.Routes
import app.glose.ui.ai.AnswerRoute
import app.glose.ui.ai.AnswerViewModel
import app.glose.ui.ai.ApiKeysRoute
import app.glose.ui.ai.ApiKeysViewModel
import app.glose.ui.modes.ModeEditorRoute
import app.glose.ui.modes.ModeEditorViewModel
import app.glose.ui.recording.RecordStartHost
import app.glose.ui.recording.RecordStartViewModel
import app.glose.ui.recording.RecordingRoute
import app.glose.ui.recording.RecordingViewModel
import app.glose.ui.recordings.RecordingsRoute
import app.glose.ui.recordings.RecordingsViewModel
import app.glose.ui.settings.SettingsRoute
import app.glose.ui.settings.SettingsViewModel
import app.glose.ui.startDestination
import app.glose.ui.theme.GloseTheme
import app.glose.ui.transcript.TranscriptRoute
import app.glose.ui.transcript.TranscriptViewModel
import app.glose.ui.welcome.WelcomeRoute
import app.glose.ui.welcome.WelcomeViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    private val recordingsViewModel: RecordingsViewModel by viewModels()
    private val welcomeViewModel: WelcomeViewModel by viewModels()
    private val recordStartViewModel: RecordStartViewModel by viewModels()
    private val recordingViewModel: RecordingViewModel by viewModels()
    private val transcriptViewModel: TranscriptViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val modeEditorViewModel: ModeEditorViewModel by viewModels()
    private val apiKeysViewModel: ApiKeysViewModel by viewModels()
    private val answerViewModel: AnswerViewModel by viewModels()
    private val openRecording = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openRecording.value = intent.getBooleanExtra(EXTRA_OPEN_RECORDING, false)
        setContent {
            val navController = rememberNavController()
            GloseTheme {
                // Read once, so the start destination never changes under the NavHost.
                val onboardingDone by produceState<Boolean?>(null) {
                    value = settingsRepository.settings.first().onboardingDone
                }
                val done = onboardingDone
                if (done == null) {
                    Box(Modifier.fillMaxSize().background(GloseTheme.colors.paper))
                } else {
                    // Live value, so the notification works right after first-run onboarding too.
                    val onboardingNow by remember {
                        settingsRepository.settings.map { it.onboardingDone }
                    }.collectAsState(done)
                    if (onboardingNow) {
                        LaunchedEffect(navController) {
                            openRecording.collect { open ->
                                if (open) {
                                    navController.navigate(Routes.RECORDING) { launchSingleTop = true }
                                    openRecording.value = false
                                }
                            }
                        }
                    }
                    GloseApp(
                        recordings = { onOpen, onOpenRecording, onMicDenied, onNameSpeakers ->
                            RecordStartHost(recordStartViewModel, onOpenRecording, onMicDenied) { onRecord ->
                                RecordingsRoute(recordingsViewModel, onOpen, onRecord, onOpenRecording, onNameSpeakers)
                            }
                        },
                        recording = { onClose -> RecordingRoute(recordingViewModel, onClose) },
                        welcome = { onDone -> WelcomeRoute(welcomeViewModel, onDone) },
                        transcript = { id, onBack, onNameSpeakers, onOpenAnswer, onOpenApiKeys ->
                            TranscriptRoute(transcriptViewModel, id, onBack, onNameSpeakers, onOpenAnswer, onOpenApiKeys)
                        },
                        settings = { onMode, onNew, onPeople, onApiKeys ->
                            SettingsRoute(settingsViewModel, onMode, onNew, onPeople, onApiKeys)
                        },
                        modeEditor = { id, onBack -> ModeEditorRoute(modeEditorViewModel, id, onBack) },
                        apiKeys = { onBack -> ApiKeysRoute(apiKeysViewModel, onBack) },
                        answer = { id, onBack, onApiKeys -> AnswerRoute(answerViewModel, id, onBack, onApiKeys) },
                        startDestination = startDestination(done),
                        navController = navController,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_RECORDING, false)) openRecording.value = true
    }

    companion object {
        const val EXTRA_OPEN_RECORDING = "app.glose.OPEN_RECORDING"
    }
}
