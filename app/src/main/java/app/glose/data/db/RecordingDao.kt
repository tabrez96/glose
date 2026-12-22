package app.glose.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import app.glose.data.audioPathFor
import app.glose.domain.model.RecordingStatus
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecordingDao {
    @Insert
    abstract suspend fun insert(recording: RecordingEntity): Long

    @Update
    abstract suspend fun update(recording: RecordingEntity)

    @Query("SELECT * FROM recording WHERE id = :id")
    abstract suspend fun get(id: Long): RecordingEntity?

    @Query("SELECT * FROM recording WHERE id = :id")
    abstract fun observe(id: Long): Flow<RecordingEntity?>

    @Query("SELECT * FROM recording ORDER BY createdAt DESC, id DESC")
    abstract fun observeAll(): Flow<List<RecordingEntity>>

    @Query("DELETE FROM recording WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("UPDATE recording SET audioPath = :audioPath WHERE id = :id")
    abstract suspend fun setAudioPath(
        id: Long,
        audioPath: String,
    )

    @Query("UPDATE recording SET context = :context, modeId = :modeId, vocabulary = :vocabulary WHERE id = :id")
    abstract suspend fun updateDetails(
        id: Long,
        context: String?,
        modeId: Long,
        vocabulary: String,
    )

    @Query("UPDATE recording SET status = :status WHERE id = :id")
    abstract suspend fun setStatus(
        id: Long,
        status: RecordingStatus,
    )

    @Query("UPDATE recording SET durationMs = :durationMs, status = :status WHERE id = :id")
    abstract suspend fun setDurationAndStatus(
        id: Long,
        durationMs: Long,
        status: RecordingStatus,
    )

    @Query("UPDATE recording SET status = :status, failureReason = :failureReason WHERE id = :id")
    abstract suspend fun setStatusAndReason(
        id: Long,
        status: RecordingStatus,
        failureReason: String?,
    )

    @Query("UPDATE recording SET status = :status, progress = :progress WHERE id = :id")
    abstract suspend fun setStatusAndProgress(
        id: Long,
        status: RecordingStatus,
        progress: Int,
    )

    /** Inserts a recording and sets its audio path in one transaction, so no row is left without a path. */
    @Transaction
    open suspend fun insertWithAudioPath(recording: RecordingEntity): Long {
        val id = insert(recording)
        setAudioPath(id, audioPathFor(id))
        return id
    }
}
