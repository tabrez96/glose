package app.glose.domain.recording

import org.junit.Assert.assertEquals
import org.junit.Test

class TileModelTest {
    @Test
    fun idleShowsTapToRecord() {
        assertEquals(TileModel(false, "Tap to record"), tileModel(RecordingState.Idle, 0))
    }

    @Test
    fun runningShowsTimerAndTapToStop() {
        val state = RecordingState.Active(1, "Learn", 0, 1_000)
        assertEquals(TileModel(true, "12:47 · tap to stop"), tileModel(state, 768_000))
    }

    @Test
    fun pausedShowsPausedAndTime() {
        val state = RecordingState.Active(1, "Learn", 4_000, null)
        assertEquals(TileModel(true, "Paused · 00:04"), tileModel(state, 99_000))
    }
}
