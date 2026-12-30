package app.glose.widget

import android.view.View
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import app.glose.MainActivity
import app.glose.R
import app.glose.domain.recording.WidgetModel
import app.glose.recording.RecordLauncherActivity
import app.glose.recording.RecordingService
import app.glose.recording.openRecordingPendingIntent
import app.glose.recording.servicePendingIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class WidgetViewsTest {
    private val app = RuntimeEnvironment.getApplication()
    private val idle = WidgetModel.Idle("Last: Mortgage meeting · Ready")
    private val recording = WidgetModel.Recording(1_000)
    private val paused = WidgetModel.Paused(767_000)

    private fun inflate(
        model: WidgetModel,
        size: WidgetSize,
    ): View = widgetViews(app, model, size).apply(app, FrameLayout(app))

    private fun View.id(id: Int): View = findViewById(id)

    @Test
    fun idleWideShowsTitleSubtitleAndRecordButton() {
        val view = inflate(idle, WidgetSize.WIDE)
        assertEquals(View.VISIBLE, view.id(R.id.widget_title).visibility)
        assertEquals("Glose", (view.id(R.id.widget_title) as TextView).text.toString())
        assertEquals(View.GONE, view.id(R.id.widget_timer).visibility)
        assertEquals(idle.subtitle, (view.id(R.id.widget_subtitle) as TextView).text.toString())
        assertEquals("Record", view.id(R.id.widget_button).contentDescription)
    }

    @Test
    fun recordingWideShowsTimerAndStopButton() {
        val view = inflate(recording, WidgetSize.WIDE)
        assertEquals(View.GONE, view.id(R.id.widget_title).visibility)
        assertEquals(View.VISIBLE, view.id(R.id.widget_timer).visibility)
        assertEquals("Recording · %s", (view.id(R.id.widget_timer) as Chronometer).format)
        assertEquals("Tap to open · square to stop", (view.id(R.id.widget_subtitle) as TextView).text.toString())
        assertEquals("Stop and save", view.id(R.id.widget_button).contentDescription)
    }

    @Test
    fun pausedWideShowsPausedLabel() {
        val view = inflate(paused, WidgetSize.WIDE)
        assertEquals(View.VISIBLE, view.id(R.id.widget_title).visibility)
        assertEquals("Paused · 12:47", (view.id(R.id.widget_title) as TextView).text.toString())
        assertEquals(View.GONE, view.id(R.id.widget_timer).visibility)
        assertEquals("Stop and save", view.id(R.id.widget_button).contentDescription)
    }

    @Test
    fun idleSquareShowsRecordLabel() {
        val view = inflate(idle, WidgetSize.SQUARE)
        assertEquals("Record", (view.id(R.id.widget_title) as TextView).text.toString())
        assertEquals(View.GONE, view.id(R.id.widget_timer).visibility)
        assertEquals("Record", view.id(R.id.widget_button).contentDescription)
    }

    @Test
    fun recordingSquareShowsTimerAndStop() {
        val view = inflate(recording, WidgetSize.SQUARE)
        assertEquals(View.GONE, view.id(R.id.widget_title).visibility)
        assertEquals(View.VISIBLE, view.id(R.id.widget_timer).visibility)
        assertEquals("%s", (view.id(R.id.widget_timer) as Chronometer).format)
        assertEquals("Stop and save", view.id(R.id.widget_button).contentDescription)
        val pausedView = inflate(paused, WidgetSize.SQUARE)
        assertEquals("Paused · 12:47", (pausedView.id(R.id.widget_title) as TextView).text.toString())
        assertEquals(View.GONE, pausedView.id(R.id.widget_timer).visibility)
    }

    @Test
    fun pendingIntentTargets() {
        val open = shadowOf(openRecordingPendingIntent(app)).savedIntent
        assertTrue(open.getBooleanExtra(MainActivity.EXTRA_OPEN_RECORDING, false))
        val stop = shadowOf(servicePendingIntent(app, RecordingService.ACTION_STOP)).savedIntent
        assertEquals(RecordingService::class.java.name, stop.component!!.className)
        assertEquals(RecordingService.ACTION_STOP, stop.action)
    }

    @Test
    fun clicksRecordAndStop() {
        for (size in WidgetSize.entries) {
            inflate(idle, size).id(R.id.widget_button).performClick()
            assertEquals(
                RecordLauncherActivity::class.java.name,
                shadowOf(app).nextStartedActivity.component!!.className,
            )
            inflate(recording, size).id(R.id.widget_button).performClick()
            assertEquals(RecordingService.ACTION_STOP, shadowOf(app).nextStartedService.action)
        }
    }
}
