package app.glose.domain.time

/** Formats an elapsed time as `mm:ss` below one hour and `h:mm:ss` from one hour on. */
fun formatElapsed(elapsedMs: Long): String {
    require(elapsedMs >= 0) { "elapsedMs must not be negative: $elapsedMs" }
    val totalSeconds = elapsedMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val mmss = "${minutes.twoDigits()}:${seconds.twoDigits()}"
    return if (hours > 0) "$hours:$mmss" else mmss
}

/** Elapsed time for screen readers: "12 minutes 47 seconds", "1 hour 2 minutes", "1 second", "0 seconds". */
fun spokenElapsed(elapsedMs: Long): String {
    require(elapsedMs >= 0) { "elapsedMs must not be negative: $elapsedMs" }
    val totalSeconds = elapsedMs / 1000
    val parts =
        listOf(
            totalSeconds / 3600 to "hour",
            (totalSeconds % 3600) / 60 to "minute",
            totalSeconds % 60 to "second",
        ).filter { it.first > 0 }.map { (n, unit) -> if (n == 1L) "1 $unit" else "$n ${unit}s" }
    return parts.joinToString(" ").ifEmpty { "0 seconds" }
}

private fun Long.twoDigits(): String = toString().padStart(2, '0')

/** Transcript timestamp, `[mm:ss]` (or `[h:mm:ss]` from one hour on). */
fun formatTimestamp(startMs: Long): String = "[${formatElapsed(startMs)}]"
