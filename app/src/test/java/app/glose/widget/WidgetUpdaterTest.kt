package app.glose.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.view.View
import android.widget.TextView
import androidx.room.Room
import app.glose.R
import app.glose.data.RecordingRepository
import app.glose.data.db.GloseDatabase
import app.glose.domain.recording.WidgetModel
import app.glose.recording.FakeRecorder
import app.glose.recording.FakeScheduler
import app.glose.recording.RecordingSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class WidgetUpdaterTest {
    @get:Rule
    val files = TemporaryFolder()

    private val app = RuntimeEnvironment.getApplication()
    private val manager = AppWidgetManager.getInstance(app)
    private lateinit var db: GloseDatabase
    private lateinit var session: RecordingSession
    private lateinit var updater: WidgetUpdater
    private var now = 0L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(app, GloseDatabase::class.java).allowMainThreadQueries().build()
        val repository = RecordingRepository(db.recordingDao(), db.segmentDao(), files.root)
        session =
            RecordingSession(
                FakeRecorder(),
                repository,
                FakeScheduler(),
                { now },
                Clock.fixed(Instant.ofEpochMilli(100), ZoneOffset.UTC),
                files.root,
            )
        updater = WidgetUpdater(app, session, repository) { now }
        shadowOf(manager).setAllowedToBindAppWidgets(true)
    }

    @After
    fun tearDown() = db.close()

    private fun bind(
        id: Int,
        provider: Class<*>,
    ) = manager.bindAppWidgetIdIfAllowed(id, ComponentName(app, provider))

    private fun bindDefaults() {
        bind(1, RecordWidget4x1::class.java)
        bind(2, RecordWidget2x2::class.java)
        bind(4, NothingWidget::class.java)
    }

    private fun view(id: Int): View = shadowOf(manager).getViewFor(id)

    @Test
    fun switchesBetweenIdleAndRecording() =
        runTest {
            bindDefaults()
            updater.start(backgroundScope)
            updater.shown.first { it is WidgetModel.Idle }
            assertEquals(View.GONE, view(1).findViewById<View>(R.id.widget_timer).visibility)
            assertEquals("Record", view(1).findViewById<View>(R.id.widget_button).contentDescription)

            session.start(1, "Learn", "")
            updater.shown.first { it is WidgetModel.Recording }
            for (id in 1..2) {
                assertEquals(View.VISIBLE, view(id).findViewById<View>(R.id.widget_timer).visibility)
                assertEquals("Stop and save", view(id).findViewById<View>(R.id.widget_button).contentDescription)
            }

            session.stop()
            updater.shown.first { it is WidgetModel.Idle && it.subtitle.endsWith("Transcribing 0%") }
            val subtitle = view(1).findViewById<TextView>(R.id.widget_subtitle).text.toString()
            assertTrue(subtitle, subtitle.startsWith("Last: ") && subtitle.endsWith("Transcribing 0%"))
        }

    @Test
    fun refreshPushesToNewWidget() =
        runTest {
            bindDefaults()
            updater.start(backgroundScope)
            updater.shown.first { it is WidgetModel.Idle }
            bind(3, RecordWidget4x1::class.java)
            updater.refresh()
            assertNotNull(view(3))
            assertEquals("Tap to record", view(3).findViewById<TextView>(R.id.widget_subtitle).text.toString())
        }

    @Test
    fun hasWidgetsReflectsPlacedWidgets() {
        assertFalse(updater.hasWidgets())
        bindDefaults()
        assertTrue(updater.hasWidgets())
    }

    @Test
    fun hasWidgetsTrueForOnlyANothingWidget() {
        bind(4, NothingWidget::class.java)
        assertTrue(updater.hasWidgets())
    }

    @Test
    fun nothingWidgetTicksWhileRecording() =
        runTest {
            bindDefaults()
            updater.start(backgroundScope)
            session.start(1, "Learn", "")
            updater.shown.first { it is WidgetModel.Recording }
            now = 61_000
            advanceTimeBy(1_000)
            runCurrent()
            assertEquals("Recording, 1 minute 1 second", view(4).findViewById<View>(R.id.nothing_timer_lit).contentDescription)
        }

    @Test
    fun nothingWidgetStopsTickingWhenRecordingStops() =
        runTest {
            bindDefaults()
            updater.start(backgroundScope)
            session.start(1, "Learn", "")
            updater.shown.first { it is WidgetModel.Recording }
            session.stop()
            updater.shown.first { it is WidgetModel.Idle }
            now = 120_000
            advanceTimeBy(5_000)
            runCurrent()
            assertNotNull(view(4).findViewById<View>(R.id.nothing_ready_label))
            assertNull(view(4).findViewById<View>(R.id.nothing_timer_lit))
        }
}
