package app.glose.domain.recording

import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.recordings.recordingTitle
import java.time.ZoneId
import java.util.Locale

/** What the home-screen widgets show. */
sealed interface WidgetModel {
    /** [subtitle] is "Last: <title> · <status>", or "Tap to record" when there are no recordings. */
    data class Idle(
        val subtitle: String,
    ) : WidgetModel

    /** [chronometerBaseMs] is on the elapsed clock (SystemClock.elapsedRealtime); the timer shows now minus it. */
    data class Recording(
        val chronometerBaseMs: Long,
    ) : WidgetModel

    /** A paused recording: [elapsedMs] is fixed, so it is shown as static text, not derived from the clock. */
    data class Paused(
        val elapsedMs: Long,
    ) : WidgetModel
}

fun recordingStatusLabel(
    status: RecordingStatus,
    progress: Int,
): String =
    when (status) {
        RecordingStatus.RECORDING -> "Recording"
        RecordingStatus.PAUSED -> "Paused"
        RecordingStatus.QUEUED, RecordingStatus.TRANSCRIBING -> "Transcribing $progress%"
        RecordingStatus.READY -> "Ready"
        RecordingStatus.FAILED -> "Failed"
    }

fun widgetModel(
    state: RecordingState,
    last: Recording?,
    nowMs: Long,
    zone: ZoneId,
    locale: Locale,
): WidgetModel =
    when (state) {
        RecordingState.Idle -> {
            WidgetModel.Idle(
                if (last == null) {
                    "Tap to record"
                } else {
                    "Last: ${recordingTitle(last, zone, locale)} · ${recordingStatusLabel(last.status, last.progress)}"
                },
            )
        }

        is RecordingState.Active -> {
            val running = state.runningSinceMs
            if (running != null) {
                WidgetModel.Recording(running - state.accumulatedMs)
            } else {
                WidgetModel.Paused(state.accumulatedMs)
            }
        }
    }
