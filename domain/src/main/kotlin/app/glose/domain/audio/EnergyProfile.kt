package app.glose.domain.audio

import kotlin.math.sqrt

/** Loudness over time: values[i] is the RMS (0..1) of window i, which starts at i * windowMs. */
class EnergyProfile(
    val windowMs: Int,
    val values: FloatArray,
)

class EnergyProfileBuilder(
    private val windowMs: Int = DEFAULT_WINDOW_MS,
    sampleRate: Int = WHISPER_SAMPLE_RATE,
) {
    private val windowSamples = sampleRate * windowMs / 1000
    private val values = ArrayList<Float>()
    private var sumSquares = 0.0
    private var count = 0

    fun add(pcm: FloatArray) {
        for (s in pcm) {
            sumSquares += s.toDouble() * s
            count++
            if (count == windowSamples) flush()
        }
    }

    fun build(): EnergyProfile {
        if (count > 0) flush()
        return EnergyProfile(windowMs, values.toFloatArray())
    }

    private fun flush() {
        values.add(sqrt(sumSquares / count).toFloat())
        sumSquares = 0.0
        count = 0
    }

    companion object {
        const val DEFAULT_WINDOW_MS = 100
    }
}
