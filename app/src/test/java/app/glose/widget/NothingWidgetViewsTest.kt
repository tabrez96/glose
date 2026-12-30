package app.glose.widget

import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import app.glose.MainActivity
import app.glose.R
import app.glose.domain.recording.WidgetModel
import app.glose.recording.RecordLauncherActivity
import app.glose.recording.RecordingService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class NothingWidgetViewsTest {
    private val app = RuntimeEnvironment.getApplication()
    private val idle = WidgetModel.Idle("Ready")

    private fun inflate(
        model: WidgetModel,
        nowMs: Long = 0,
    ): View = nothingWidgetViews(app, model, nowMs).apply(app, FrameLayout(app))

    private fun View.id(id: Int): View = findViewById(id)

    @Test
    fun readyShowsReadyLabelAndRecordButton() {
        val view = inflate(idle)
        assertEquals("READY", (view.id(R.id.nothing_ready_label) as TextView).text.toString())
        assertEquals("Record", view.id(R.id.nothing_button).contentDescription)
        assertNotNull((view.id(R.id.nothing_title) as ImageView).drawable)
    }

    @Test
    fun recordingShowsTimerAndRecLabel() {
        val view = inflate(WidgetModel.Recording(1_000), nowMs = 768_000)
        assertEquals("Recording, 12 minutes 47 seconds", view.id(R.id.nothing_timer_lit).contentDescription)
        assertEquals(View.VISIBLE, view.id(R.id.nothing_rec_label).visibility)
        assertEquals(View.GONE, view.id(R.id.nothing_paused_label).visibility)
        assertEquals("Stop and save", view.id(R.id.nothing_button).contentDescription)
    }

    @Test
    fun pausedShowsPausedLabel() {
        val view = inflate(WidgetModel.Paused(767_000))
        assertEquals("Paused, 12 minutes 47 seconds", view.id(R.id.nothing_timer_lit).contentDescription)
        assertEquals(View.GONE, view.id(R.id.nothing_rec_dot).visibility)
        assertEquals(View.GONE, view.id(R.id.nothing_rec_label).visibility)
        assertEquals(View.VISIBLE, view.id(R.id.nothing_paused_label).visibility)
    }

    private fun assertStartsRecordLauncher() =
        assertEquals(RecordLauncherActivity::class.java.name, shadowOf(app).nextStartedActivity.component!!.className)

    @Test
    fun clicksRecordAndStop() {
        val ready = inflate(idle)
        ready.id(R.id.nothing_button).performClick()
        assertStartsRecordLauncher()
        ready.id(R.id.nothing_root).performClick()
        assertStartsRecordLauncher()

        val recording = inflate(WidgetModel.Recording(1_000), nowMs = 2_000)
        recording.id(R.id.nothing_button).performClick()
        assertEquals(RecordingService.ACTION_STOP, shadowOf(app).nextStartedService.action)
        recording.id(R.id.nothing_root).performClick()
        val open = shadowOf(app).nextStartedActivity
        assertEquals(MainActivity::class.java.name, open.component!!.className)
        assertTrue(open.getBooleanExtra(MainActivity.EXTRA_OPEN_RECORDING, false))
    }
}
