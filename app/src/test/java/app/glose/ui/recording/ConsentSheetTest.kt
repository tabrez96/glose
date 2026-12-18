package app.glose.ui.recording

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.SheetSurface
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConsentSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private var dontRemind: Boolean? = null

    private fun show() =
        composeRule.setContent {
            GloseTheme {
                SheetSurface { ConsentSheetContent(false, { dontRemind = it }, { calls += "confirm" }, { calls += "cancel" }) }
            }
        }

    @Test
    fun cancelCallsOnCancel() {
        show()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(listOf("cancel"), calls)
    }

    @Test
    fun confirmCallsOnConfirm() {
        show()
        composeRule.onNodeWithText("Yes, start recording").performClick()
        assertEquals(listOf("confirm"), calls)
    }

    @Test
    fun dontRemindToggleReports() {
        show()
        composeRule.onNodeWithText("Don't remind me again").performClick()
        assertEquals(true, dontRemind)
    }
}
