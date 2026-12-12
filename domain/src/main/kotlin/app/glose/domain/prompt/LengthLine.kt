package app.glose.domain.prompt

import app.glose.domain.model.Segment

/** Words separated by whitespace. */
fun countWords(text: String): Int = text.split(Regex("\\s+")).count { it.isNotEmpty() }

fun transcriptWordCount(segments: List<Segment>): Int = segments.sumOf { countWords(it.text) }

/** S05 length line, e.g. "48 min transcript · about 9,400 words". */
fun lengthLine(
    durationMs: Long,
    wordCount: Int,
): String {
    require(durationMs >= 0) { "durationMs must not be negative: $durationMs" }
    require(wordCount >= 0) { "wordCount must not be negative: $wordCount" }
    val minutes = maxOf(1L, (durationMs + 30_000) / 60_000)
    val words =
        when {
            wordCount == 1 -> "1 word"
            wordCount < 1000 -> "$wordCount words"
            else -> "about ${withCommas((wordCount + 50) / 100 * 100)} words"
        }
    return "$minutes min transcript · $words"
}

private fun withCommas(n: Int): String =
    n
        .toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()
