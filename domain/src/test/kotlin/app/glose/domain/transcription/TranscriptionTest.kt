package app.glose.domain.transcription

import app.glose.domain.audio.AudioChunk
import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptionTest {
    @Test
    fun promptJoinsRecordingThenGlobalTerms() {
        assertEquals("kubelet, etcd, Ingress", whisperInitialPrompt("kubelet, etcd", "etcd\nIngress"))
    }

    @Test
    fun promptDedupesCaseInsensitivelyKeepingFirstSpelling() {
        assertEquals("Etcd", whisperInitialPrompt("Etcd", "etcd"))
    }

    @Test
    fun promptEmptyWhenNoTerms() {
        assertEquals("", whisperInitialPrompt("", " , "))
    }

    @Test
    fun promptDropsWholeTermsPastLimit() {
        assertEquals("alpha", whisperInitialPrompt("alpha, beta, gamma", "", maxChars = 10))
    }

    @Test
    fun promptDropsATermLongerThanTheLimit() {
        assertEquals("", whisperInitialPrompt("abcdefghijkl", "", maxChars = 10))
    }

    @Test
    fun progressIsPercentOfDuration() {
        assertEquals(25, transcriptionProgress(150_000, 600_000))
        assertEquals(100, transcriptionProgress(600_000, 600_000))
    }

    @Test
    fun progressNever100BeforeEnd() {
        assertEquals(99, transcriptionProgress(599_999, 600_000))
    }

    @Test
    fun progressOfEmptyRecordingIs100() {
        assertEquals(100, transcriptionProgress(0, 0))
    }

    private val chunks =
        listOf(AudioChunk(0, 300_000), AudioChunk(300_000, 600_000), AudioChunk(600_000, 700_000))

    @Test
    fun remainingChunksSkipsFinishedOnes() {
        assertEquals(chunks.drop(1), remainingChunks(chunks, 300_000))
    }

    @Test
    fun remainingChunksTrimsStraddlingChunk() {
        assertEquals(
            listOf(AudioChunk(450_000, 600_000), AudioChunk(600_000, 700_000)),
            remainingChunks(chunks, 450_000),
        )
    }

    @Test
    fun notificationTitle() {
        assertEquals("Transcribing 42%", transcribingNotificationTitle(42))
    }
}
