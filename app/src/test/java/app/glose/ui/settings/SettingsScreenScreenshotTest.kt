package app.glose.ui.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.glose.domain.model.BuiltInMode
import app.glose.domain.model.Mode
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import app.glose.ui.theme.GloseTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val mib = 1024L * 1024L
    private val main =
        SettingsUiState(
            modes =
                listOf(
                    Mode(1, "Learn", "", BuiltInMode.LEARN, isDefault = true, sortOrder = 0),
                    Mode(2, "Meeting", "", BuiltInMode.MEETING, isDefault = false, sortOrder = 1),
                    Mode(3, "Plain English", "", null, isDefault = false, sortOrder = 2),
                ),
            speechModelStatus = ModelStatus.Ready,
            globalVocabulary = "LTV, Kubernetes, physio",
        )
    private val downloading =
        main.copy(pendingModel = SpeechModel.SMALL, pendingStatus = ModelStatus.Downloading(61 * mib, 466 * mib))

    private fun capture(
        state: SettingsUiState,
        path: String,
    ) {
        composeRule.setContent {
            GloseTheme { SettingsScreen(state, {}, {}, {}, {}, {}, {}, {}) }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun mainLight() = capture(main, "src/test/screenshots/settings_main_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun mainDark() = capture(main, "src/test/screenshots/settings_main_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun downloadingLight() = capture(downloading, "src/test/screenshots/settings_downloading_light.png")
}
