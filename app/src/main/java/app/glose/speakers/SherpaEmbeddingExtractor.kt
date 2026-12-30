package app.glose.speakers

import app.glose.domain.audio.WHISPER_SAMPLE_RATE
import com.k2fsa.sherpa.onnx.SpeakerEmbeddingExtractor
import com.k2fsa.sherpa.onnx.SpeakerEmbeddingExtractorConfig
import java.io.File
import javax.inject.Inject

/** sherpa-onnx speaker embeddings. Loads the native library, so unit tests use a fake instead. */
class SherpaEmbeddingExtractor
    @Inject
    constructor() : EmbeddingExtractor {
        private var extractor: SpeakerEmbeddingExtractor? = null

        override fun load(modelPath: String) {
            if (!File(modelPath).isFile) throw EmbeddingException("Model missing")
            extractor =
                try {
                    SpeakerEmbeddingExtractor(
                        config = SpeakerEmbeddingExtractorConfig(model = modelPath, numThreads = 2, debug = false, provider = "cpu"),
                    )
                } catch (e: Exception) {
                    throw EmbeddingException("Model could not be loaded", e)
                }
        }

        override fun embed(pcm: FloatArray): FloatArray {
            val ex = extractor ?: throw EmbeddingException("Not loaded")
            val stream = ex.createStream()
            try {
                stream.acceptWaveform(pcm, sampleRate = WHISPER_SAMPLE_RATE)
                stream.inputFinished()
                if (!ex.isReady(stream)) throw EmbeddingException("Too short")
                return ex.compute(stream)
            } finally {
                stream.release()
            }
        }

        override fun release() {
            extractor?.release()
            extractor = null
        }
    }
