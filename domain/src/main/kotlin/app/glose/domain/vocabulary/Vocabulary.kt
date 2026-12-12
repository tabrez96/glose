package app.glose.domain.vocabulary

/**
 * Splits the stored vocabulary (comma- or newline-separated) into terms, trimmed, blanks dropped,
 * case-insensitive duplicates removed keeping the first spelling, order kept.
 */
fun parseVocabulary(raw: String): List<String> =
    raw
        .split(Regex("[,\\n]"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
