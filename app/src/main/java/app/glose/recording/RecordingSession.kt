package app.glose.recording

import app.glose.data.AppFilesDir
import app.glose.data.RecordingRepository
import app.glose.domain.model.RecordingStatus
import app.glose.domain.recording.PauseReason
import app.glose.domain.recording.RecordingState
import app.glose.transcription.TranscriptionScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** Monotonic milliseconds (SystemClock.elapsedRealtime in the app); unaffected by wall-clock changes. */
fun interface ElapsedClock {
    fun nowMs(): Long
}

@Singleton
class RecordingSession
    @Inject
    constructor(
        private val recorder: RecorderController,
        private val recordings: RecordingRepository,
        private val scheduler: TranscriptionScheduler,
        private val elapsedClock: ElapsedClock,
        private val clock: Clock,
        @param:AppFilesDir private val filesDir: File,
    ) {
        private val mutex = Mutex()
        private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
        val state: StateFlow<RecordingState> = _state.asStateFlow()

        /** Returns false when a recording is already running or the microphone can't be opened. */
        suspend fun start(
            modeId: Long,
            modeName: String,
            vocabulary: String,
        ): Boolean =
            mutex.withLock {
                if (_state.value is RecordingState.Active) return@withLock false
                val id = recordings.create(modeId, vocabulary, clock.millis())
                val recording = recordings.getRecording(id)!!
                val file = File(filesDir, recording.audioPath)
                withContext(Dispatchers.IO) { file.parentFile?.mkdirs() }
                try {
                    recorder.start(file)
                } catch (e: Exception) {
                    recordings.delete(id)
                    return@withLock false
                }
                _state.value = RecordingState.Active(id, modeName, accumulatedMs = 0, runningSinceMs = elapsedClock.nowMs())
                true
            }

        suspend fun pause(reason: PauseReason = PauseReason.USER) =
            mutex.withLock {
                val active = _state.value as? RecordingState.Active ?: return@withLock
                if (active.paused) return@withLock
                recorder.pause()
                _state.value = active.paused(elapsedClock.nowMs(), reason)
                recordings.setStatus(active.recordingId, RecordingStatus.PAUSED)
            }

        suspend fun resume() =
            mutex.withLock {
                val active = _state.value as? RecordingState.Active ?: return@withLock
                if (!active.paused) return@withLock
                recorder.resume()
                _state.value = active.resumed(elapsedClock.nowMs())
                recordings.setStatus(active.recordingId, RecordingStatus.RECORDING)
            }

        suspend fun stop() =
            mutex.withLock {
                val active = _state.value as? RecordingState.Active ?: return@withLock
                val durationMs = active.elapsedMs(elapsedClock.nowMs())
                val saved =
                    try {
                        recorder.stop()
                        true
                    } catch (e: RuntimeException) {
                        false
                    }
                if (saved) {
                    recordings.setDurationAndStatus(active.recordingId, durationMs, RecordingStatus.QUEUED)
                    scheduler.enqueue(active.recordingId)
                } else {
                    recordings.delete(active.recordingId)
                }
                _state.value = RecordingState.Idle
            }

        /** Shows a newly chosen mode in the notification; does nothing while idle. */
        suspend fun updateModeName(name: String) =
            mutex.withLock {
                val active = _state.value as? RecordingState.Active ?: return@withLock
                _state.value = active.copy(modeName = name)
            }

        /** Current input level 0..1; 0 while idle or paused. */
        fun level(): Float {
            val active = _state.value as? RecordingState.Active ?: return 0f
            if (active.paused) return 0f
            return (recorder.maxAmplitude() / 32_767f).coerceIn(0f, 1f)
        }
    }
