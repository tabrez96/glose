package app.glose.domain.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ElapsedTimeTest {
    @Test
    fun formatsZero() {
        assertEquals("00:00", formatElapsed(0))
    }

    @Test
    fun dropsPartialSeconds() {
        assertEquals("00:59", formatElapsed(59_999))
    }

    @Test
    fun formatsMinutes() {
        assertEquals("01:01", formatElapsed(61_000))
        assertEquals("59:59", formatElapsed(3_599_000))
    }

    @Test
    fun addsHoursFromOneHour() {
        assertEquals("1:00:00", formatElapsed(3_600_000))
        assertEquals("12:34:56", formatElapsed(45_296_000))
    }

    @Test
    fun rejectsNegative() {
        assertThrows(IllegalArgumentException::class.java) { formatElapsed(-1) }
    }

    @Test
    fun formatsTimestampInBrackets() {
        assertEquals("[00:05]", formatTimestamp(5_000))
        assertEquals("[1:02:03]", formatTimestamp(3_723_000))
    }

    @Test
    fun spokenElapsedReadsOutTheParts() {
        assertEquals("0 seconds", spokenElapsed(0))
        assertEquals("1 second", spokenElapsed(1_000))
        assertEquals("12 minutes 47 seconds", spokenElapsed(767_000))
        assertEquals("1 minute", spokenElapsed(60_000))
        assertEquals("1 hour 2 minutes 3 seconds", spokenElapsed(3_723_000))
        assertEquals("2 hours", spokenElapsed(7_200_000))
        assertThrows(IllegalArgumentException::class.java) { spokenElapsed(-1) }
    }
}
