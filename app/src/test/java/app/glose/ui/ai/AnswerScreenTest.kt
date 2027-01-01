package app.glose.ui.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.glose.domain.ai.AiAnswerStatus
import app.glose.domain.ai.AiFailure
import app.glose.domain.ai.AnswerPosition
import app.glose.ui.theme.GloseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class AnswerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: AnswerUiState) =
        composeRule.setContent {
            GloseTheme {
                AnswerScreen(
                    state,
                    onBack = {},
                    onCopy = { calls += "copy:$it" },
                    onShare = { calls += "share:$it" },
                    onTryAgain = { calls += "retry" },
                    onCancel = { calls += "cancel" },
                    onDelete = { calls += "delete" },
                    onReplaceKey = { calls += "replace" },
                    onOpenAnswer = { calls += "open:$it" },
                )
            }
        }

    private val base =
        AnswerUiState(
            loading = false,
            recordingTitle = "Mortgage meeting",
            sourceLine = "Claude · Sonnet 5.5 · Learn · today 10:52",
            request = "the request",
        )

    @Test
    fun sendingCanBeCancelled() {
        show(base.copy(status = AiAnswerStatus.SENDING))
        composeRule.onNodeWithText("Asking Claude…").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(listOf("cancel"), calls)
    }

    @Test
    fun theAnswerCanBeCopiedAndShared() {
        show(base.copy(status = AiAnswerStatus.DONE, text = "LTV is loan-to-value."))
        composeRule.onNodeWithText("Mortgage meeting").assertIsDisplayed()
        composeRule.onNodeWithText("LTV is loan-to-value.").assertIsDisplayed()
        composeRule.onNodeWithText("Copy").performClick()
        composeRule.onNodeWithText("Share…").performClick()
        assertEquals(listOf("copy:LTV is loan-to-value.", "share:LTV is loan-to-value."), calls)
    }

    @Test
    fun aRejectedKeyExplainsAndNothingIsLost() {
        show(base.copy(status = AiAnswerStatus.FAILED, failure = AiFailure.BAD_KEY))
        composeRule.onNodeWithText("Claude didn't accept your key").assertIsDisplayed()
        composeRule.onNodeWithText("Nothing is lost: your recording, transcript and this request are all kept.").assertIsDisplayed()
        composeRule.onNodeWithText("Replace key").performClick()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.onNodeWithText("Copy the request instead").performClick()
        assertEquals(listOf("replace", "retry", "copy:the request"), calls)
    }

    @Test
    fun otherFailuresOfferNoKeyReplacement() {
        show(base.copy(status = AiAnswerStatus.FAILED, failure = AiFailure.NO_INTERNET))
        composeRule.onNodeWithText("Couldn't reach Claude").assertIsDisplayed()
        composeRule.onNodeWithText("Nothing is lost: your recording, transcript and this request are all kept.").assertIsDisplayed()
        composeRule.onNodeWithText("Replace key").assertDoesNotExist()
    }

    @Test
    fun markdownIsRenderedWithoutItsMarkers() {
        show(base.copy(status = AiAnswerStatus.DONE, text = "## Key terms\n- **LTV** is a ratio"))
        composeRule.onNodeWithText("Key terms").assertIsDisplayed()
        composeRule.onNodeWithText("LTV is a ratio").assertIsDisplayed()
        composeRule.onNodeWithText("Copy").performClick()
        assertEquals(listOf("copy:## Key terms\n- **LTV** is a ratio"), calls)
    }

    @Test
    fun thePagerMovesBetweenAnswers() {
        show(base.copy(status = AiAnswerStatus.DONE, text = "x", position = AnswerPosition(2, 2, 7, null)))
        composeRule.onNodeWithText("Answer 2 of 2").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Later answer").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Earlier answer").performClick()
        assertEquals(listOf("open:7"), calls)
    }

    @Test
    fun oneAnswerHasNoPager() {
        show(base.copy(status = AiAnswerStatus.DONE, text = "x"))
        composeRule.onNodeWithContentDescription("Earlier answer").assertDoesNotExist()
    }
}
