package app.glose.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.speakers.encodeClipStarts
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SpeakerDao {
    @Insert
    abstract suspend fun insert(speaker: SpeakerEntity): Long

    @Query("DELETE FROM speaker WHERE recordingId = :recordingId")
    abstract suspend fun deleteForRecording(recordingId: Long)

    @Query("UPDATE segment SET speakerId = NULL WHERE recordingId = :recordingId")
    abstract suspend fun clearSegmentSpeakers(recordingId: Long)

    @Query("UPDATE segment SET speakerId = :speakerId WHERE id IN (:segmentIds)")
    abstract suspend fun assignSegments(
        speakerId: Long,
        segmentIds: List<Long>,
    )

    @Query("UPDATE recording SET speakerStatus = :status WHERE id = :recordingId")
    abstract suspend fun setSpeakerStatus(
        recordingId: Long,
        status: SpeakerStatus,
    )

    @Query("SELECT * FROM speaker WHERE recordingId = :recordingId ORDER BY number")
    abstract suspend fun getForRecording(recordingId: Long): List<SpeakerEntity>

    @Query("SELECT * FROM speaker WHERE recordingId = :recordingId ORDER BY number")
    abstract fun observeForRecording(recordingId: Long): Flow<List<SpeakerEntity>>

    /** Replaces the recording's speakers and segment assignments and sets its status, all at once. */
    @Transaction
    open suspend fun replaceForRecording(
        recordingId: Long,
        speakers: List<Pair<SpeakerEntity, List<Long>>>,
        status: SpeakerStatus,
    ) {
        clearSegmentSpeakers(recordingId)
        deleteForRecording(recordingId)
        for ((speaker, segmentIds) in speakers) {
            val id = insert(speaker)
            // SQLite on API 26 allows at most 999 bound parameters.
            segmentIds.chunked(500).forEach { assignSegments(id, it) }
        }
        setSpeakerStatus(recordingId, status)
    }

    @Query("UPDATE segment SET speakerId = :speakerId WHERE id = :segmentId")
    abstract suspend fun setSegmentSpeaker(
        segmentId: Long,
        speakerId: Long,
    )

    @Query("SELECT COALESCE(MAX(number), 0) FROM speaker WHERE recordingId = :recordingId")
    abstract suspend fun maxNumber(recordingId: Long): Int

    @Query(
        "SELECT recordingId, COUNT(*) AS total, " +
            "SUM(CASE WHEN name IS NULL OR TRIM(name) = '' THEN 1 ELSE 0 END) AS unnamed " +
            "FROM speaker GROUP BY recordingId",
    )
    abstract fun observeTallies(): Flow<List<SpeakerTallyRow>>

    /** Adds Speaker N+1 with no voiceprint, gives it [segmentId] and asks for names again, all at once. */
    @Transaction
    open suspend fun addSpeakerForSegment(
        recordingId: Long,
        segmentId: Long,
        startMs: Long,
    ): Long {
        val id =
            insert(
                SpeakerEntity(
                    recordingId = recordingId,
                    number = maxNumber(recordingId) + 1,
                    name = null,
                    role = null,
                    personId = null,
                    // Empty: this voice was added by hand, so it has no centroid yet.
                    centroid = ByteArray(0),
                    clipStartsMs = encodeClipStarts(listOf(startMs)),
                ),
            )
        setSegmentSpeaker(segmentId, id)
        setSpeakerStatus(recordingId, SpeakerStatus.NEEDS_NAMES)
        return id
    }
}
