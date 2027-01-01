package app.glose.domain.ai

enum class AiAnswerStatus { SENDING, DONE, FAILED }

data class AiAnswer(
    val id: Long,
    val recordingId: Long,
    val provider: AiProvider,
    val modelLabel: String,
    val modeName: String,
    /** The full request, kept so it can be sent again or copied. */
    val request: String,
    val text: String?,
    val status: AiAnswerStatus,
    val failure: AiFailure?,
    val createdAt: Long,
)
