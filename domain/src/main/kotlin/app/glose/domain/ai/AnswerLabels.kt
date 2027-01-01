package app.glose.domain.ai

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "today 10:52" for the current day, else "12 Mar 10:52". */
fun answerTime(
    createdAt: Long,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
): String {
    val at = Instant.ofEpochMilli(createdAt).atZone(zone)
    val time = DateTimeFormatter.ofPattern("HH:mm", locale).format(at)
    return if (at.toLocalDate() == now.atZone(zone).toLocalDate()) {
        "today $time"
    } else {
        DateTimeFormatter.ofPattern("d MMM", locale).format(at) + " " + time
    }
}

fun answersCountText(count: Int): String = if (count == 1) "1 AI answer" else "$count AI answers"
