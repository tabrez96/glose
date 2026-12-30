package app.glose.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import app.glose.ui.theme.GloseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GloseAppTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        start: String = Routes.RECORDINGS,
        navController: NavHostController? = null,
    ) = composeRule.setContent {
        val nav = navController ?: rememberNavController()
        GloseTheme {
            GloseApp(
                recordings = { onOpen, onRecord, _, onNameSpeakers ->
                    Column {
                        Text("recordings slot")
                        TextButton(onClick = onRecord) { Text("go record") }
                        TextButton(onClick = { onOpen(5) }) { Text("go open") }
                        TextButton(onClick = { onNameSpeakers(5) }) { Text("go name") }
                    }
                },
                welcome = { onDone -> TextButton(onClick = onDone) { Text("finish welcome") } },
                startDestination = start,
                navController = nav,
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

    @Test
    fun nameSpeakersOpensS08() {
        show()
        composeRule.onNodeWithText("go name").performClick()
        composeRule.onNodeWithTag("screen:Name speakers").assertExists()
    }

    @Test
    fun startDestinationDependsOnOnboarding() {
        assertEquals(Routes.WELCOME, startDestination(false))
        assertEquals(Routes.RECORDINGS, startDestination(true))
    }

    @Test
    fun welcomeDoneOpensRecordingsAndBackDoesNotReturn() {
        lateinit var nav: NavHostController
        composeRule.setContent {
            nav = rememberNavController()
            GloseTheme {
                GloseApp(
                    recordings = { _, _, _, _ -> Text("recordings slot") },
                    welcome = { onDone -> TextButton(onClick = onDone) { Text("finish welcome") } },
                    startDestination = Routes.WELCOME,
                    navController = nav,
                )
            }
        }
        composeRule.onNodeWithText("finish welcome").performClick()
        composeRule.onNodeWithText("recordings slot").assertExists()
        assertNull(nav.previousBackStackEntry)
    }

    @Test
    fun welcomeHasNoBottomBar() {
        show(start = Routes.WELCOME)
        composeRule.onNodeWithText("finish welcome").assertExists()
        composeRule.onNodeWithText("People").assertDoesNotExist()
    }
}
