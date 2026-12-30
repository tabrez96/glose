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
class NothingWidgetScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(
        recording: Boolean,
        backdrop: Color,
        path: String,
        sizeDp: Int = 160,
    ) {
        val now = SystemClock.elapsedRealtime()
        // Robolectric's elapsed clock stands still, so the timer reads 12:47 on every run.
        val model = if (recording) WidgetModel.Recording(now - 767_000) else WidgetModel.Idle("Ready")
        composeRule.setContent {
            Box(Modifier.background(backdrop).padding(16.dp)) {
                AndroidView(
                    modifier = Modifier.size(sizeDp.dp, sizeDp.dp),
                    factory = { ctx -> nothingWidgetViews(ctx, model, now).apply(ctx, FrameLayout(ctx)) },
                )
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    private val light = Color(0xFFF0F0F0)
    private val dark = Color(0xFF000000)

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun readyLight() = capture(false, light, "src/test/screenshots/widget_nothing_ready_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun readyDark() = capture(false, dark, "src/test/screenshots/widget_nothing_ready_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun recordingLight() = capture(true, light, "src/test/screenshots/widget_nothing_recording_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun recordingDark() = capture(true, dark, "src/test/screenshots/widget_nothing_recording_dark.png")

    // The picker's smallest size (minWidth/minHeight 110dp): the ring and the timer must not clip.
    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun readyDarkMinSize() = capture(false, dark, "src/test/screenshots/widget_nothing_ready_dark_110.png", 110)

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun recordingDarkMinSize() = capture(true, dark, "src/test/screenshots/widget_nothing_recording_dark_110.png", 110)
}
