package app.glose.speakers

import app.glose.data.AppFilesDir
import app.glose.data.RecordingRepository
import app.glose.data.SpeakerRepository
import app.glose.data.model.ModelRepository
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.speakers.SpeakerClustering
import app.glose.domain.speakers.TimedSegment
import app.glose.transcription.AudioDecoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

enum class DiarizeOutcome { DONE, WAIT_FOR_MODEL, FAILED }

/** Works out who spoke when: one voice embedding per segment, clustered into speakers. */
@Singleton
class Diarizer
    @Inject
    constructor(
        private val extractors: Provider<EmbeddingExtractor>,
        private val decoder: AudioDecoder,
        private val recordings: RecordingRepository,
        private val speakers: SpeakerRepository,
        private val models: ModelRepository,
        @param:AppFilesDir private val filesDir: File,
    ) {
        // One analysis at a time, like transcription.
        private val mutex = Mutex()

        suspend fun run(recordingId: Long): DiarizeOutcome =
            mutex.withLock {
                val recording = recordings.getRecording(recordingId)
                // NEEDS_NAMES and NAMED are never redone: that would throw away the names. ANALYSING is a killed run.
                if (recording == null ||
                    recording.status != RecordingStatus.READY ||
                    recording.speakerStatus == SpeakerStatus.NEEDS_NAMES ||
                    recording.speakerStatus == SpeakerStatus.NAMED
                ) {
                    return@withLock DiarizeOutcome.DONE
                }
                if (!models.isSpeakerModelDownloaded()) {
                    models.downloadSpeakerModel()
                    return@withLock DiarizeOutcome.WAIT_FOR_MODEL
                }
                val audio = File(filesDir, recording.audioPath)
                if (!audio.isFile) {
                    speakers.setStatus(recordingId, SpeakerStatus.NONE)
                    return@withLock DiarizeOutcome.FAILED
                }
                speakers.setStatus(recordingId, SpeakerStatus.ANALYSING)
                val segments = recordings.getSegments(recordingId).map { TimedSegment(it.id, it.startMs, it.endMs) }
                val extractor = extractors.get()
                try {
                    try {
                        withContext(Dispatchers.IO) { extractor.load(models.speakerModelFile().path) }
                    } catch (e: EmbeddingException) {
                        speakers.setStatus(recordingId, SpeakerStatus.NONE)
                        return@withLock DiarizeOutcome.FAILED
                    }
                    val embeddings = HashMap<Long, FloatArray>()
                    for (segment in segments.filter { SpeakerClustering.needsEmbedding(it) }) {
                        currentCoroutineContext().ensureActive()
                        embed(extractor, audio, segment)?.let { embeddings[segment.id] = it }
                    }
                    speakers.saveClusters(recordingId, SpeakerClustering.cluster(segments, embeddings))
                    DiarizeOutcome.DONE
                } finally {
                    extractor.release()
                }
            }

        /** The segment's embedding, or null when it can't be computed; clustering then attaches it to a neighbour. */
        private suspend fun embed(
            extractor: EmbeddingExtractor,
            audio: File,
            segment: TimedSegment,
        ): FloatArray? =
            try {
                withContext(Dispatchers.IO) { extractor.embed(decoder.decodeRange(audio, segment.startMs, segment.endMs)) }
            } catch (e: CancellationException) {
                // A CancellationException is an IllegalStateException; a stopped worker is not a bad segment.
                throw e
            } catch (e: EmbeddingException) {
                null
            } catch (e: IOException) {
                null
            } catch (e: IllegalStateException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
    }
