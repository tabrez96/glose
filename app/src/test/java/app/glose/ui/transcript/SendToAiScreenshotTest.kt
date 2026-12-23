package app.glose.ui.transcript

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.glose.ui.recording.ModeChoice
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
class SendToAiScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val transcript =
        TranscriptUiState(
            loading = false,
            title = "Mortgage meeting",
            meta = "Today 10:15 · 48 min",
            modeName = "Learn",
            status = TranscriptStatus.READY,
            words = listOf("LTV", "tracker", "ERC"),
            segments =
                listOf(
                    SegmentRow(1, 41_000, 52_000, "00:41", "So the LTV on this one would be about seventy-five percent.", false),
                    SegmentRow(2, 52_000, 55_000, "00:52", "And that is what sets the rate band?", false),
                    SegmentRow(3, 55_000, 74_000, "00:55", "Yes. A tracker has no ERC after the second year.", false),
                ),
            durationMs = 2_883_000,
            modes = listOf(ModeChoice(1, "Learn"), ModeChoice(2, "Meeting")),
            selectedModeId = 1,
        )

    private val sheet =
        SendToAiState(
            modes = listOf(ModeChoice(1, "Learn"), ModeChoice(2, "Meeting"), ModeChoice(3, "Plain English")),
            selectedModeId = 1,
            preview =
                """
                You are a patient teacher. Context: Mortgage meeting
                Speakers: Speakers not identified.

                From the transcript below:
                1. List the key terms and jargon.
                2. Explain each one simply, with an everyday example.
                3. Give the background I need to follow the conversation.
                4. Suggest what to learn next.
                Some words may be misheard: say which you think they were and flag them.

                00:41 So the LTV on this one would be about seventy-five percent.
                00:52 And that is what sets the rate band?
                """.trimIndent(),
            length = "48 min transcript · about 9,400 words",
        )

    private fun captureSheet(path: String) {
        composeRule.setContent {
            GloseTheme {
                Box(Modifier.fillMaxSize()) {
                    TranscriptScreen(transcript, {}, {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {}, {})
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
                    SheetSurface(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                        SendToAiSheetContent(sheet, {}, {}, {})
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    private fun captureCopied(path: String) {
        composeRule.setContent {
            GloseTheme {
                val host = remember { SnackbarHostState() }
                LaunchedEffect(Unit) { host.showSnackbar(COPIED_MESSAGE, duration = SnackbarDuration.Indefinite) }
                TranscriptScreen(transcript, {}, {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {}, {}, snackbarHostState = host)
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(path)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun readyLight() = captureSheet("src/test/screenshots/send_to_ai_ready_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun readyDark() = captureSheet("src/test/screenshots/send_to_ai_ready_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun copiedLight() = captureCopied("src/test/screenshots/send_to_ai_copied_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun copiedDark() = captureCopied("src/test/screenshots/send_to_ai_copied_dark.png")
}
