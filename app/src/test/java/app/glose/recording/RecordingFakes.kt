package app.glose.recording

import app.glose.transcription.TranscriptionScheduler
import java.io.File
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList

internal class FakeRecorder : RecorderController {
    val calls = mutableListOf<String>()
    val files = mutableListOf<File>()
    var failOnStart = false
    var failOnStop = false
    var amplitude = 0

    override fun start(output: File) {
        calls += "start"
        files += output
        if (failOnStart) throw IOException("no mic")
    }

    override fun pause() {
        calls += "pause"
    }

    override fun resume() {
        calls += "resume"
    }

    override fun stop() {
        calls += "stop"
        if (failOnStop) throw RuntimeException("nothing recorded")
    }

    override fun maxAmplitude() = amplitude
}

internal class FakeScheduler : TranscriptionScheduler {
    val enqueued: MutableList<Long> = CopyOnWriteArrayList()

    override fun enqueue(recordingId: Long) {
        enqueued += recordingId
    }

    val retried: MutableList<Long> = CopyOnWriteArrayList()

    override fun retry(recordingId: Long) {
        retried += recordingId
    }
}

/** Records the calls; [onStart] lets a test start the real session like the service would. */
internal class FakeCommands(
    var startResult: Boolean = true,
    var onStart: () -> Unit = {},
) : RecordingCommands {
    val calls = mutableListOf<String>()

    override fun start(): Boolean {
        calls += "start"
        if (startResult) onStart()
        return startResult
    }

    override fun pause() {
        calls += "pause"
    }

    override fun resume() {
        calls += "resume"
    }

    override fun stop() {
        calls += "stop"
    }
}
