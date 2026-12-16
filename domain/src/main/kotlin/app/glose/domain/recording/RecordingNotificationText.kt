package app.glose.domain.recording

import app.glose.domain.time.formatElapsed

/** "Recording · 00:04" or "Paused · 00:04". */
fun recordingNotificationTitle(
    paused: Boolean,
    elapsedMs: Long,
): String = "${if (paused) "Paused" else "Recording"} · ${formatElapsed(elapsedMs)}"

fun recordingNotificationText(modeName: String): String = "$modeName mode. Tap to add what it's about."
