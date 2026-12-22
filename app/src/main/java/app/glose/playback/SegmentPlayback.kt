package app.glose.playback

data class PlaybackState(
    val positionMs: Long = 0,
    val playing: Boolean = false,
)

/** Plays the whole recording or one segment of it; [tick] stops a segment at its end. */
class SegmentPlayback(
    private val player: AudioPlayer,
) {
    private var stopAtMs: Long? = null

    fun playSegment(
        startMs: Long,
        endMs: Long,
    ) {
        player.seekTo(startMs)
        stopAtMs = endMs
        player.play()
    }

    /** The bottom player: plays on from where it is, with no stop point. */
    fun toggle() {
        stopAtMs = null
        if (player.isPlaying) player.pause() else player.play()
    }

    /** Call about every 50 ms while playing. */
    fun tick(): PlaybackState {
        val position = player.positionMs
        val stop = stopAtMs
        if (stop != null && position >= stop) {
            player.pause()
            stopAtMs = null
        }
        return PlaybackState(position, player.isPlaying)
    }

    fun release() {
        player.pause()
        player.release()
    }
}
