package app.glose.whisper

/**
 * Thin seam over the JNI functions so [NativeWhisperEngine] can be tested on the JVM.
 * [transcribe] takes the prompt as standard UTF-8 bytes, because JNI strings use modified UTF-8.
 */
interface WhisperBindings {
    fun init(modelPath: String): Long

    fun transcribe(
        handle: Long,
        pcm: FloatArray,
        prompt: ByteArray,
        threads: Int,
    ): Int

    fun segmentCount(handle: Long): Int

    fun segmentStart(
        handle: Long,
        index: Int,
    ): Long

    fun segmentEnd(
        handle: Long,
        index: Int,
    ): Long

    fun segmentText(
        handle: Long,
        index: Int,
    ): ByteArray

    fun abort(handle: Long)

    /** Clears a stale abort flag. Called before [transcribe], so a cancel that follows is kept. */
    fun resetAbort(handle: Long)

    fun free(handle: Long)
}

object WhisperJni : WhisperBindings {
    init {
        System.loadLibrary("glose_whisper")
    }

    external override fun init(modelPath: String): Long

    external override fun transcribe(
        handle: Long,
        pcm: FloatArray,
        prompt: ByteArray,
        threads: Int,
    ): Int

    external override fun segmentCount(handle: Long): Int

    external override fun segmentStart(
        handle: Long,
        index: Int,
    ): Long

    external override fun segmentEnd(
        handle: Long,
        index: Int,
    ): Long

    external override fun segmentText(
        handle: Long,
        index: Int,
    ): ByteArray

    external override fun abort(handle: Long)

    external override fun resetAbort(handle: Long)

    external override fun free(handle: Long)
}
