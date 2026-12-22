package app.glose.playback

import java.io.File

internal class FakeAudioPlayer : AudioPlayer {
    var opened: File? = null
    var released = false
    val seeks = mutableListOf<Long>()
    override var positionMs: Long = 0
    override var isPlaying: Boolean = false

    override fun open(file: File) {
        opened = file
    }

    override fun play() {
        isPlaying = true
    }

    override fun pause() {
        isPlaying = false
    }

    override fun seekTo(positionMs: Long) {
        seeks += positionMs
        this.positionMs = positionMs
    }

    override fun release() {
        released = true
        isPlaying = false
    }
}
