package app.glose.ui.transcript

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    private fun show(state: SendToAiState) =
        composeRule.setContent {
            GloseTheme { SheetSurface { SendToAiSheetContent(state, { picked += it }, { copied += it }, { shared += it }) } }
        }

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
}
