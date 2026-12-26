package app.glose.ui.modes

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.input.TextFieldValue
import app.glose.domain.model.BuiltInMode
import app.glose.domain.prompt.BuiltInTemplates
import app.glose.domain.prompt.TRANSCRIPT_TAG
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
class ModeEditorScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val learn =
        ModeEditorUiState(
            loading = false,
            modeId = 1,
            builtIn = BuiltInMode.LEARN,
            name = "Learn",
            instructions = TextFieldValue(BuiltInTemplates.LEARN),
            isDefault = true,
            useForNewRecordings = true,
        )

    private fun capture(
        state: ModeEditorUiState,
        path: String,
    ) {
        composeRule.setContent {
            GloseTheme { ModeEditorScreen(state, {}, {}, {}, {}, {}, {}, {}, {}) }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun editLight() = capture(learn, "src/test/screenshots/mode_editor_edit_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun editDark() = capture(learn, "src/test/screenshots/mode_editor_edit_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun errorLight() =
        capture(
            learn.copy(
                instructions = TextFieldValue(BuiltInTemplates.LEARN.replace(TRANSCRIPT_TAG, "")),
                showTranscriptError = true,
            ),
            "src/test/screenshots/mode_editor_error_light.png",
        )

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun newModeLight() =
        capture(
            ModeEditorUiState(loading = false, instructions = TextFieldValue(BuiltInTemplates.NEW_MODE)),
            "src/test/screenshots/mode_editor_new_light.png",
        )

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun customLight() =
        capture(
            ModeEditorUiState(
                loading = false,
                modeId = 3,
                name = "Plain English",
                instructions = TextFieldValue(BuiltInTemplates.NEW_MODE),
            ),
            "src/test/screenshots/mode_editor_custom_light.png",
        )
}
