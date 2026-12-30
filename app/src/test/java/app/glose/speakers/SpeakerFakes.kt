package app.glose.speakers

import app.glose.transcription.AudioDecoder
import java.io.File

class FakeEmbeddingExtractor(
    var script: (FloatArray) -> FloatArray = { floatArrayOf(1f, 0f) },
) : EmbeddingExtractor {
    val loadedPaths = mutableListOf<String>()
    var released = false
    var loadError: EmbeddingException? = null

    /** `embed` throws when the first sample (the segment start, see [StartEncodingDecoder]) is in this set. */
    var failOn: Set<Float> = emptySet()

    override fun load(modelPath: String) {
        loadError?.let { throw it }
        loadedPaths.add(modelPath)
    }

    override fun embed(pcm: FloatArray): FloatArray {
        if (pcm[0] in failOn) throw EmbeddingException("No embedding")
        return script(pcm)
    }

    override fun release() {
        released = true
    }
}

/** Returns the segment start in ms as the only sample, so a fake extractor can tell segments apart. */
class StartEncodingDecoder : AudioDecoder {
    override fun durationMs(file: File): Long = 700_000

    override fun decode(
        file: File,
        startMs: Long,
        endMs: Long,
        onPcm: (FloatArray) -> Unit,
    ) = onPcm(FloatArray(((endMs - startMs) * 16).toInt()))

    override fun decodeRange(
        file: File,
        startMs: Long,
        endMs: Long,
    ): FloatArray = floatArrayOf(startMs.toFloat())
}
