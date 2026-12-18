package app.glose.ui.recording

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.glose.domain.recording.PauseReason
import app.glose.ui.recordings.RecordingsScreen
import app.glose.ui.recordings.RecordingsUiState
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.SheetSurface
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecordingScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val main =
        RecordingUiState(
            loading = false,
            elapsedMs = 767_000,
            levels = List(24) { i -> listOf(0.3f, 0.6f, 0.9f, 0.5f)[i % 4] },
            modes = listOf(ModeChoice(1, "Learn"), ModeChoice(2, "Meeting"), ModeChoice(3, "Plain English")),
            selectedModeId = 1,
        )

    private fun capture(
        state: RecordingUiState,
        path: String,
    ) {
        composeRule.setContent {
            GloseTheme {
                RecordingScreen(
                    state,
                    "First meeting with mortgage adviser, remortgaging our flat",
                    "LTV, ERC, tracker, Priya Nair",
                    {},
                    {},
                    {},
                    {},
                    {},
                    {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun mainLight() = capture(main, "src/test/screenshots/recording_main_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun mainDark() = capture(main, "src/test/screenshots/recording_main_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun pausedLight() = capture(main.copy(paused = true, pauseReason = PauseReason.USER), "src/test/screenshots/recording_paused_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun interruptedLight() =
        capture(main.copy(paused = true, pauseReason = PauseReason.CALL), "src/test/screenshots/recording_interrupted_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun consentLight() {
        composeRule.setContent {
            GloseTheme {
                Box(Modifier.fillMaxSize()) {
                    RecordingsScreen(RecordingsUiState(loading = false), {}, {}, {}, {})
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
                    SheetSurface(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                        ConsentSheetContent(false, {}, {}, {})
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/recording_consent_light.png")
    }
}
