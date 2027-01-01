package app.glose.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import app.glose.domain.ai.AiAnswer
import app.glose.domain.ai.AiAnswerStatus
import app.glose.domain.ai.AiFailure
import app.glose.domain.ai.AiProvider
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "ai_answer",
    foreignKeys = [
        ForeignKey(
            entity = RecordingEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordingId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["recordingId", "createdAt"])],
)
data class AiAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordingId: Long,
    val provider: String,
    val modelLabel: String,
    val modeName: String,
    val request: String,
    val text: String?,
    val status: AiAnswerStatus,
    val failure: String?,
    val createdAt: Long,
)

fun AiAnswerEntity.toDomain() =
    AiAnswer(
        id,
        recordingId,
        AiProvider.entries.first { it.name == provider },
        modelLabel,
        modeName,
        request,
        text,
        status,
        failure?.let(AiFailure::fromName),
        createdAt,
    )

@Dao
interface AiAnswerDao {
    @Insert
    suspend fun insert(answer: AiAnswerEntity): Long

    @Query("SELECT * FROM ai_answer WHERE id = :id")
    suspend fun get(id: Long): AiAnswerEntity?

    @Query("SELECT * FROM ai_answer WHERE id = :id")
    fun observe(id: Long): Flow<AiAnswerEntity?>

    @Query("SELECT * FROM ai_answer WHERE recordingId = :recordingId ORDER BY createdAt DESC, id DESC")
    fun observeForRecording(recordingId: Long): Flow<List<AiAnswerEntity>>

    @Query("UPDATE ai_answer SET status = :status, text = :text, failure = :failure WHERE id = :id")
    suspend fun setResult(
        id: Long,
        status: AiAnswerStatus,
        text: String?,
        failure: String?,
    )

    @Query("UPDATE ai_answer SET status = 'SENDING', text = NULL, failure = NULL, modelLabel = :modelLabel WHERE id = :id")
    suspend fun setSending(
        id: Long,
        modelLabel: String,
    )

    @Query("UPDATE ai_answer SET status = 'FAILED', failure = 'INTERRUPTED' WHERE status = 'SENDING'")
    suspend fun failAllSending()

    @Query("DELETE FROM ai_answer WHERE id = :id")
    suspend fun delete(id: Long)
}
