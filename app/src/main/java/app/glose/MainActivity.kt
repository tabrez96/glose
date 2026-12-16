package app.glose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import app.glose.data.SettingsRepository
import app.glose.ui.GloseApp
import app.glose.ui.recordings.RecordingsRoute
import app.glose.ui.recordings.RecordingsViewModel
import app.glose.ui.startDestination
import app.glose.ui.theme.GloseTheme
import app.glose.ui.welcome.WelcomeRoute
import app.glose.ui.welcome.WelcomeViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    private val recordingsViewModel: RecordingsViewModel by viewModels()
    private val welcomeViewModel: WelcomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GloseTheme {
                // Read once, so the start destination never changes under the NavHost.
                val onboardingDone by produceState<Boolean?>(null) {
                    value = settingsRepository.settings.first().onboardingDone
                }
                val done = onboardingDone
                if (done == null) {
                    Box(Modifier.fillMaxSize().background(GloseTheme.colors.paper))
                } else {
                    GloseApp(
                        recordings = { onOpen, onRecord -> RecordingsRoute(recordingsViewModel, onOpen, onRecord) },
                        welcome = { onDone -> WelcomeRoute(welcomeViewModel, onDone) },
                        startDestination = startDestination(done),
                    )
                }
            }
        }
    }
}
