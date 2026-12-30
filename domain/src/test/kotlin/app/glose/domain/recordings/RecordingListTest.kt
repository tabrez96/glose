package app.glose.domain.recordings

import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.SpeakerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

class RecordingListTest {
    private val zone = ZoneOffset.UTC
    private val locale = Locale.UK
    private val now = Instant.parse("2026-12-10T12:00:00Z")

    private fun at(text: String) = Instant.parse(text).toEpochMilli()

    private fun recording(
        id: Long = 1,
        createdAt: Long = at("2026-12-10T10:15:00Z"),
        durationMs: Long = 48 * 60_000L,
        context: String? = null,
        modeId: Long = 1,
        vocabulary: String = "",
        status: RecordingStatus = RecordingStatus.READY,
        progress: Int = 0,
        speakerStatus: SpeakerStatus = SpeakerStatus.NONE,
    ) = Recording(id, createdAt, durationMs, "", context, modeId, vocabulary, status, progress, 0, null, speakerStatus)

    @Test
    fun dateGroupBoundaries() {
        assertEquals(DateGroup.TODAY, dateGroup(at("2026-12-10T00:30:00Z"), now, zone))
        assertEquals(DateGroup.THIS_WEEK, dateGroup(at("2026-12-09T23:00:00Z"), now, zone))
        assertEquals(DateGroup.THIS_WEEK, dateGroup(at("2026-12-04T10:00:00Z"), now, zone))
        assertEquals(DateGroup.EARLIER, dateGroup(at("2026-12-03T10:00:00Z"), now, zone))
        assertEquals(DateGroup.TODAY, dateGroup(at("2026-12-11T10:00:00Z"), now, zone))
    }

    @Test
    fun formatDurationCases() {
        assertEquals("< 1 min", formatDuration(30_000))
        assertEquals("48 min", formatDuration(48 * 60_000L))
        assertEquals("1 h 06 min", formatDuration(66 * 60_000L))
    }

    @Test
    fun titleFallsBackToDate() {
        val created = at("2026-12-08T14:02:00Z")
        assertEquals("Tue 8 Dec, 14:02", recordingTitle(recording(createdAt = created, context = null), zone, locale))
        assertEquals("Tue 8 Dec, 14:02", recordingTitle(recording(createdAt = created, context = "  "), zone, locale))
        assertEquals("Budget", recordingTitle(recording(context = "  Budget "), zone, locale))
    }

    private fun card(
        r: Recording,
        tally: SpeakerTally?,
    ) = buildSections(
        listOf(r),
        mapOf(1L to "Learn"),
        emptyMap(),
        now,
        zone,
        locale,
        speakerTallies = listOfNotNull(tally?.let { r.id to it }).toMap(),
    ).single().cards.single()

    @Test
    fun metaShowsSpeakerCount() {
        assertEquals("10:15 · 48 min · Learn · 1 speaker", card(recording(), SpeakerTally(1, 0)).meta)
        assertEquals("10:15 · 48 min · Learn · 2 speakers", card(recording(), SpeakerTally(2, 0)).meta)
        assertEquals("10:15 · 48 min · Learn", card(recording(), null).meta)
    }

    @Test
    fun newVoicesOnlyForReadyNeedsNames() {
        val needs = SpeakerStatus.NEEDS_NAMES
        assertEquals(2, card(recording(speakerStatus = needs), SpeakerTally(3, 2)).newVoices)
        assertEquals(0, card(recording(speakerStatus = SpeakerStatus.NAMED), SpeakerTally(3, 2)).newVoices)
        assertEquals(0, card(recording(status = RecordingStatus.TRANSCRIBING, speakerStatus = needs), SpeakerTally(3, 2)).newVoices)
        assertEquals(0, card(recording(speakerStatus = needs), SpeakerTally(3, 0)).newVoices)
        assertEquals(0, card(recording(speakerStatus = needs), null).newVoices)
    }

