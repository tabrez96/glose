package app.glose.recording

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

interface RecorderController {
    /** Starts writing a new file at [output]; throws if the microphone can't be opened. */
    fun start(output: File)

    fun pause()

    fun resume()

    /** Finishes the file. Throws RuntimeException when nothing usable was recorded. */
    fun stop()

    fun maxAmplitude(): Int
}

class MediaRecorderController
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : RecorderController {
        private var recorder: MediaRecorder? = null

        override fun start(output: File) {
            val created =
                if (Build.VERSION.SDK_INT >= 31) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
            try {
                created.setAudioSource(MediaRecorder.AudioSource.MIC)
                created.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                created.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                created.setAudioChannels(CHANNELS)
                created.setAudioSamplingRate(SAMPLE_RATE_HZ)
                created.setAudioEncodingBitRate(BIT_RATE)
                created.setOutputFile(output.path)
                created.prepare()
                created.start()
            } catch (e: Exception) {
                created.release()
                recorder = null
                throw e
            }
            recorder = created
        }

        override fun pause() {
            recorder?.pause()
        }

        override fun resume() {
            recorder?.resume()
        }

        override fun stop() {
            try {
                recorder?.stop()
            } finally {
                recorder?.release()
                recorder = null
            }
        }

        override fun maxAmplitude(): Int = recorder?.maxAmplitude ?: 0

        companion object {
            const val SAMPLE_RATE_HZ = 16_000
            const val BIT_RATE = 64_000
            const val CHANNELS = 1
        }
    }
