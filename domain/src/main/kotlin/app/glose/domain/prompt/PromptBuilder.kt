package app.glose.domain.prompt

import app.glose.domain.model.Segment
import app.glose.domain.model.Speaker
import app.glose.domain.model.label
import app.glose.domain.time.formatTimestamp

object PromptBuilder {
    const val NO_CONTEXT = "No context given."
    const val NO_SPEAKERS = "Speakers not identified."

    private val tags = Regex("""\{\{(context|speakers|transcript)\}\}""")

    /** Fills the tags in one pass, so values that contain a tag are not substituted again. Does not validate. */
    fun build(
        template: String,
        context: String?,
        speakers: List<Speaker>,
        segments: List<Segment>,
    ): String {
        val contextText = context?.trim().orEmpty().ifEmpty { NO_CONTEXT }
        val speakersText = speakersText(speakers)
        val transcriptText = transcriptText(speakers, segments)
        return tags.replace(template) {
            when (it.groupValues[1]) {
                "context" -> contextText
                "speakers" -> speakersText
                else -> transcriptText
            }
        }
    }

    internal fun speakersText(speakers: List<Speaker>): String =
        if (speakers.isEmpty()) {
            NO_SPEAKERS
        } else {
            speakers.sortedBy { it.index }.joinToString("; ") { it.label() }
        }

    internal fun transcriptText(
        speakers: List<Speaker>,
        segments: List<Segment>,
    ): String {
        val byId = speakers.associateBy { it.id }
        return segments
            .sortedBy { it.startMs }
            .filter { it.text.isNotBlank() }
            .joinToString("\n") { segment ->
                val stamp = formatTimestamp(segment.startMs)
                val speaker = segment.speakerId?.let { byId[it] }
                val text = segment.text.trim()
                if (speaker == null) "$stamp $text" else "$stamp ${speaker.label()}: $text"
            }
    }
}
