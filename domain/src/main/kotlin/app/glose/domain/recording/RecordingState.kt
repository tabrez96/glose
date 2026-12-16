package app.glose.domain.recording

sealed interface RecordingState {
    data object Idle : RecordingState

    /** [runningSinceMs] is a monotonic timestamp while recording and null while paused. */
    data class Active(
        val recordingId: Long,
        val modeName: String,
        val accumulatedMs: Long,
        val runningSinceMs: Long?,
    ) : RecordingState {
        val paused: Boolean get() = runningSinceMs == null

        fun elapsedMs(nowMs: Long): Long = accumulatedMs + (runningSinceMs?.let { (nowMs - it).coerceAtLeast(0) } ?: 0)

        fun paused(nowMs: Long): Active = if (paused) this else copy(accumulatedMs = elapsedMs(nowMs), runningSinceMs = null)

        fun resumed(nowMs: Long): Active = if (paused) copy(runningSinceMs = nowMs) else this
    }
}
