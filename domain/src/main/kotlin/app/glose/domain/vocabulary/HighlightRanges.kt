package app.glose.domain.vocabulary

/**
 * Finds the whole-word, case-insensitive occurrences of [words] in [text].
 * Overlapping or touching ranges are merged; the result is sorted by start.
 */
fun highlightRanges(
    text: String,
    words: Collection<String>,
): List<IntRange> {
    val found = mutableListOf<IntRange>()
    for (raw in words) {
        val word = raw.trim()
        if (word.isEmpty()) continue
        var start = text.indexOf(word, 0, ignoreCase = true)
        while (start >= 0) {
            val end = start + word.length
            val beforeOk = start == 0 || !text[start - 1].isLetterOrDigit()
            val afterOk = end == text.length || !text[end].isLetterOrDigit()
            if (beforeOk && afterOk) found += start until end
            start = text.indexOf(word, start + 1, ignoreCase = true)
        }
    }
    val merged = mutableListOf<IntRange>()
    for (range in found.sortedBy { it.first }) {
        val last = merged.lastOrNull()
        if (last != null && range.first <= last.last + 1) {
            merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
        } else {
            merged += range
        }
    }
    return merged
}
