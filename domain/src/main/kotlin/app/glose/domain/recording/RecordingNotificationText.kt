package app.glose.domain.recording

import app.glose.domain.time.formatElapsed

/** "Recording · 00:04", "Paused · 00:04" or "Paused for a phone call · 00:04". */
fun recordingNotificationTitle(
    paused: Boolean,
    elapsedMs: Long,
    pauseReason: PauseReason? = null,
): String {
    val label =
        when {
            !paused -> "Recording"
            pauseReason == PauseReason.CALL -> "Paused for a phone call"
            else -> "Paused"
        }
    return "$label · ${formatElapsed(elapsedMs)}"
}

fun recordingNotificationText(modeName: String): String = "$modeName mode. Tap to add what it's about."

/** Same sentence as the consent sheet shown before the first recording. */
const val CONSENT_REMINDER_NOTIFICATION_TEXT = "Ask the people you're with before recording them. The rules depend on where you are."
