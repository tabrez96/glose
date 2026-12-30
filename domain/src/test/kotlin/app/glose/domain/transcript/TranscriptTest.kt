package app.glose.domain.transcript

import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.model.Speaker
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.model.SpeechModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

class TranscriptTest {
    private fun segment(
        id: Long,
        startMs: Long,
        endMs: Long,
    ) = Segment(id, 1, startMs, endMs, "text", null, false)

    private fun recording(createdAt: String) =
        Recording(
            id = 1,
            createdAt = Instant.parse(createdAt).toEpochMilli(),
            durationMs = 48 * 60_000L,
            audioPath = "recordings/1.m4a",
            context = null,
            modeId = 1,
            vocabulary = "",
            status = RecordingStatus.READY,
            progress = 100,
            transcribedUntilMs = 0,
            failureReason = null,
            speakerStatus = SpeakerStatus.NONE,
        )

    private val now = Instant.parse("2026-12-10T18:00:00Z")

    private fun meta(createdAt: String) = transcriptMeta(recording(createdAt), now, ZoneOffset.UTC, Locale.UK)

    @Test
    fun segmentAtFindsContainingSegment() {
        val segments = listOf(segment(1, 0, 1_000), segment(2, 1_000, 2_000), segment(3, 3_000, 4_000))
        assertEquals(2L, segmentAt(segments, 1_500)?.id)
        assertEquals(2L, segmentAt(segments, 1_000)?.id)
        assertNull(segmentAt(segments, 2_000))
        assertEquals(3L, segmentAt(segments, 3_000)?.id)
    }

    @Test
    fun timeLeftUsesModelSpeed() {
        assertEquals("About 10 minutes left.", timeLeftText(3_600_000, 0, SpeechModel.BASE))
        assertEquals("About 30 minutes left.", timeLeftText(3_600_000, 0, SpeechModel.SMALL))
    }

    @Test
    fun timeLeftIsAtLeastOneMinuteAndSingular() {
        assertEquals("About 1 minute left.", timeLeftText(3_600_000, 3_590_000, SpeechModel.BASE))
        assertEquals("About 1 minute left.", timeLeftText(1_000, 5_000, SpeechModel.BASE))
    }

    @Test
    fun metaSaysTodayForToday() = assertEquals("Today 10:15 · 48 min", meta("2026-12-10T10:15:00Z"))

    @Test
    fun metaShowsDateOtherwise() = assertEquals("3 Dec 10:15 · 48 min", meta("2026-12-03T10:15:00Z"))

    @Test
    fun metaAddsYearForOtherYears() = assertEquals("3 Dec 2025 10:15 · 48 min", meta("2025-12-03T10:15:00Z"))

    @Test
    fun exportJoinsTitleAndParagraphs() {
        assertEquals("Title\n\nOne\n\nTwo", exportText("Title", listOf(" One ", "  ", "Two")))
    }

    private fun speaker(
        id: Long,
        index: Int,
        name: String? = null,
        role: String? = null,
    ) = Speaker(id, 1, index, name, role, null)

    private fun spoken(
        id: Long,
        startMs: Long,
        text: String,
        speakerId: Long?,
    ) = Segment(id, 1, startMs, startMs + 1000, text, speakerId, false)

    @Test
    fun exportWithSpeakersUsesNameAndRole() {
        val speakers = listOf(speaker(10, 1, "Priya Nair", "adviser"))
        assertEquals(
            "Title\n\nPriya Nair (adviser): Hello",
            exportText("Title", speakers, listOf(spoken(1, 0, "Hello", 10))),
        )
    }

    @Test
    fun exportUnnamedSpeakerShowsSpeakerN() {
        val speakers = listOf(speaker(11, 2))
        assertEquals("T\n\nSpeaker 2: Hi", exportText("T", speakers, listOf(spoken(1, 0, "Hi", 11))))
    }

    @Test
    fun exportUnknownSpeakerShowsTextOnly() {
        val segments = listOf(spoken(1, 0, "One", null), spoken(2, 2000, "Two", 99))
        assertEquals("T\n\nOne\nTwo", exportText("T", listOf(speaker(10, 1, "Priya")), segments))
    }

    @Test
    fun exportSortsByStartAndSkipsBlank() {
        val segments =
            listOf(
                spoken(1, 5000, " Later ", null),
                spoken(2, 0, "  ", null),
                spoken(3, 1000, "Earlier", null),
            )
        assertEquals("T\n\nEarlier\nLater", exportText("T", emptyList(), segments))
    }

    @Test
    fun exportWithoutSegmentsIsTitle() {
        assertEquals("Title", exportText("Title", emptyList(), emptyList()))
    }
}
