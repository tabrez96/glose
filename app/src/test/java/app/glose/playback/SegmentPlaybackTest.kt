package app.glose.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentPlaybackTest {
    private val player = FakeAudioPlayer()
    private val playback = SegmentPlayback(player)

    @Test
    fun playSegmentSeeksToStartAndPlays() {
        playback.playSegment(1_000, 2_000)
        assertEquals(listOf(1_000L), player.seeks)
        assertTrue(player.isPlaying)
    }

    @Test
    fun tickStopsAtSegmentEnd() {
        playback.playSegment(1_000, 2_000)
        player.positionMs = 1_999
        assertTrue(playback.tick().playing)
        player.positionMs = 2_000
        val state = playback.tick()
        assertFalse(state.playing)
        assertEquals(2_000L, state.positionMs)
        assertFalse(player.isPlaying)
    }

    @Test
    fun emptySegmentStopsOnFirstTick() {
        playback.playSegment(1_000, 1_000)
        assertFalse(playback.tick().playing)
    }

    @Test
    fun toggleClearsStopPoint() {
        playback.playSegment(1_000, 2_000)
        playback.toggle()
        assertFalse(player.isPlaying)
        playback.toggle()
        player.positionMs = 5_000
        assertTrue(playback.tick().playing)
    }

    @Test
    fun releasePausesAndReleases() {
        playback.playSegment(0, 1_000)
        playback.release()
        assertFalse(player.isPlaying)
        assertTrue(player.released)
    }
}
