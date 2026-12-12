package app.glose.data

import app.glose.data.db.RecordingDao
import app.glose.data.db.RecordingEntity
import app.glose.data.db.SegmentDao
import app.glose.data.db.toDomain
import app.glose.data.db.toEntity
import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.model.SpeakerStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Audio file path relative to the app's files directory. */
fun audioPathFor(recordingId: Long): String = "recordings/$recordingId.m4a"

@Singleton
class RecordingRepository
    @Inject
    constructor(
        private val recordingDao: RecordingDao,
        private val segmentDao: SegmentDao,
    ) {
        fun observeRecordings(): Flow<List<Recording>> = recordingDao.observeAll().map { list -> list.map { it.toDomain() } }

        fun observeRecording(id: Long): Flow<Recording?> = recordingDao.observe(id).map { it?.toDomain() }

        suspend fun getRecording(id: Long): Recording? = recordingDao.get(id)?.toDomain()

        /** Inserts a new recording in status RECORDING and returns its id. */
        suspend fun create(
            modeId: Long,
            vocabulary: String,
            createdAt: Long,
        ): Long =
            recordingDao.insertWithAudioPath(
                RecordingEntity(
                    createdAt = createdAt,
                    durationMs = 0,
                    audioPath = "",
                    context = null,
                    modeId = modeId,
                    vocabulary = vocabulary,
                    status = RecordingStatus.RECORDING,
                    progress = 0,
                    transcribedUntilMs = 0,
                    failureReason = null,
                    speakerStatus = SpeakerStatus.NONE,
                ),
            )

        suspend fun update(recording: Recording) = recordingDao.update(recording.toEntity())

        /** Segments go with the recording (cascade). */
        suspend fun delete(id: Long) = recordingDao.delete(id)

        fun observeSegments(recordingId: Long): Flow<List<Segment>> =
            segmentDao.observeForRecording(recordingId).map { list -> list.map { it.toDomain() } }

        suspend fun getSegments(recordingId: Long): List<Segment> = segmentDao.getForRecording(recordingId).map { it.toDomain() }

        suspend fun saveChunk(
            recordingId: Long,
            segments: List<Segment>,
            transcribedUntilMs: Long,
            progress: Int,
        ) {
            val entities = segments.map { it.toEntity().copy(id = 0, recordingId = recordingId) }
            segmentDao.saveChunk(recordingId, entities, transcribedUntilMs, progress)
        }
    }
