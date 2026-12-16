package app.glose.ui.welcome

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.glose.domain.model.ModelStatus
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
class WelcomeScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val mib = 1024L * 1024L
    private val consent = WelcomeUiState()
    private val micDenied = WelcomeUiState(step = WelcomeStep.MIC_DENIED)
    private val model =
        WelcomeUiState(step = WelcomeStep.MODEL, modelStatus = ModelStatus.Downloading(61 * mib, 142 * mib))
    private val modelFailed = WelcomeUiState(step = WelcomeStep.MODEL, modelStatus = ModelStatus.Failed)

    private fun capture(
        state: WelcomeUiState,
        path: String,
    ) {
        composeRule.setContent {
            GloseTheme { WelcomeScreen(state, {}, {}, {}, {}, {}, {}, {}, {}) }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun consentLight() = capture(consent, "src/test/screenshots/welcome_consent_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun consentDark() = capture(consent, "src/test/screenshots/welcome_consent_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun micDeniedLight() = capture(micDenied, "src/test/screenshots/welcome_micdenied_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun micDeniedDark() = capture(micDenied, "src/test/screenshots/welcome_micdenied_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun modelLight() = capture(model, "src/test/screenshots/welcome_model_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun modelDark() = capture(model, "src/test/screenshots/welcome_model_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun modelFailedLight() = capture(modelFailed, "src/test/screenshots/welcome_modelfailed_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun modelFailedDark() = capture(modelFailed, "src/test/screenshots/welcome_modelfailed_dark.png")
}
