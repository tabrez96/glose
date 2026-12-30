package app.glose.domain.transcript

import app.glose.domain.model.Recording
import app.glose.domain.model.Segment
import app.glose.domain.model.Speaker
import app.glose.domain.model.SpeechModel
import app.glose.domain.model.label
import app.glose.domain.recordings.formatDuration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/** The segment playing at [positionMs]: starts at or before it and ends after it; null between segments. */
fun segmentAt(
    segments: List<Segment>,
    positionMs: Long,
): Segment? = segments.lastOrNull { it.startMs <= positionMs && positionMs < it.endMs }

/** "About N minutes left." from the audio still to transcribe and the model's speed; at least one minute. */
fun timeLeftText(
    durationMs: Long,
    transcribedUntilMs: Long,
    model: SpeechModel,
): String {
    val remainingAudio = (durationMs - transcribedUntilMs).coerceAtLeast(0)
    val processingMs = remainingAudio * model.minutesPerHour / 60
    val minutes = max(1L, ceil(processingMs / 60_000.0).toLong())
    return if (minutes == 1L) "About 1 minute left." else "About $minutes minutes left."
}

/** "Today 10:15 · 48 min", or "3 Dec 10:15 · 48 min" (with the year when it is not this year). */
fun transcriptMeta(
    recording: Recording,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
): String {
    val created = Instant.ofEpochMilli(recording.createdAt).atZone(zone)
    val today = now.atZone(zone)
    val day =
        when {
            created.toLocalDate() == today.toLocalDate() -> "Today ${created.format(DateTimeFormatter.ofPattern("HH:mm", locale))}"
            created.year == today.year -> created.format(DateTimeFormatter.ofPattern("d MMM HH:mm", locale))
            else -> created.format(DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", locale))
        }
    return "$day · ${formatDuration(recording.durationMs)}"
}

/** Plain text to share: the title, then one paragraph per segment, separated by blank lines. */
fun exportText(
    title: String,
    texts: List<String>,
): String = (listOf(title) + texts.map { it.trim() }.filter { it.isNotEmpty() }).joinToString("\n\n")

/** Text to share with speakers: the title, a blank line, then one "Name (role): text" line per segment. */
fun exportText(
    title: String,
    speakers: List<Speaker>,
    segments: List<Segment>,
): String {
    val byId = speakers.associateBy { it.id }
    val lines =
        segments
            .sortedBy { it.startMs }
            .mapNotNull { segment ->
                val text = segment.text.trim()
                if (text.isEmpty()) return@mapNotNull null
                val speaker = segment.speakerId?.let { byId[it] }
                if (speaker == null) text else "${speaker.label()}: $text"
            }
    return if (lines.isEmpty()) title else title + "\n\n" + lines.joinToString("\n")
}
