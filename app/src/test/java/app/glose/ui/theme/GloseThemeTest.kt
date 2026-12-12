package app.glose.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class GloseThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capturedColors(): GloseColors {
        lateinit var captured: GloseColors
        composeRule.setContent { GloseTheme { captured = GloseTheme.colors } }
        composeRule.waitForIdle()
        return captured
    }

    @Test
    @Config(qualifiers = "notnight")
    fun followsSystemLight() = assertEquals(LightGloseColors, capturedColors())

    @Test
    @Config(qualifiers = "night")
    fun followsSystemDark() = assertEquals(DarkGloseColors, capturedColors())

    @Test
    fun buttonsAreAtLeast48dpHigh() {
        composeRule.setContent {
            GloseTheme {
                Column {
                    PrimaryButton("A", onClick = {})
                    SecondaryButton("B", onClick = {})
                    GloseTextButton("C", onClick = {})
                    RecordButton("D", onClick = {})
                    ExtendedRecordButton(onClick = {})
                }
            }
        }
        listOf("A", "B", "C", "D", "Record").forEach {
            composeRule.onNodeWithText(it).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        }
    }

    @Test
    fun switchAndClickableChipHave48dpTouchTargets() {
        composeRule.setContent {
            GloseTheme {
                Column {
                    GloseSwitch(checked = false, onCheckedChange = {}, modifier = Modifier.testTag("switch"))
                    GloseChip("Learn", onClick = {}, modifier = Modifier.testTag("chip"))
                }
            }
        }
        val minPx = with(composeRule.density) { 48.dp.toPx() }
        listOf("switch", "chip").forEach { tag ->
            val touch = composeRule.onNodeWithTag(tag).fetchSemanticsNode().touchBoundsInRoot
            assertTrue("$tag touch height ${touch.height}px < $minPx", touch.height >= minPx - 0.5f)
            assertTrue("$tag touch width ${touch.width}px < $minPx", touch.width >= minPx - 0.5f)
        }
    }
}
