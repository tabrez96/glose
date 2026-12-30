package app.glose.domain.recording

import app.glose.domain.time.formatElapsed

/** What the Quick Settings tile shows: [active] is true while a recording exists (running or paused). */
data class TileModel(
    val active: Boolean,
    val subtitle: String,
)

fun tileModel(
    state: RecordingState,
    nowMs: Long,
): TileModel =
    when (state) {
        RecordingState.Idle -> {
            TileModel(active = false, subtitle = "Tap to record")
        }

        is RecordingState.Active -> {
            val elapsed = formatElapsed(state.elapsedMs(nowMs))
            TileModel(active = true, subtitle = if (state.paused) "Paused · $elapsed" else "$elapsed · tap to stop")
        }
    }
