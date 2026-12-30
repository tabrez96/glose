package app.glose.recording

import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.glose.MainActivity
import app.glose.domain.recording.CONSENT_REMINDER_NOTIFICATION_TEXT
import app.glose.domain.recording.PauseReason
import app.glose.domain.recording.RecordingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class RecordingNotificationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun build(state: RecordingState.Active) = buildRecordingNotification(context, state, 4_000)

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private fun Notification.actionTitles() = actions.map { it.title.toString() }

    @Test
    fun recordingNotificationShowsTimerModeAndActions() {
        val n = build(RecordingState.Active(1, "Learn", 4_000, 0))
        assertEquals("Recording · 00:04", n.title())
        assertEquals("Learn mode. Tap to add what it's about.", n.text())
        assertEquals(listOf("Pause", "Stop and save"), n.actionTitles())
    }

    @Test
    fun consentReminderShowsTextAndStopAndDelete() {
        val n = buildRecordingNotification(context, RecordingState.Active(1, "Learn", 4_000, 0), 4_000, consentReminder = true)
        assertEquals(CONSENT_REMINDER_NOTIFICATION_TEXT, n.text())
        assertEquals(listOf("Pause", "Stop and save", "Stop and delete"), n.actionTitles())
        assertEquals(RecordingService.ACTION_DISCARD, shadowOf(n.actions[2].actionIntent).savedIntent.action)
        assertEquals(1L, shadowOf(n.actions[2].actionIntent).savedIntent.getLongExtra(RecordingService.EXTRA_RECORDING_ID, -1L))
    }

    @Test
    fun callPauseNotification() {
        val n = build(RecordingState.Active(1, "Learn", 4_000, null, PauseReason.CALL))
        assertEquals("Paused for a phone call · 00:04", n.title())
        assertEquals(listOf("Resume", "Stop and save"), n.actionTitles())
    }

    @Test
    fun tappingOpensRecordingScreen() {
        val n = build(RecordingState.Active(1, "Learn", 4_000, 0))
        val intent = shadowOf(n.contentIntent).savedIntent
        assertTrue(intent.getBooleanExtra(MainActivity.EXTRA_OPEN_RECORDING, false))
    }
}
