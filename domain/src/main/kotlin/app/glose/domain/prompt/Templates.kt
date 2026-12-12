package app.glose.domain.prompt

import app.glose.domain.model.BuiltInMode

const val CONTEXT_TAG = "{{context}}"
const val SPEAKERS_TAG = "{{speakers}}"
const val TRANSCRIPT_TAG = "{{transcript}}"
const val MISHEARD_TERMS_LINE =
    "Some words may be misheard: say which you think they were and flag them."

object BuiltInTemplates {
    val LEARN: String =
        """
        You are a patient teacher. Context: $CONTEXT_TAG
        Speakers: $SPEAKERS_TAG

        From the transcript below:
        1. List the key terms and jargon.
        2. Explain each one simply, with an everyday example.
        3. Give the background I need to follow the conversation.
        4. Suggest what to learn next.
        $MISHEARD_TERMS_LINE

        $TRANSCRIPT_TAG
        """.trimIndent()

    val MEETING: String =
        """
        You are a careful note-taker. Context: $CONTEXT_TAG
        Speakers: $SPEAKERS_TAG

        From the transcript below:
        1. Summarise the meeting in a few short paragraphs.
        2. List the decisions that were made.
        3. List the action items, with who owns each one.
        4. Explain any jargon or technical terms in plain words.
        $MISHEARD_TERMS_LINE

        $TRANSCRIPT_TAG
        """.trimIndent()

    /** Starter text for "+ New mode" (S06): the three tags and the misheard-terms line. */
    val NEW_MODE: String =
        """
        Context: $CONTEXT_TAG
        Speakers: $SPEAKERS_TAG

        $MISHEARD_TERMS_LINE

        $TRANSCRIPT_TAG
        """.trimIndent()

    fun forMode(mode: BuiltInMode): String =
        when (mode) {
            BuiltInMode.LEARN -> LEARN
            BuiltInMode.MEETING -> MEETING
        }
}

enum class TemplateProblem { MISSING_TRANSCRIPT_TAG }

/** Returns null when the template can be saved. */
fun validateTemplate(template: String): TemplateProblem? = if (TRANSCRIPT_TAG in template) null else TemplateProblem.MISSING_TRANSCRIPT_TAG
