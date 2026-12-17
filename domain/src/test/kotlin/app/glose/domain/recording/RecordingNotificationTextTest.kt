package app.glose.domain.recording

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingNotificationTextTest {
    @Test
    fun titles() {
        assertEquals("Recording · 00:04", recordingNotificationTitle(false, 4_000))
        assertEquals("Paused · 1:02:05", recordingNotificationTitle(true, 3_725_000))
    }

    @Test
    fun callPauseTitle() {
        assertEquals("Paused for a phone call · 12:47", recordingNotificationTitle(true, 767_000, PauseReason.CALL))
    }

    @Test
    fun text() {
        assertEquals("Learn mode. Tap to add what it's about.", recordingNotificationText("Learn"))
    }
}
