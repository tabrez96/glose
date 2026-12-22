package app.glose.transcription

import app.glose.whisper.WhisperEngine
import app.glose.whisper.WhisperException
import app.glose.whisper.WhisperSegment
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class FakeAudioDecoder(
    var durationMs: Long = 700_000,
) : AudioDecoder {
    val ranges = mutableListOf<Pair<Long, Long>>()
    var failWith: Exception? = null

    override fun durationMs(file: File): Long = durationMs

    override fun decode(
        file: File,
        startMs: Long,
        endMs: Long,
        onPcm: (FloatArray) -> Unit,
    ) {
        // 16 samples per ms; silence in blocks of 100 ms.
        var remaining = (endMs - startMs) * 16
        while (remaining > 0) {
            val n = minOf(remaining, 1600L).toInt()
            onPcm(FloatArray(n))
            remaining -= n
        }
    }

    override fun decodeRange(
        file: File,
        startMs: Long,
        endMs: Long,
    ): FloatArray {
        failWith?.let { throw it }
        ranges.add(startMs to endMs)
        return FloatArray(16)
    }
}

class FakeWhisperEngine : WhisperEngine {
    val loadedPaths = mutableListOf<String>()
    val prompts = mutableListOf<String>()
    var released = false
    var calls = 0
    var loadError: WhisperException? = null
    var throwOnCall: Map<Int, WhisperException> = emptyMap()
    var script: (Int) -> List<WhisperSegment> = { listOf(WhisperSegment(1_000, 2_500, "chunk $it")) }

    override val isLoaded: Boolean get() = loadedPaths.isNotEmpty()

    override fun load(modelPath: String) {
        loadError?.let { throw it }
        loadedPaths.add(modelPath)
    }

    /** When set, `transcribe` blocks until `cancel()` is called, like a long native call. */
    var blockUntilCancelled = false
    val entered = CountDownLatch(1)
    private val cancelRequested = CountDownLatch(1)

    @Volatile
    var cancelCalled = false

    override fun transcribe(
        pcm: FloatArray,
        initialPrompt: String,
    ): List<WhisperSegment> {
        val index = calls++
        prompts.add(initialPrompt)
        throwOnCall[index]?.let { throw it }
        if (blockUntilCancelled) {
            entered.countDown()
            cancelRequested.await(10, TimeUnit.SECONDS)
        }
        return script(index)
    }

    override fun cancel() {
        cancelCalled = true
        cancelRequested.countDown()
    }

    override fun release() {
        released = true
    }
}
