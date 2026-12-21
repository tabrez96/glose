package app.glose.whisper

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeBindings : WhisperBindings {
    var initResult = 7L
    var transcribeResult = 0
    val segments = mutableListOf<Triple<Long, Long, ByteArray>>()
    var initPath: String? = null
    val freed = mutableListOf<Long>()
    val aborted = mutableListOf<Long>()
    var transcribeCalls = 0
    var lastPrompt: ByteArray? = null
    var onTranscribe: () -> Unit = {}
    var onSegmentText: () -> Unit = {}
    var lastThreads = 0
    val calls = mutableListOf<String>()

    fun segment(
        t0: Long,
        t1: Long,
        text: String,
    ) = segments.add(Triple(t0, t1, text.toByteArray(Charsets.UTF_8)))

    override fun init(modelPath: String): Long {
        initPath = modelPath
        return initResult
    }

    override fun transcribe(
        handle: Long,
        pcm: FloatArray,
        prompt: ByteArray,
        threads: Int,
    ): Int {
        calls.add("transcribe")
        onTranscribe()
        transcribeCalls++
        lastPrompt = prompt
        lastThreads = threads
        return transcribeResult
    }

    override fun segmentCount(handle: Long) = segments.size

    override fun segmentStart(
        handle: Long,
        index: Int,
    ) = segments[index].first

    override fun segmentEnd(
        handle: Long,
        index: Int,
    ) = segments[index].second

    override fun segmentText(
        handle: Long,
        index: Int,
    ): ByteArray {
        onSegmentText()
        return segments[index].third
    }

    override fun abort(handle: Long) {
        aborted.add(handle)
    }

    override fun resetAbort(handle: Long) {
        calls.add("resetAbort")
    }

    override fun free(handle: Long) {
        freed.add(handle)
    }
}

class NativeWhisperEngineTest {
    private val fake = FakeBindings()
    private val engine = NativeWhisperEngine(fake, threads = 3)
    private val pcm = floatArrayOf(0f, 0.1f)

    private fun loaded() = engine.apply { load("model.bin") }

    @Test
    fun loadFailureThrowsAndStaysUnloaded() {
        fake.initResult = 0
        assertThrows(WhisperException::class.java) { engine.load("bad.bin") }
        assertFalse(engine.isLoaded)
    }

    @Test
    fun transcribeBeforeLoadThrows() {
        assertThrows(IllegalStateException::class.java) { engine.transcribe(pcm, "") }
    }

    @Test
    fun segmentsAreConvertedToMilliseconds() {
        fake.segment(0, 250, " Hello")
        fake.segment(250, 512, " world ")
        assertEquals(
            listOf(WhisperSegment(0, 2500, "Hello"), WhisperSegment(2500, 5120, "world")),
            loaded().transcribe(pcm, ""),
        )
    }

    @Test
    fun blankSegmentsAreDropped() {
        fake.segment(0, 100, "  ")
        fake.segment(100, 200, "Hi")
        assertEquals(listOf(WhisperSegment(1000, 2000, "Hi")), loaded().transcribe(pcm, ""))
    }

    @Test
    fun endBeforeStartIsClamped() {
        fake.segment(50, 40, "Odd")
        assertEquals(listOf(WhisperSegment(500, 500, "Odd")), loaded().transcribe(pcm, ""))
    }

    @Test
    fun utf8TextIsDecoded() {
        fake.segment(0, 1, "Café 🙂")
        assertEquals("Café 🙂", loaded().transcribe(pcm, "").single().text)
    }

    @Test
    fun promptIsTrimmedAndThreadsPassed() {
        loaded().transcribe(pcm, "  Kubernetes, etcd ")
        assertEquals("Kubernetes, etcd", String(fake.lastPrompt!!, Charsets.UTF_8))
        assertEquals(3, fake.lastThreads)
    }

    @Test
    fun cancelledResultThrowsCancelled() {
        fake.transcribeResult = 1
        assertThrows(WhisperCancelledException::class.java) { loaded().transcribe(pcm, "") }
    }

    @Test
    fun failedResultThrows() {
        fake.transcribeResult = 2
        val e = assertThrows(WhisperException::class.java) { loaded().transcribe(pcm, "") }
        assertFalse(e is WhisperCancelledException)
    }

    @Test
    fun cancelWhileIdleIsNoOp() {
        engine.cancel()
        loaded().cancel()
        assertTrue(fake.aborted.isEmpty())
    }

    @Test
    fun cancelDuringTranscribeAbortsAndThrows() {
        loaded()
        fake.onTranscribe = { engine.cancel() }
        assertThrows(WhisperCancelledException::class.java) { engine.transcribe(pcm, "") }
        assertEquals(listOf(7L), fake.aborted)
    }

    @Test
    fun cancelDuringSegmentReadingThrows() {
        fake.segment(0, 10, "Hi")
        loaded()
        fake.onSegmentText = { engine.cancel() }
        assertThrows(WhisperCancelledException::class.java) { engine.transcribe(pcm, "") }
    }

    @Test
    fun cancelAfterRunDoesNotAffectNextRun() {
        fake.segment(0, 10, "Hi")
        loaded().transcribe(pcm, "")
        engine.cancel()
        assertTrue(fake.aborted.isEmpty())
        assertEquals(1, engine.transcribe(pcm, "").size)
    }

    @Test
    fun cancelFromEarlierRunDoesNotCarryOver() {
        fake.segment(0, 10, "Hi")
        loaded()
        fake.onTranscribe = { engine.cancel() }
        assertThrows(WhisperCancelledException::class.java) { engine.transcribe(pcm, "") }
        fake.onTranscribe = {}
        assertEquals(1, engine.transcribe(pcm, "").size)
    }

    @Test
    fun abortFlagIsResetBeforeTranscribe() {
        loaded().transcribe(pcm, "")
        assertEquals(listOf("resetAbort", "transcribe"), fake.calls)
    }

    @Test
    fun cancelDuringFailedRunThrowsCancelled() {
        fake.transcribeResult = 2
        loaded()
        fake.onTranscribe = { engine.cancel() }
        assertThrows(WhisperCancelledException::class.java) { engine.transcribe(pcm, "") }
    }

    @Test
    fun emojiPromptIsPassedAsStandardUtf8() {
        loaded().transcribe(pcm, "Hi 🙂")
        val expected = "Hi ".toByteArray() + byteArrayOf(0xF0.toByte(), 0x9F.toByte(), 0x99.toByte(), 0x82.toByte())
        assertArrayEquals(expected, fake.lastPrompt)
    }

    @Test
    fun nonPositiveThreadsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { NativeWhisperEngine(fake, threads = 0) }
    }

    @Test
    fun emptyPcmSkipsNative() {
        assertTrue(loaded().transcribe(FloatArray(0), "").isEmpty())
        assertEquals(0, fake.transcribeCalls)
    }

    @Test
    fun releaseFreesOnce() {
        loaded()
        engine.release()
        engine.release()
        assertEquals(listOf(7L), fake.freed)
        assertFalse(engine.isLoaded)
    }

    @Test
    fun loadingAgainFreesPreviousModel() {
        loaded()
        fake.initResult = 8
        engine.load("other.bin")
        assertEquals(listOf(7L), fake.freed)
        assertTrue(engine.isLoaded)
    }
}
