package app.glose.domain.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class RecordingStateTest {
    private val running = RecordingState.Active(1, "Learn", 0, 1_000)

    @Test
    fun elapsedCountsOnlyRunningTime() {
        assertEquals(3_000, running.elapsedMs(4_000))
        val paused = running.paused(4_000)
        assertEquals(3_000, paused.elapsedMs(9_000))
        assertEquals(5_000, paused.resumed(10_000).elapsedMs(12_000))
    }

    @Test
    fun pauseAndResumeAreIdempotent() {
        val paused = running.paused(4_000)
        assertSame(paused, paused.paused(5_000))
        assertSame(running, running.resumed(5_000))
    }
}
