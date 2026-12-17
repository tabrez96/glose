package app.glose.domain.recording

enum class PauseReason { USER, CALL }

sealed interface RecordingState {
    data object Idle : RecordingState

    /**
     * [runningSinceMs] is a monotonic timestamp while recording and null while paused.
     * [pauseReason] says why it is paused; null while recording.
     */
    data class Active(
        val recordingId: Long,
        val modeName: String,
        val accumulatedMs: Long,
        val runningSinceMs: Long?,
        val pauseReason: PauseReason? = null,
    ) : RecordingState {
        val paused: Boolean get() = runningSinceMs == null

        fun elapsedMs(nowMs: Long): Long = accumulatedMs + (runningSinceMs?.let { (nowMs - it).coerceAtLeast(0) } ?: 0)

        fun paused(
            nowMs: Long,
            reason: PauseReason = PauseReason.USER,
        ): Active = if (paused) this else copy(accumulatedMs = elapsedMs(nowMs), runningSinceMs = null, pauseReason = reason)

        fun resumed(nowMs: Long): Active = if (paused) copy(runningSinceMs = nowMs, pauseReason = null) else this
    }
}
