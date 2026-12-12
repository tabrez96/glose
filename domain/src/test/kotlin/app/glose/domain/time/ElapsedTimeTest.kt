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
}
