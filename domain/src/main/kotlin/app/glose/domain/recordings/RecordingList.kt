package app.glose.domain.recordings

import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.vocabulary.highlightRanges
import app.glose.domain.vocabulary.parseVocabulary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class DateGroup { TODAY, THIS_WEEK, EARLIER }

enum class CardStatus { RECORDING, PAUSED, TRANSCRIBING, READY, FAILED }

data class RecordingCard(
    val id: Long,
    val title: String,
    val meta: String,
    val status: CardStatus,
    /** 0..100, shown while transcribing. */
    val progress: Int,
    /** Ready recordings only. */
    val excerpt: String?,
    val words: List<String>,
    /** Unnamed voices to name; > 0 shows the violet chip instead of Ready. */
    val newVoices: Int = 0,
)

/** Speakers of one recording and how many of them have no name yet. */
data class SpeakerTally(
    val total: Int,
    val unnamed: Int,
)

fun speakerCountText(total: Int): String? =
    when {
        total <= 0 -> null
        total == 1 -> "1 speaker"
        else -> "$total speakers"
    }

fun newVoicesText(count: Int): String = if (count == 1) "Name 1 new voice" else "Name $count new voices"

data class RecordingSection(
    val group: DateGroup,
    val cards: List<RecordingCard>,
)

fun dateGroup(
    createdAt: Long,
    now: Instant,
    zone: ZoneId,
): DateGroup {
    val created = Instant.ofEpochMilli(createdAt).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(created, now.atZone(zone).toLocalDate())
    return when {
        days <= 0 -> DateGroup.TODAY
        days < 7 -> DateGroup.THIS_WEEK
        else -> DateGroup.EARLIER
    }
}

fun formatDuration(durationMs: Long): String {
    val minutes = durationMs / 60_000
    return when {
        minutes < 1 -> "< 1 min"
        minutes < 60 -> "$minutes min"
        else -> "${minutes / 60} h ${(minutes % 60).toString().padStart(2, '0')} min"
    }
}

fun cardStatus(status: RecordingStatus): CardStatus =
    when (status) {
        RecordingStatus.RECORDING -> CardStatus.RECORDING
        RecordingStatus.PAUSED -> CardStatus.PAUSED
        RecordingStatus.QUEUED, RecordingStatus.TRANSCRIBING -> CardStatus.TRANSCRIBING
        RecordingStatus.READY -> CardStatus.READY
        RecordingStatus.FAILED -> CardStatus.FAILED
    }

private fun format(
    pattern: String,
    createdAt: Long,
    zone: ZoneId,
    locale: Locale,
): String = DateTimeFormatter.ofPattern(pattern, locale).withZone(zone).format(Instant.ofEpochMilli(createdAt))

/** The context line if there is one, else the date and time. */
fun recordingTitle(
    recording: Recording,
    zone: ZoneId,
    locale: Locale,
): String {
    val context = recording.context?.trim()
    return if (context.isNullOrEmpty()) format("EEE d MMM, HH:mm", recording.createdAt, zone, locale) else context
}

private fun timeLabel(
    recording: Recording,
    group: DateGroup,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
): String =
    when (group) {
        DateGroup.TODAY -> {
            format("HH:mm", recording.createdAt, zone, locale)
        }

        DateGroup.THIS_WEEK -> {
            format("EEE", recording.createdAt, zone, locale)
        }

        DateGroup.EARLIER -> {
            val sameYear =
                Instant.ofEpochMilli(recording.createdAt).atZone(zone).year == now.atZone(zone).year
            format(if (sameYear) "d MMM" else "d MMM yyyy", recording.createdAt, zone, locale)
        }
    }

/** A short quote around the first vocabulary word found in the segments, or null. */
fun excerpt(
    segmentTexts: List<String>,
    words: Collection<String>,
    maxChars: Int = 60,
): String? {
    val chosen = segmentTexts.firstOrNull { highlightRanges(it, words).isNotEmpty() } ?: return null
    val text = chosen.trim()
    val first = highlightRanges(text, words).firstOrNull() ?: return null
    val start = maxOf(0, first.first - 20)
    val end = minOf(text.length, start + maxChars)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < text.length) "…" else ""
    return "“$prefix${text.substring(start, end).trim()}$suffix”"
}

/** Filters by [query] (title or transcript match), maps to cards and groups them by date. */
fun buildSections(
    recordings: List<Recording>,
    modeNames: Map<Long, String>,
    excerpts: Map<Long, String>,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
    query: String = "",
    transcriptMatches: Set<Long> = emptySet(),
    speakerTallies: Map<Long, SpeakerTally> = emptyMap(),
): List<RecordingSection> {
    val needle = query.trim()
    val cards =
        recordings
            .filter {
                query.isBlank() ||
                    recordingTitle(it, zone, locale).contains(needle, ignoreCase = true) ||
                    it.id in transcriptMatches
            }.map { it to dateGroup(it.createdAt, now, zone) }
    return DateGroup.entries.mapNotNull { group ->
        val inGroup =
            cards.filter { it.second == group }.map { (recording, _) ->
                val status = cardStatus(recording.status)
                val tally = speakerTallies[recording.id]
                RecordingCard(
                    id = recording.id,
                    title = recordingTitle(recording, zone, locale),
                    meta =
                        listOfNotNull(
                            timeLabel(recording, group, now, zone, locale),
                            formatDuration(recording.durationMs),
                            modeNames[recording.modeId],
                            speakerCountText(tally?.total ?: 0),
                        ).joinToString(" · "),
                    status = status,
                    progress = recording.progress,
                    excerpt = if (status == CardStatus.READY) excerpts[recording.id] else null,
                    words = parseVocabulary(recording.vocabulary),
                    newVoices =
                        if (status == CardStatus.READY && recording.speakerStatus == SpeakerStatus.NEEDS_NAMES) {
                            tally?.unnamed ?: 0
                        } else {
                            0
                        },
                )
            }
        if (inGroup.isEmpty()) null else RecordingSection(group, inGroup)
    }
}
