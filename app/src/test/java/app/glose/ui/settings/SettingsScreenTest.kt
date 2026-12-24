package app.glose.ui.settings

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.glose.domain.model.BuiltInMode
import app.glose.domain.model.Mode
import app.glose.ui.theme.GloseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var openedMode: Long? = null
    private var newMode = false
    private var people = false
    private var reminder: Boolean? = null

    private val state =
        SettingsUiState(
            modes =
                listOf(
                    Mode(1, "Learn", "", BuiltInMode.LEARN, isDefault = true, sortOrder = 0),
                    Mode(2, "Meeting", "", BuiltInMode.MEETING, isDefault = false, sortOrder = 1),
                ),
        )

    private fun show() =
        composeRule.setContent {
            GloseTheme {
                SettingsScreen(
                    state = state,
                    onOpenMode = { openedMode = it },
                    onNewMode = { newMode = true },
                    onOpenModel = {},
                    onOpenWords = {},
                    onConsentReminderChange = { reminder = it },
                    onOpenOneTap = {},
                    onOpenPeople = { people = true },
                )
            }
        }

    @Test
    fun tappingAModeOpensIt() {
        show()
        composeRule.onNodeWithText("Meeting").performClick()
        assertEquals(2L, openedMode)
    }

    @Test
    fun newModeCallsBack() {
        show()
        composeRule.onNodeWithText("+ New mode").performScrollTo().performClick()
        assertTrue(newMode)
    }

    @Test
    fun peopleRowCallsBack() {
        show()
        composeRule.onNodeWithText("People and voices").performScrollTo().performClick()
        assertTrue(people)
    }

    @Test
    fun consentRowIsASwitchAndToggles() {
        show()
        val row = composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        row.performScrollTo().performClick()
        assertEquals(false, reminder)
    }

    @Test
    fun defaultShownOnDefaultModeOnly() {
        show()
        composeRule.onAllNodesWithText("Default").assertCountEquals(1)
    }
}
