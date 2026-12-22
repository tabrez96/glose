package app.glose.transcription

import app.glose.data.AppFilesDir
import app.glose.data.RecordingRepository
import app.glose.data.SettingsRepository
import app.glose.data.model.ModelRepository
import app.glose.domain.audio.ChunkPlanner
import app.glose.domain.audio.EnergyProfileBuilder
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.transcription.remainingChunks
import app.glose.domain.transcription.transcriptionProgress
import app.glose.domain.transcription.whisperInitialPrompt
import app.glose.whisper.WhisperCancelledException
import app.glose.whisper.WhisperEngine
import app.glose.whisper.WhisperException
import app.glose.whisper.WhisperSegment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

enum class TranscribeOutcome { DONE, WAIT_FOR_MODEL, FAILED }

/** Failure reasons stored on the recording and shown on S04. */
object FailureReason {
    const val AUDIO_MISSING = "The audio file is missing."
    const val AUDIO_UNREADABLE = "The audio could not be read."
    const val MODEL_UNLOADABLE = "The speech model could not be loaded."
    const val TRANSCRIPTION_FAILED = "Transcription failed."
}

private class TranscriptionFailure(
    val reason: String,
) : Exception(reason)

@Singleton
class Transcriber
    @Inject
    constructor(
        private val engines: Provider<WhisperEngine>,
        private val decoder: AudioDecoder,
        private val recordings: RecordingRepository,
        private val settings: SettingsRepository,
        private val models: ModelRepository,
        @param:AppFilesDir private val filesDir: File,
    ) {
        // One transcription at a time: two whisper models at once would not fit in memory.
        private val mutex = Mutex()

        /** Transcribes from the recording's resume point. [onProgress] gets the percent after each step. */
        suspend fun run(
            recordingId: Long,
            onProgress: suspend (Int) -> Unit,
        ): TranscribeOutcome =
            mutex.withLock {
                val recording = recordings.getRecording(recordingId)
                if (recording == null || recording.status !in RUNNABLE) return@withLock TranscribeOutcome.DONE
                val current = settings.settings.first()
                val model = current.speechModel
                if (!models.isDownloaded(model)) return@withLock TranscribeOutcome.WAIT_FOR_MODEL
                val audio = File(filesDir, recording.audioPath)
                if (!audio.isFile) {
                    recordings.failTranscription(recordingId, FailureReason.AUDIO_MISSING)
                    return@withLock TranscribeOutcome.FAILED
                }
                recordings.startTranscription(recordingId)
                onProgress(recording.progress)

                val engine = engines.get()
                try {
                    try {
                        withContext(Dispatchers.IO) { engine.load(models.modelFile(model).path) }
                    } catch (e: WhisperException) {
                        throw TranscriptionFailure(FailureReason.MODEL_UNLOADABLE)
                    }
                    val (durationMs, plan) = readAudio { planChunks(audio) }
                    val chunks = remainingChunks(plan, recording.transcribedUntilMs)
                    val prompt = whisperInitialPrompt(recording.vocabulary, current.globalVocabulary)
                    for (chunk in chunks) {
                        val pcm = readAudio { withContext(Dispatchers.IO) { decoder.decodeRange(audio, chunk.startMs, chunk.endMs) } }
                        val found =
                            try {
                                transcribeCancellable(engine, pcm, prompt)
                            } catch (e: WhisperCancelledException) {
                                throw CancellationException("Transcription stopped")
                            } catch (e: WhisperException) {
                                throw TranscriptionFailure(FailureReason.TRANSCRIPTION_FAILED)
                            }
                        val segments =
                            found.map {
                                val start = (chunk.startMs + it.startMs).coerceAtMost(chunk.endMs)
                                val end = (chunk.startMs + it.endMs).coerceIn(start, chunk.endMs)
                                Segment(0, recordingId, start, end, it.text, null, false)
                            }
                        val progress = transcriptionProgress(chunk.endMs, durationMs)
                        recordings.saveChunk(recordingId, segments, chunk.endMs, progress)
                        onProgress(progress)
                    }
                    recordings.finishTranscription(recordingId)
                    onProgress(100)
                    TranscribeOutcome.DONE
                } catch (e: TranscriptionFailure) {
                    recordings.failTranscription(recordingId, e.reason)
                    TranscribeOutcome.FAILED
                } finally {
                    engine.release()
                }
            }

        /** The duration and the chunk plan. The plan is the same for the same file, so a resumed run cuts alike. */
        private suspend fun planChunks(audio: File) =
            withContext(Dispatchers.IO) {
                val durationMs = decoder.durationMs(audio)
                val energy = EnergyProfileBuilder()
                decoder.decode(audio, 0, durationMs) {
                    ensureActive()
                    energy.add(it)
                }
                durationMs to ChunkPlanner.plan(durationMs, energy.build())
            }

        private suspend fun <T> readAudio(block: suspend () -> T): T =
            try {
                block()
            } catch (e: CancellationException) {
                // A CancellationException is an IllegalStateException; a stopped worker is not an unreadable file.
                throw e
            } catch (e: IOException) {
                throw TranscriptionFailure(FailureReason.AUDIO_UNREADABLE)
            } catch (e: IllegalStateException) {
                throw TranscriptionFailure(FailureReason.AUDIO_UNREADABLE)
            } catch (e: IllegalArgumentException) {
                throw TranscriptionFailure(FailureReason.AUDIO_UNREADABLE)
            }

        /** Runs the blocking native call, and aborts it if the worker is stopped meanwhile. */
        private suspend fun transcribeCancellable(
            engine: WhisperEngine,
            pcm: FloatArray,
            prompt: String,
        ): List<WhisperSegment> =
            coroutineScope {
                // Cancelled with the worker, or after the call returns; cancel() with nothing running does nothing.
                val watcher =
                    launch(start = CoroutineStart.UNDISPATCHED) {
                        try {
                            awaitCancellation()
                        } finally {
                            engine.cancel()
                        }
                    }
                try {
                    withContext(Dispatchers.IO) { engine.transcribe(pcm, prompt) }
                } finally {
                    watcher.cancel()
                }
            }

        private companion object {
            val RUNNABLE = setOf(RecordingStatus.QUEUED, RecordingStatus.TRANSCRIBING, RecordingStatus.FAILED)
        }
    }
