package app.glose.domain.audio

import kotlin.math.floor

/** Whisper's input rate. */
const val WHISPER_SAMPLE_RATE = 16_000

/**
 * Turns decoded 16-bit PCM blocks (in file order) into 16 kHz mono floats in -1..1 and
 * keeps only the samples whose time falls in [startMs, endMs).
 * The first block's presentation time fixes the timeline; later blocks are placed by
 * counting samples, not by their own timestamps.
 */
class PcmRangeAssembler(
    private val startMs: Long,
    private val endMs: Long,
) {
    private val startSample = startMs * SAMPLES_PER_MS
    private val endSample = endMs * SAMPLES_PER_MS
    private var outIndex: Long? = null
    private var currentRate = 0
    private var srcPos = 0.0
    private var prev = 0f

    init {
        require(startMs >= 0 && endMs >= startMs)
    }

    /** True once output has reached endMs; the caller stops decoding. */
    val isDone: Boolean
        get() = outIndex?.let { it >= endSample } ?: false

    fun accept(
        presentationUs: Long,
        interleaved: ShortArray,
        channels: Int,
        sampleRate: Int,
    ): FloatArray {
        if (outIndex == null) outIndex = presentationUs.coerceAtLeast(0) * WHISPER_SAMPLE_RATE / 1_000_000
        if (isDone || channels <= 0 || sampleRate <= 0) return FloatArray(0)
        if (sampleRate != currentRate) {
            currentRate = sampleRate
            srcPos = 0.0
        }
        val mono = downmix(interleaved, channels)
        val out = ArrayList<Float>()
        if (sampleRate == WHISPER_SAMPLE_RATE) {
            mono.forEach { emit(it, out) }
        } else {
            resample(mono, sampleRate / WHISPER_SAMPLE_RATE.toDouble(), out)
        }
        return out.toFloatArray()
    }

    private fun downmix(
        interleaved: ShortArray,
        channels: Int,
    ): FloatArray {
        val frames = interleaved.size / channels
        return FloatArray(frames) { f ->
            var sum = 0
            for (c in 0 until channels) sum += interleaved[f * channels + c]
            sum / channels / 32768f
        }
    }

    private fun resample(
        mono: FloatArray,
        step: Double,
        out: MutableList<Float>,
    ) {
        if (mono.isEmpty()) return
        while (!isDone) {
            val i = floor(srcPos).toInt()
            if (i + 1 >= mono.size) break
            val a = if (i < 0) prev else mono[i]
            val frac = (srcPos - i).toFloat()
            emit(a + (mono[i + 1] - a) * frac, out)
            srcPos += step
        }
        srcPos -= mono.size
        prev = mono.last()
    }

    private fun emit(
        sample: Float,
        out: MutableList<Float>,
    ) {
        val index = outIndex ?: return
        if (index in startSample until endSample) out.add(sample)
        outIndex = index + 1
    }

    private companion object {
        const val SAMPLES_PER_MS = WHISPER_SAMPLE_RATE / 1000L
    }
}
