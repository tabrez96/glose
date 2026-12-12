package app.glose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import app.glose.ui.GloseApp
import app.glose.ui.recordings.RecordingsRoute
import app.glose.ui.recordings.RecordingsViewModel
import app.glose.ui.theme.GloseTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val recordingsViewModel: RecordingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GloseTheme {
                GloseApp(
                    recordings = { onOpen, onRecord -> RecordingsRoute(recordingsViewModel, onOpen, onRecord) },
                )
            }
        }
    }
}
