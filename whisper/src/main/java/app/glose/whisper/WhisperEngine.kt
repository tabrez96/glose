package app.glose.whisper

/** One transcribed stretch of speech. Times are from the start of the audio. */
data class WhisperSegment(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

open class WhisperException(
    message: String,
) : Exception(message)

class WhisperCancelledException : WhisperException("Transcription was cancelled")

/**
 * On-device speech to text. Blocking: call [load] and [transcribe] from a background thread.
 * [cancel] may be called from any thread and makes a running [transcribe] throw [WhisperCancelledException].
 */
interface WhisperEngine {
    val isLoaded: Boolean

    /** Loads a ggml model file, replacing any loaded model. Throws [WhisperException] if it cannot be loaded. */
    fun load(modelPath: String)

    /** [pcm] is 16 kHz mono, samples in -1..1. [initialPrompt] may be empty. */
    fun transcribe(
        pcm: FloatArray,
        initialPrompt: String,
    ): List<WhisperSegment>

    fun cancel()

    /** Frees the model. Safe to call more than once. */
    fun release()
}
