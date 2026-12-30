package app.glose.widget

import android.os.SystemClock
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.glose.domain.recording.WidgetModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val idle = WidgetModel.Idle("Last: Mortgage meeting · Ready")

    private fun capture(
        model: WidgetModel,
        size: WidgetSize,
        path: String,
    ) {
        val (w, h) = if (size == WidgetSize.WIDE) 358 to 80 else 160 to 160
        composeRule.setContent {
            Box(Modifier.background(Color(0xFF3A4566)).padding(16.dp)) {
                AndroidView(
                    modifier = Modifier.size(w.dp, h.dp),
                    factory = { ctx -> widgetViews(ctx, model, size).apply(ctx, FrameLayout(ctx)) },
                )
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    // Robolectric's elapsed clock stands still, so the timer reads 12:47 on every run.
    private fun recordingAt1247() = WidgetModel.Recording(SystemClock.elapsedRealtime() - 767_000)

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun wideLight() = capture(idle, WidgetSize.WIDE, "src/test/screenshots/widget_4x1_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun wideDark() = capture(idle, WidgetSize.WIDE, "src/test/screenshots/widget_4x1_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun wideRecording() = capture(recordingAt1247(), WidgetSize.WIDE, "src/test/screenshots/widget_4x1_recording.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun squareLight() = capture(idle, WidgetSize.SQUARE, "src/test/screenshots/widget_2x2_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun squareDark() = capture(idle, WidgetSize.SQUARE, "src/test/screenshots/widget_2x2_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun squareRecording() = capture(recordingAt1247(), WidgetSize.SQUARE, "src/test/screenshots/widget_2x2_recording.png")
}
