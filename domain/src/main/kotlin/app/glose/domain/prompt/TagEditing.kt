package app.glose.domain.prompt

val ALL_TAGS = listOf(CONTEXT_TAG, SPEAKERS_TAG, TRANSCRIPT_TAG)

private val TAG_REGEX = Regex("""\{\{(context|speakers|transcript)\}\}""")

private const val THIN_SPACE = '\u2009'

/** "{{context}}" -> "context": the word shown on the tag and its insert button. */
fun tagLabel(tag: String): String = tag.removePrefix("{{").removeSuffix("}}")

/** Character ranges (end exclusive) of every known tag in [text], in order. */
fun tagRanges(text: String): List<IntRange> = TAG_REGEX.findAll(text).map { it.range.first until it.range.last + 1 }.toList()

/**
 * Same length as [text]; the braces of each tag become U+2009 (thin space), so the tag reads as a padded word.
 * Same length means the visual transformation can use OffsetMapping.Identity.
 */
fun tagDisplayText(text: String): String {
    val chars = text.toCharArray()
    for (range in tagRanges(text)) {
        chars[range.first] = THIN_SPACE
        chars[range.first + 1] = THIN_SPACE
        chars[range.last] = THIN_SPACE
        chars[range.last - 1] = THIN_SPACE
    }
    return String(chars)
}

data class TextSelection(
    val start: Int,
    val end: Int,
)

/** A collapsed cursor strictly inside a tag selects the whole tag (tags behave as one unit). Otherwise unchanged. */
fun snapToTag(
    text: String,
    selection: TextSelection,
): TextSelection {
    if (selection.start != selection.end) return selection
    val inside = tagRanges(text).firstOrNull { selection.start > it.first && selection.start < it.last + 1 } ?: return selection
    return TextSelection(inside.first, inside.last + 1)
}

data class TagEdit(
    val text: String,
    val selection: TextSelection,
)

/**
 * Tag already present: text unchanged, its first occurrence becomes the selection (so you can find and move it).
 * Missing: replaces the selection with the tag, adding one space before it when the previous char exists and is
 * not whitespace, and one space after it when the next char exists and is not whitespace. Cursor goes right after
 * the inserted tag (after the added trailing space, if any). Selection values are clamped to 0..text.length first.
 */
fun insertTag(
    text: String,
    selection: TextSelection,
    tag: String,
): TagEdit {
    val existing = text.indexOf(tag)
    if (existing >= 0) return TagEdit(text, TextSelection(existing, existing + tag.length))
    val a = selection.start.coerceIn(0, text.length)
    val b = selection.end.coerceIn(0, text.length)
    val start = minOf(a, b)
    val end = maxOf(a, b)
    val before = text.substring(0, start)
    val after = text.substring(end)
    val leading = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
    val trailing = if (after.isNotEmpty() && !after.first().isWhitespace()) " " else ""
    val inserted = leading + tag + trailing
    val cursor = before.length + inserted.length
    return TagEdit(before + inserted + after, TextSelection(cursor, cursor))
}
