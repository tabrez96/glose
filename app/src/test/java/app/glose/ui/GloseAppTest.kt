package app.glose.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.glose.ui.theme.GloseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GloseAppTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show() =
        composeRule.setContent {
            GloseTheme {
                GloseApp(
                    recordings = { onOpen, onRecord ->
                        Column {
                            Text("recordings slot")
                            TextButton(onClick = onRecord) { Text("go record") }
                            TextButton(onClick = { onOpen(5) }) { Text("go open") }
                        }
                    },
                )
            }
        }

    @Test
    fun bottomNavigationSwitchesTabs() {
        show()
        composeRule.onNodeWithText("People").performClick()
        composeRule.onNodeWithTag("screen:People").assertExists()
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithTag("screen:Settings").assertExists()
        composeRule.onNodeWithText("Recordings").performClick()
        composeRule.onNodeWithText("recordings slot").assertExists()
    }

    @Test
    fun recordOpensRecordingRouteWithoutBottomBar() {
        show()
        composeRule.onNodeWithText("go record").performClick()
        composeRule.onNodeWithTag("screen:Recording").assertExists()
        composeRule.onNodeWithText("People").assertDoesNotExist()
    }

    @Test
    fun cardOpensTranscript() {
        show()
        composeRule.onNodeWithText("go open").performClick()
        composeRule.onNodeWithTag("screen:Transcript").assertExists()
    }
}
