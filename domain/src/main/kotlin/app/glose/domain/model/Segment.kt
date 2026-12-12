package app.glose.domain.model

data class Segment(
    val id: Long,
    val recordingId: Long,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val speakerId: Long?,
    val edited: Boolean,
)
