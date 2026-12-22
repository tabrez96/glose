package app.glose.playback

import android.media.MediaPlayer
import java.io.File
import java.io.IOException
import javax.inject.Inject

interface AudioPlayer {
    /** Prepares [file]; throws IOException or IllegalStateException if it cannot be played. */
    fun open(file: File)

    fun play()

    fun pause()

    fun seekTo(positionMs: Long)

    val positionMs: Long
    val isPlaying: Boolean

    fun release()
}

class MediaAudioPlayer
    @Inject
    constructor() : AudioPlayer {
        private var player: MediaPlayer? = null

        override fun open(file: File) {
            release()
            val prepared = MediaPlayer()
            try {
                prepared.setDataSource(file.path)
                prepared.prepare()
            } catch (e: IOException) {
                prepared.release()
                throw e
            } catch (e: IllegalStateException) {
                prepared.release()
                throw e
            }
            player = prepared
        }

        override fun play() {
            player?.start()
        }

        override fun pause() {
            player?.takeIf { it.isPlaying }?.pause()
        }

        override fun seekTo(positionMs: Long) {
            player?.seekTo(positionMs, MediaPlayer.SEEK_CLOSEST)
        }

        override val positionMs: Long get() = player?.currentPosition?.toLong() ?: 0
        override val isPlaying: Boolean get() = player?.isPlaying ?: false

        override fun release() {
            player?.release()
            player = null
        }
    }
