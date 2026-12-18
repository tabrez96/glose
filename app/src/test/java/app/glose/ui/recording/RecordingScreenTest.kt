package app.glose.ui.recording

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.glose.domain.recording.PauseReason
import app.glose.ui.theme.GloseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RecordingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var stopped = false
    private var picked: ModeChoice? = null

    private val state =
        RecordingUiState(
            loading = false,
            elapsedMs = 4_000,
            modes = listOf(ModeChoice(1, "Learn"), ModeChoice(2, "Meeting")),
            selectedModeId = 1,
        )

    private fun show(state: RecordingUiState = this.state) =
        composeRule.setContent {
            GloseTheme {
                RecordingScreen(state, "", "", {}, {}, { picked = it }, {}, { stopped = true }, {})
            }
        }

    @Test
    fun statusIsLiveRegionAndTimerIsNot() {
        show()
        composeRule
            .onNodeWithTag("status")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
            .assertContentDescriptionEquals("Recording")
        composeRule.onNodeWithTag("timer").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun interruptedAnnouncesPhoneCall() {
        show(state.copy(paused = true, pauseReason = PauseReason.CALL))
        composeRule.onNodeWithTag("status").assertContentDescriptionEquals("Paused for a phone call")
        composeRule.onNodeWithText("Everything up to 00:04 is saved. Resume when you're back in the conversation.").assertExists()
    }

    @Test
    fun stopButtonCallsOnStop() {
        show()
        composeRule.onNodeWithText("Stop and save").performClick()
        assertTrue(stopped)
    }

    @Test
    fun modeChipCallsOnModeSelected() {
        show()
        composeRule.onNodeWithText("Meeting").performScrollTo().performClick()
        assertEquals(ModeChoice(2, "Meeting"), picked)
    }
}
