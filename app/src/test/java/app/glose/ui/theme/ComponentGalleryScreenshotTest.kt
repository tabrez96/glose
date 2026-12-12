package app.glose.ui.theme

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComponentGalleryScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w390dp-h1400dp-xhdpi")
    fun galleryLight() {
        composeRule.setContent { GloseTheme { ComponentGallery() } }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/component_gallery_light.png")
    }

    @Test
    @Config(qualifiers = "w390dp-h1400dp-night-xhdpi")
    fun galleryDark() {
        composeRule.setContent { GloseTheme { ComponentGallery() } }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/component_gallery_dark.png")
    }
}
