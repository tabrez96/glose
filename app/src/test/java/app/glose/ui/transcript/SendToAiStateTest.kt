package app.glose.ui.transcript

import app.glose.domain.model.Mode
import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.model.Speaker
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.prompt.PromptBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SendToAiStateTest {
    private val learn = Mode(1, "Learn", "Teach me. {{context}}\n{{speakers}}\n{{transcript}}", null, true, 0)
    private val meeting = Mode(2, "Meeting", "Notes please. {{context}}\n{{transcript}}", null, false, 1)
    private val modes = listOf(learn, meeting)
    private val segments = listOf(Segment(1, 1, 0, 1_000, "Hello LTV", null, false), Segment(2, 1, 1_000, 2_000, "World", null, false))
    private val recording =
        Recording(1, 0, 48 * 60_000L, "a.m4a", "Mortgage meeting", 1, "", RecordingStatus.READY, 100, 0, null, SpeakerStatus.NONE)

    @Test
    fun usesRecordingModeByDefault() {
        val state = sendToAiState(recording.copy(modeId = 2), segments, emptyList(), modes, null)
        assertEquals(2, state.selectedModeId)
        assertEquals(PromptBuilder.build(meeting.template, "Mortgage meeting", emptyList(), segments), state.preview)
        assertEquals(listOf("Learn", "Meeting"), state.modes.map { it.name })
        assertEquals("48 min transcript · 3 words", state.length)
    }

    @Test
    fun chosenModeWins() {
        val state = sendToAiState(recording, segments, emptyList(), modes, 2)
        assertEquals(2, state.selectedModeId)
        assertEquals(PromptBuilder.build(meeting.template, "Mortgage meeting", emptyList(), segments), state.preview)
    }

    @Test
    fun fallsBackToDefaultWhenModeMissing() {
        val state = sendToAiState(recording.copy(modeId = 99), segments, emptyList(), modes, null)
        assertEquals(1, state.selectedModeId)
        assertTrue(state.preview.startsWith("Teach me."))
    }

    @Test
    fun nullRecordingIsEmpty() {
        assertEquals(SendToAiState(), sendToAiState(null, segments, emptyList(), modes, null))
    }

    @Test
    fun noModesIsEmpty() {
        assertEquals(SendToAiState(), sendToAiState(recording, segments, emptyList(), emptyList(), null))
    }

    @Test
    fun previewListsSpeakersAndLabelsLines() {
        val speakers = listOf(Speaker(1, 1, 1, "Priya Nair", "adviser", null), Speaker(2, 1, 2, null, null, null))
        val labelled = listOf(segments[0].copy(speakerId = 1), segments[1].copy(startMs = 52_000, speakerId = 2))
        val preview = sendToAiState(recording, labelled, speakers, modes, null).preview
        assertTrue(preview, preview.contains("Priya Nair (adviser); Speaker 2"))
        assertTrue(preview, preview.contains("[00:00] Priya Nair (adviser): Hello LTV"))
        assertTrue(preview, preview.contains("[00:52] Speaker 2: World"))
    }

    @Test
    fun noSpeakersSaysNotIdentified() {
        assertTrue(sendToAiState(recording, segments, emptyList(), modes, null).preview.contains(PromptBuilder.NO_SPEAKERS))
    }
}
