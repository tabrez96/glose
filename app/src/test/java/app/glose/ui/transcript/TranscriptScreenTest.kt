package app.glose.ui.transcript

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import app.glose.ui.recording.ModeChoice
import app.glose.ui.theme.GloseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TranscriptScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val segments =
        listOf(
            SegmentRow(1, 41_000, 52_000, "00:41", "The LTV is eighty percent.", false),
            SegmentRow(2, 52_000, 55_000, "00:52", "Sounds good.", true),
        )
    private val ready =
        TranscriptUiState(
            loading = false,
            title = "Mortgage meeting",
            meta = "Today 10:15 · 48 min",
            modeName = "Learn",
            status = TranscriptStatus.READY,
            words = listOf("LTV"),
            segments = segments,
            durationMs = 2_883_000,
            modes = listOf(ModeChoice(1, "Learn")),
            selectedModeId = 1,
        )

    private var tapped: SegmentRow? = null
    private var edited: Pair<SegmentRow, String>? = null
    private var tryAgain = 0

    private fun show(state: TranscriptUiState = ready) =
        composeRule.setContent {
            GloseTheme {
                TranscriptScreen(
                    state = state,
                    onBack = {},
                    onSegmentTap = { tapped = it },
                    onPlayPause = {},
                    onEditText = { row, text -> edited = row to text },
                    onSaveDetails = { _, _, _ -> },
                    onTryAgain = { tryAgain++ },
                    onExport = {},
                    onDelete = {},
                    onSendToAi = {},
                )
            }
        }

    @Test
    fun tapCallsSegmentTap() {
        show()
        composeRule.onNodeWithText("Sounds good.").performClick()
        assertEquals(2L, tapped?.id)
    }

    @Test
    fun longPressThenEditTextSaves() {
        show()
        composeRule.onNodeWithText("Sounds good.").performTouchInput { longClick() }
        composeRule.onNodeWithText("Edit text").performClick()
        composeRule
            .onNode(hasText("Sounds good.") and hasSetTextAction())
            .performTextReplacement("Sounds great.")
        composeRule.onNodeWithText("Save").performClick()
        assertEquals(2L to "Sounds great.", edited?.let { it.first.id to it.second })
    }

    @Test
    fun editTextIsATalkBackAction() {
        show()
        val node = composeRule.onNodeWithText("Sounds good.").fetchSemanticsNode()
        val actions = node.config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertTrue(actions.any { it.label == "Edit text" })
        assertEquals(null, node.config.getOrNull(SemanticsProperties.Disabled))
    }

    @Test
    fun sendToAiDisabledWhileTranscribing() {
        show(ready.copy(status = TranscriptStatus.TRANSCRIBING, progress = 38, timeLeft = "About 7 minutes left."))
        composeRule.onNodeWithText("Send to AI (after transcription)", substring = true).assertIsNotEnabled()
    }

    @Test
    fun sendToAiEnabledWhenReady() {
        show()
        composeRule.onNodeWithText("Send to AI", substring = true).assertIsEnabled()
    }

    @Test
    fun tryAgainShownWhenFailed() {
        show(ready.copy(status = TranscriptStatus.FAILED, failureMessage = failureMessage(null)))
        composeRule.onNodeWithText("Couldn't finish the transcript").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        assertEquals(1, tryAgain)
    }

    @Test
    fun editedLabelShown() {
        show()
        composeRule.onNodeWithText("Edited").assertIsDisplayed()
    }
}
