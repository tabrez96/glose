package app.glose.domain.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordingDetailsTest {
    @Test
    fun blankContextBecomesNull() {
        assertNull(normaliseContext(""))
        assertNull(normaliseContext("  \n "))
    }

    @Test
    fun contextIsTrimmedAndNewlinesBecomeSpaces() {
        assertEquals("a b", normaliseContext("  a\nb  "))
    }

    @Test
    fun pushLevelKeepsLastBarsAndClamps() {
        var levels = emptyList<Float>()
        repeat(30) { levels = pushLevel(levels, it / 10f) }
        assertEquals(LEVEL_BARS, levels.size)
        assertEquals(1f, levels.last(), 0f)
        assertEquals(0.6f, levels.first(), 0.001f)
        assertEquals(0f, pushLevel(emptyList(), -3f).single(), 0f)
    }

    @Test
    fun statusAnnouncements() {
        assertEquals("Recording", recordingStatusAnnouncement(false, null))
        assertEquals("Paused", recordingStatusAnnouncement(true, PauseReason.USER))
        assertEquals("Paused for a phone call", recordingStatusAnnouncement(true, PauseReason.CALL))
    }
}
