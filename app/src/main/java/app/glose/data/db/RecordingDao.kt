package app.glose.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import app.glose.data.audioPathFor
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

    /** Inserts a recording and sets its audio path in one transaction, so no row is left without a path. */
    @Transaction
    open suspend fun insertWithAudioPath(recording: RecordingEntity): Long {
        val id = insert(recording)
        setAudioPath(id, audioPathFor(id))
        return id
    }
}
