package app.glose.domain.recording

const val LEVEL_BARS = 24

/** One line, trimmed; blank becomes null (no context). */
fun normaliseContext(raw: String): String? = raw.replace('\n', ' ').trim().ifEmpty { null }

/** Appends [level] (clamped to 0..1) and keeps the last [size] values. */
fun pushLevel(
    levels: List<Float>,
    level: Float,
    size: Int = LEVEL_BARS,
): List<Float> = (levels + level.coerceIn(0f, 1f)).takeLast(size)

/** What TalkBack announces when the state changes: "Recording", "Paused" or "Paused for a phone call". */
fun recordingStatusAnnouncement(
    paused: Boolean,
    reason: PauseReason?,
): String =
    when {
        !paused -> "Recording"
        reason == PauseReason.CALL -> "Paused for a phone call"
        else -> "Paused"
    }
