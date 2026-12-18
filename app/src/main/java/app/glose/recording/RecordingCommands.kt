package app.glose.recording

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** What the UI can ask of the recording service. */
interface RecordingCommands {
    /** False when the microphone permission is missing. */
    fun start(): Boolean

    fun pause()

    fun resume()

    fun stop()
}

class ServiceRecordingCommands
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : RecordingCommands {
        override fun start() = RecordingService.start(context)

        override fun pause() = send(RecordingService.ACTION_PAUSE)

        override fun resume() = send(RecordingService.ACTION_RESUME)

        override fun stop() = send(RecordingService.ACTION_STOP)

        private fun send(action: String) {
            context.startService(RecordingService.intent(context, action))
        }
    }