    @Test
    fun newVoicesText() {
        assertEquals("Name 1 new voice", newVoicesText(1))
        assertEquals("Name 3 new voices", newVoicesText(3))
    }

    @Test
    fun metaPerGroup() {
        val modes = mapOf(1L to "Learn")

        fun meta(r: Recording) =
            buildSections(listOf(r), modes, emptyMap(), now, zone, locale)
                .single()
                .cards
                .single()
                .meta
        assertEquals("10:15 · 48 min · Learn", meta(recording()))
        assertEquals("Tue · 48 min · Learn", meta(recording(createdAt = at("2026-12-08T10:15:00Z"))))
        assertEquals("1 Dec · 48 min · Learn", meta(recording(createdAt = at("2026-12-01T10:15:00Z"))))
        assertEquals("1 Dec 2025 · 48 min · Learn", meta(recording(createdAt = at("2025-12-01T10:15:00Z"))))
        assertEquals("10:15 · 48 min", meta(recording(modeId = 99)))
    }

    @Test
    fun statusMapping() {
        assertEquals(CardStatus.TRANSCRIBING, cardStatus(RecordingStatus.QUEUED))
        assertEquals(CardStatus.TRANSCRIBING, cardStatus(RecordingStatus.TRANSCRIBING))
        assertEquals(CardStatus.RECORDING, cardStatus(RecordingStatus.RECORDING))
        assertEquals(CardStatus.PAUSED, cardStatus(RecordingStatus.PAUSED))
        assertEquals(CardStatus.READY, cardStatus(RecordingStatus.READY))
        assertEquals(CardStatus.FAILED, cardStatus(RecordingStatus.FAILED))
    }

    @Test
    fun excerptWindowsAroundFirstMatch() {
        val long = "we talked for a good while about many things and then the kubelet restarted because of the memory limit"
        val result = excerpt(listOf("nothing here", long), listOf("kubelet"))!!
        assertTrue(result.startsWith("“…") && result.endsWith("…”"))
        assertTrue(result.contains("kubelet"))
        assertEquals("“the kubelet restarts”", excerpt(listOf("  the kubelet restarts "), listOf("Kubelet")))
        assertNull(excerpt(listOf("nothing"), listOf("kubelet")))
        assertNull(excerpt(emptyList(), listOf("kubelet")))
    }

    @Test
    fun sectionsGroupedAndFiltered() {
        val recordings =
            listOf(
                recording(id = 1, context = "Mortgage", vocabulary = "ERC"),
                recording(id = 2, createdAt = at("2026-12-08T10:00:00Z"), context = "Physio"),
                recording(id = 3, createdAt = at("2026-12-01T10:00:00Z"), status = RecordingStatus.TRANSCRIBING, progress = 38),
            )
        val excerpts = mapOf(1L to "“ERC”", 3L to "“x”")
        val all = buildSections(recordings, emptyMap(), excerpts, now, zone, locale)
        assertEquals(listOf(DateGroup.TODAY, DateGroup.THIS_WEEK, DateGroup.EARLIER), all.map { it.group })
        assertEquals("“ERC”", all[0].cards.single().excerpt)
        assertEquals(listOf("ERC"), all[0].cards.single().words)
        assertNull(all[2].cards.single().excerpt)
        assertEquals(38, all[2].cards.single().progress)

        val byTitle = buildSections(recordings, emptyMap(), excerpts, now, zone, locale, query = " mortGAGE ")
        assertEquals(listOf(DateGroup.TODAY), byTitle.map { it.group })
        val byTranscript = buildSections(recordings, emptyMap(), excerpts, now, zone, locale, "zzz", setOf(2L))
        assertEquals(listOf(2L), byTranscript.single().cards.map { it.id })
        assertTrue(buildSections(recordings, emptyMap(), excerpts, now, zone, locale, "zzz").isEmpty())
    }
}
