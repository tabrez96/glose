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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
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
        @param:AppFilesDir private val filesDir: File,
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

        suspend fun updateDetails(
            id: Long,
            context: String?,
            modeId: Long,
            vocabulary: String,
        ) = recordingDao.updateDetails(id, context, modeId, vocabulary)

        suspend fun setStatus(
            id: Long,
            status: RecordingStatus,
        ) = recordingDao.setStatus(id, status)

        suspend fun setDurationAndStatus(
            id: Long,
            durationMs: Long,
            status: RecordingStatus,
        ) = recordingDao.setDurationAndStatus(id, durationMs, status)

        /**
         * Removes the audio file and then the rows (segments go by cascade). Returns false, keeping the rows so the delete can be
         * retried, when the file can't be removed.
         */
        suspend fun delete(id: Long): Boolean {
            val recording = recordingDao.get(id) ?: return true
            if (recording.audioPath.isNotBlank()) {
                val removed =
                    withContext(Dispatchers.IO) {
                        val file = File(filesDir, recording.audioPath)
                        file.delete() || !file.exists()
                    }
                if (!removed) return false
            }
            recordingDao.delete(id)
            return true
        }

        /** Ids of recordings whose transcript contains [query]; `%` and `_` match literally. */
        suspend fun recordingIdsWithText(query: String): Set<Long> {
            val escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
            return segmentDao.recordingIdsWithText(escaped).toSet()
        }

        fun observeSegments(recordingId: Long): Flow<List<Segment>> =
            segmentDao.observeForRecording(recordingId).map { list -> list.map { it.toDomain() } }

        suspend fun getSegments(recordingId: Long): List<Segment> = segmentDao.getForRecording(recordingId).map { it.toDomain() }

        /** TRANSCRIBING, and clears the reason of an earlier failure. */
        suspend fun startTranscription(id: Long) = recordingDao.setStatusAndReason(id, RecordingStatus.TRANSCRIBING, null)

        suspend fun finishTranscription(id: Long) = recordingDao.setStatusAndProgress(id, RecordingStatus.READY, 100)

        suspend fun failTranscription(
            id: Long,
            reason: String,
        ) = recordingDao.setStatusAndReason(id, RecordingStatus.FAILED, reason)

        /** Saves a corrected segment text and marks the segment edited. */
        suspend fun updateSegmentText(
            segmentId: Long,
            text: String,
        ) = segmentDao.updateText(segmentId, text)

        /** QUEUED, so a failed recording shows as transcribing again until the worker picks it up. */
        suspend fun queueTranscription(id: Long) = recordingDao.setStatus(id, RecordingStatus.QUEUED)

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
