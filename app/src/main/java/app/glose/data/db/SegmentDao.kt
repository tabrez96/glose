package app.glose.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SegmentDao {
    @Insert
    abstract suspend fun insertAll(segments: List<SegmentEntity>)

    @Query("SELECT * FROM segment WHERE recordingId = :recordingId ORDER BY startMs, id")
    abstract fun observeForRecording(recordingId: Long): Flow<List<SegmentEntity>>

    @Query("SELECT * FROM segment WHERE recordingId = :recordingId ORDER BY startMs, id")
    abstract suspend fun getForRecording(recordingId: Long): List<SegmentEntity>

    @Query("SELECT DISTINCT recordingId FROM segment WHERE text LIKE '%' || :pattern || '%' ESCAPE '\\'")
    abstract suspend fun recordingIdsWithText(pattern: String): List<Long>

    @Query("UPDATE segment SET text = :text, edited = 1 WHERE id = :id")
    abstract suspend fun updateText(
        id: Long,
        text: String,
    )

    @Query("UPDATE recording SET transcribedUntilMs = :transcribedUntilMs, progress = :progress WHERE id = :recordingId")
    abstract suspend fun setTranscriptionProgress(
        recordingId: Long,
        transcribedUntilMs: Long,
        progress: Int,
    )

    /** Saves one transcribed chunk and its resume point together, so a killed worker resumes cleanly. */
    @Transaction
    open suspend fun saveChunk(
        recordingId: Long,
        segments: List<SegmentEntity>,
        transcribedUntilMs: Long,
        progress: Int,
    ) {
        insertAll(segments)
        setTranscriptionProgress(recordingId, transcribedUntilMs, progress)
    }
}
