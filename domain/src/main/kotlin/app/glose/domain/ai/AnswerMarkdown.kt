package app.glose.domain.ai

/** A run of text inside a block; [bold] for `**bold**`. */
data class MarkdownSpan(
    val text: String,
    val bold: Boolean = false,
)

sealed interface MarkdownBlock {
    data class Heading(
        val spans: List<MarkdownSpan>,
    ) : MarkdownBlock

    data class Paragraph(
        val spans: List<MarkdownSpan>,
    ) : MarkdownBlock

    /** [marker] is "•" for bullets, or the number with its dot ("1.") for numbered items. */
    data class ListItem(
        val marker: String,
        val spans: List<MarkdownSpan>,
    ) : MarkdownBlock
}

private val headingLine = Regex("""^#{1,3}\s+(.+?)\s*#*$""")
private val bulletLine = Regex("""^\s*[-*•]\s+(.+)$""")
private val numberedLine = Regex("""^\s*(\d+)[.)]\s+(.+)$""")

/**
 * Parses the small subset of Markdown the providers answer in: `#`/`##`/`###` headings, `**bold**`, `-`/`*` and `1.`
 * list items, and paragraphs (consecutive lines join with a space; a blank line ends one). Anything else stays text.
 */
fun parseAnswerMarkdown(text: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraph = mutableListOf<String>()

    fun flush() {
        if (paragraph.isNotEmpty()) blocks += MarkdownBlock.Paragraph(parseSpans(paragraph.joinToString(" ")))
        paragraph.clear()
    }
    for (raw in text.lines()) {
        val line = raw.trimEnd()
        val heading = headingLine.matchEntire(line.trim())
        val bullet = bulletLine.matchEntire(line)
        val numbered = numberedLine.matchEntire(line)
        when {
            line.isBlank() -> {
                flush()
            }

            heading != null -> {
                flush()
                blocks += MarkdownBlock.Heading(parseSpans(heading.groupValues[1]))
            }

            // "**Term**: ..." starts with * but is not a bullet: a bullet needs the space after the marker.
            bullet != null -> {
                flush()
                blocks += MarkdownBlock.ListItem("•", parseSpans(bullet.groupValues[1]))
            }

            numbered != null -> {
                flush()
                blocks += MarkdownBlock.ListItem("${numbered.groupValues[1]}.", parseSpans(numbered.groupValues[2]))
            }

            else -> {
                paragraph += line.trim()
            }
        }
    }
    flush()
    return blocks
}

/** Splits on `**`; an unmatched opener stays as literal text. */
internal fun parseSpans(text: String): List<MarkdownSpan> {
    val parts = text.split("**")
    if (parts.size < 3) return if (text.isEmpty()) emptyList() else listOf(MarkdownSpan(text))
    val pairs = (parts.size - 1) / 2 * 2 // parts before the last unmatched opener
    val spans = mutableListOf<MarkdownSpan>()
    for ((i, part) in parts.withIndex()) {
        if (part.isEmpty()) continue
        val bold = i % 2 == 1 && i <= pairs
        // Unmatched tail: put the literal "**" back.
        val literal = if (i % 2 == 1 && i > pairs) "**$part" else part
        spans += MarkdownSpan(literal, bold)
    }
    return mergeNeighbours(spans)
}

private fun mergeNeighbours(spans: List<MarkdownSpan>): List<MarkdownSpan> {
    val out = mutableListOf<MarkdownSpan>()
    for (s in spans) {
        val last = out.lastOrNull()
        if (last != null && last.bold == s.bold) out[out.lastIndex] = last.copy(text = last.text + s.text) else out += s
    }
    return out
}

/** Where an answer sits among a recording's kept answers, newest first. */
data class AnswerPosition(
    /** 1 for the oldest, so the newest of two reads "Answer 2 of 2". */
    val number: Int,
    val total: Int,
    val earlierId: Long?,
    val laterId: Long?,
)

/** Null unless the recording has more than one kept answer and [currentId] is one of them (failed attempts don't count). */
fun answerPosition(
    answersNewestFirst: List<AiAnswer>,
    currentId: Long,
): AnswerPosition? {
    val kept = answersNewestFirst.filter { it.status != AiAnswerStatus.FAILED }
    val index = kept.indexOfFirst { it.id == currentId }
    if (kept.size < 2 || index < 0) return null
    return AnswerPosition(
        number = kept.size - index,
        total = kept.size,
        earlierId = kept.getOrNull(index + 1)?.id,
        laterId = kept.getOrNull(index - 1)?.id,
    )
}
