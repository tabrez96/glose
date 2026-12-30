package app.glose.speakers

class EmbeddingException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Turns 16 kHz mono PCM into a voice embedding. One instance per run; not thread-safe. */
interface EmbeddingExtractor {
    /** Throws [EmbeddingException] when the model can't be loaded. */
    fun load(modelPath: String)

    /** Throws [EmbeddingException] when no embedding can be computed for [pcm]. */
    fun embed(pcm: FloatArray): FloatArray

    fun release()
}
