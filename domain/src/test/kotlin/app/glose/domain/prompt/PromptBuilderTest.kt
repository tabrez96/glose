package app.glose.domain.prompt

import app.glose.domain.model.Segment
import app.glose.domain.model.Speaker
import org.junit.Assert.assertEquals
import org.junit.Test

class PromptBuilderTest {
    private val priya = Speaker(10, 1, 1, "Priya Nair", "adviser", null)
    private val you = Speaker(11, 1, 2, "You", null, null)

    private fun seg(
        startMs: Long,
        text: String,
        speakerId: Long?,
    ) = Segment(startMs, 1, startMs, startMs + 1000, text, speakerId, false)

    private fun build(
        template: String,
        context: String? = null,
        speakers: List<Speaker> = emptyList(),
        segments: List<Segment> = emptyList(),
    ) = PromptBuilder.build(template, context, speakers, segments)

    @Test
    fun fillsContextTag() = assertEquals("C: First meeting", build("C: {{context}}", "First meeting"))

    @Test
    fun missingContextSaysNoContextGiven() {
        assertEquals("No context given.", build(CONTEXT_TAG, null))
        assertEquals("No context given.", build(CONTEXT_TAG, "  "))
    }

    @Test
    fun fillsSpeakersAsNameAndRole() = assertEquals("Priya Nair (adviser); You", build(SPEAKERS_TAG, speakers = listOf(you, priya)))

    @Test
    fun missingSpeakersSaysNotIdentified() = assertEquals("Speakers not identified.", build(SPEAKERS_TAG))

    @Test
    fun transcriptLinesHaveTimestampAndSpeaker() {
        val segments = listOf(seg(70_000, "Right", 11), seg(5_000, "So with your", 10))
        assertEquals(
            "[00:05] Priya Nair (adviser): So with your\n[01:10] You: Right",
            build(TRANSCRIPT_TAG, speakers = listOf(priya, you), segments = segments),
        )
    }

    @Test
    fun transcriptLineWithoutSpeakerOmitsSpeakerPart() {
        val segments = listOf(seg(5_000, "text", null), seg(5_000, "text", 99))
        assertEquals("[00:05] text\n[00:05] text", build(TRANSCRIPT_TAG, speakers = listOf(priya), segments = segments))
    }

    @Test
    fun unnamedSpeakerIsSpeakerN() {
        val s = Speaker(12, 1, 2, null, null, null)
        assertEquals(
            "Speaker 2|[00:01] Speaker 2: hi",
            build("{{speakers}}|{{transcript}}", speakers = listOf(s), segments = listOf(seg(1_000, "hi", 12))),
        )
    }

    @Test
    fun skipsBlankSegments() {
        val segments = listOf(seg(1_000, "  ", null), seg(2_000, " ok ", null))
        assertEquals("[00:02] ok", build(TRANSCRIPT_TAG, segments = segments))
    }

    @Test
    fun replacesEveryOccurrenceAndLeavesOtherText() = assertEquals("A x B x", build("A {{context}} B {{context}}", "x"))

    @Test
    fun doesNotSubstituteTagsInsideValues() =
        assertEquals("[00:01] {{context}}", build(TRANSCRIPT_TAG, "x", segments = listOf(seg(1_000, "{{context}}", null))))

    @Test
    fun buildsLearnTemplateEndToEnd() {
        val segments = listOf(seg(5_000, "So with your", 10), seg(70_000, "Right", 11))
        val expected =
            """
            You are a patient teacher. Context: First meeting
            Speakers: Priya Nair (adviser); You

            From the transcript below:
            1. List the key terms and jargon.
            2. Explain each one simply, with an everyday example.
            3. Give the background I need to follow the conversation.
            4. Suggest what to learn next.
            Some words may be misheard: say which you think they were and flag them.

            [00:05] Priya Nair (adviser): So with your
            [01:10] You: Right
            """.trimIndent()
        assertEquals(expected, build(BuiltInTemplates.LEARN, "First meeting", listOf(priya, you), segments))
    }
}
