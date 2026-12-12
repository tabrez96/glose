package app.glose.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import app.glose.domain.model.BuiltInMode
import app.glose.domain.model.Mode
import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.model.SpeakerStatus

@Entity(tableName = "recording")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val durationMs: Long,
    val audioPath: String,
    val context: String?,
    val modeId: Long,
    val vocabulary: String,
    val status: RecordingStatus,
    val progress: Int,
    val transcribedUntilMs: Long,
    val failureReason: String?,
    val speakerStatus: SpeakerStatus,
)

@Entity(
    tableName = "segment",
    foreignKeys = [
        ForeignKey(
            entity = RecordingEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordingId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["recordingId", "startMs"])],
)
data class SegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordingId: Long,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val speakerId: Long?,
    val edited: Boolean,
)

@Entity(
    tableName = "mode",
    indices = [Index(value = ["builtIn"], unique = true)],
)
data class ModeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val template: String,
    val builtIn: BuiltInMode?,
    val isDefault: Boolean,
    val sortOrder: Int,
)

fun RecordingEntity.toDomain() =
    Recording(
        id,
        createdAt,
        durationMs,
        audioPath,
        context,
        modeId,
        vocabulary,
        status,
        progress,
        transcribedUntilMs,
        failureReason,
        speakerStatus,
    )

fun Recording.toEntity() =
    RecordingEntity(
        id,
        createdAt,
        durationMs,
        audioPath,
        context,
        modeId,
        vocabulary,
        status,
        progress,
        transcribedUntilMs,
        failureReason,
        speakerStatus,
    )

fun SegmentEntity.toDomain() = Segment(id, recordingId, startMs, endMs, text, speakerId, edited)

fun Segment.toEntity() = SegmentEntity(id, recordingId, startMs, endMs, text, speakerId, edited)

fun ModeEntity.toDomain() = Mode(id, name, template, builtIn, isDefault, sortOrder)
