package app.glose.whisper

class NativeWhisperEngine(
    private val bindings: WhisperBindings = WhisperJni,
    private val threads: Int = defaultThreads(),
) : WhisperEngine {
    init {
        require(threads >= 1) { "threads must be at least 1, was $threads" }
    }

    private val lock = Any()
    private val handleLock = Any()

    // Both guarded by handleLock.
    private var running = false
    private var cancelRequested = false

    @Volatile
    private var handle = 0L

    override val isLoaded: Boolean get() = handle != 0L

    override fun load(modelPath: String) =
        synchronized(lock) {
            freeCurrent()
            val h = bindings.init(modelPath)
            if (h == 0L) throw WhisperException("Could not load model $modelPath")
            handle = h
        }

    override fun transcribe(
        pcm: FloatArray,
        initialPrompt: String,
    ): List<WhisperSegment> =
        synchronized(lock) {
            val h = handle
            check(h != 0L) { "No model loaded" }
            if (pcm.isEmpty()) return emptyList()
            synchronized(handleLock) {
                running = true
                cancelRequested = false
                // Under handleLock, so a cancel after this point is not wiped by a later reset.
                bindings.resetAbort(h)
            }
            try {
                val prompt = initialPrompt.trim().toByteArray(Charsets.UTF_8)
                val result = bindings.transcribe(h, pcm, prompt, threads)
                val segments = if (result == RESULT_OK) readSegments(h) else emptyList()
                // A cancel that arrived at any point of the run still counts, even if it also failed.
                val cancelled =
                    synchronized(handleLock) {
                        running = false
                        cancelRequested
                    }
                if (cancelled || result == RESULT_CANCELLED) throw WhisperCancelledException()
                if (result != RESULT_OK) throw WhisperException("Transcription failed")
                segments
            } finally {
                synchronized(handleLock) { running = false }
            }
        }

    // Takes only handleLock, never lock: it has to reach a transcribe that is holding lock.
    // handleLock keeps the handle alive from lookup until abort returns. A cancel while no
    // transcribe is running does nothing, so it cannot affect the next run.
    override fun cancel() {
        synchronized(handleLock) {
            val h = handle
            if (running && h != 0L) {
                cancelRequested = true
                bindings.abort(h)
            }
        }
    }

    override fun release() = synchronized(lock) { freeCurrent() }

    private fun freeCurrent() {
        synchronized(handleLock) {
            val h = handle
            handle = 0L
            if (h != 0L) bindings.free(h)
        }
    }

    internal fun readSegments(h: Long): List<WhisperSegment> =
        (0 until bindings.segmentCount(h)).mapNotNull { i ->
            val text = String(bindings.segmentText(h, i), Charsets.UTF_8).trim()
            if (text.isEmpty()) return@mapNotNull null
            // whisper.cpp times are in centiseconds.
            val startMs = bindings.segmentStart(h, i) * 10
            val endMs = maxOf(bindings.segmentEnd(h, i) * 10, startMs)
            WhisperSegment(startMs, endMs, text)
        }

    companion object {
        const val RESULT_OK = 0
        const val RESULT_CANCELLED = 1

        fun defaultThreads() = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
    }
}
