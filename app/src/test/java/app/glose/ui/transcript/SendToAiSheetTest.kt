package app.glose.ui.transcript

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.glose.data.ai.ProviderConfig
import app.glose.domain.ai.AiProvider
import app.glose.ui.recording.ModeChoice
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.SheetSurface
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class SendToAiSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val preview = "Context: {{context}}\nSecond line\n00:01 Hello"
    private val ready =
        SendToAiState(listOf(ModeChoice(1, "Learn"), ModeChoice(2, "Meeting")), 1, preview, "48 min transcript · 3 words")
    private val picked = mutableListOf<Long>()
    private val copied = mutableListOf<String>()
    private val shared = mutableListOf<String>()

    private val sent = mutableListOf<AiProvider>()
    private var openedKeys = 0

    private fun show(state: SendToAiState) =
        composeRule.setContent {
            GloseTheme {
                SheetSurface {
                    SendToAiSheetContent(state, { picked += it }, { copied += it }, { shared += it }, { sent += it }, { openedKeys++ })
                }
            }
        }

    private fun withClaude(confirmed: Boolean) =
        ready.copy(
            providers =
                listOf(
                    ProviderConfig(AiProvider.CLAUDE, "sk-ant-••••••••Q7xk", AiProvider.CLAUDE.defaultModel, confirmed),
                    ProviderConfig(AiProvider.OPENAI, null, AiProvider.OPENAI.defaultModel, false),
                ),
        )

    @Test
    fun chipSelectsMode() {
        show(ready)
        composeRule.onNodeWithText("Meeting").performClick()
        assertEquals(listOf(2L), picked)
    }

    @Test
    fun selectedChipExposesSemantics() {
        show(ready)
        composeRule.onNodeWithText("Learn").assertIsSelected()
        composeRule.onNodeWithText("Meeting").assertIsNotSelected()
    }

    @Test
    fun copyPassesExactPreview() {
        show(ready)
        composeRule.onNodeWithText("Copy").performClick()
        assertEquals(listOf(preview), copied)
    }

    @Test
    fun sharePassesExactPreview() {
        show(ready)
        composeRule.onNodeWithText("Share…").performClick()
        assertEquals(listOf(preview), shared)
    }

    @Test
    fun buttonsDisabledWhenPreviewEmpty() {
        show(SendToAiState())
        composeRule.onNodeWithText("Copy").assertIsNotEnabled()
        composeRule.onNodeWithText("Share…").assertIsNotEnabled()
    }

    @Test
    fun withoutAKeyThereIsNoSendButAndALinkToAddOne() {
        show(ready)
        composeRule.onNodeWithText("✦ Send to Claude").assertDoesNotExist()
        composeRule.onNodeWithText("Send directly with your own API key ›").performClick()
        assertEquals(1, openedKeys)
    }

    @Test
    fun firstSendAsksBeforeAnythingLeavesThePhone() {
        show(withClaude(confirmed = false))
        composeRule.onNodeWithText("Send with Claude · Sonnet 5.5").assertIsDisplayed()
        composeRule.onNodeWithText("✦ Send to Claude").performClick()
        composeRule.onNodeWithText("Send this to Anthropic?").assertIsDisplayed()
        assertEquals(emptyList<AiProvider>(), sent)
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(emptyList<AiProvider>(), sent)
        composeRule.onNodeWithText("✦ Send to Claude").performClick()
        composeRule.onNodeWithText("Send").performClick()
        assertEquals(listOf(AiProvider.CLAUDE), sent)
    }

    @Test
    fun aConfirmedProviderSendsOnTap() {
        show(withClaude(confirmed = true))
        composeRule.onNodeWithText("✦ Send to Claude").performClick()
        assertEquals(listOf(AiProvider.CLAUDE), sent)
        composeRule.onNodeWithText("Send this to Anthropic?").assertDoesNotExist()
        composeRule.onNodeWithText("Change ›").performClick()
        assertEquals(1, openedKeys)
    }
}
