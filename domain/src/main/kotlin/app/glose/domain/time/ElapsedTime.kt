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

private fun Long.twoDigits(): String = toString().padStart(2, '0')

/** Transcript timestamp, `[mm:ss]` (or `[h:mm:ss]` from one hour on). */
fun formatTimestamp(startMs: Long): String = "[${formatElapsed(startMs)}]"
