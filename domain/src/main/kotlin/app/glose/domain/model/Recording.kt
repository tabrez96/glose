package app.glose.domain.model

enum class RecordingStatus { RECORDING, PAUSED, QUEUED, TRANSCRIBING, READY, FAILED }

enum class SpeakerStatus { NONE, ANALYSING, NEEDS_NAMES, NAMED }

data class Recording(
    val id: Long,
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
