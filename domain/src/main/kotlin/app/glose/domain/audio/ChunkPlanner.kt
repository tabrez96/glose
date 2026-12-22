package app.glose.domain.audio

import kotlin.math.abs

/** A stretch of the recording, [startMs, endMs). */
data class AudioChunk(
    val startMs: Long,
    val endMs: Long,
)

object ChunkPlanner {
    /** About 5 minutes. */
    const val TARGET_CHUNK_MS = 300_000L

    /** Look this far either side of each target boundary. */
    const val SEARCH_MS = 30_000L

    /** Length of the quiet stretch to cut in. */
    const val QUIET_WINDOW_MS = 500L

    fun plan(
        durationMs: Long,
        energy: EnergyProfile,
        targetMs: Long = TARGET_CHUNK_MS,
        searchMs: Long = SEARCH_MS,
        quietMs: Long = QUIET_WINDOW_MS,
    ): List<AudioChunk> {
        require(targetMs > 0 && searchMs in 0 until targetMs && quietMs > 0)
        if (durationMs <= 0) return emptyList()
        val chunks = ArrayList<AudioChunk>()
        var cursor = 0L
        while (true) {
            if (durationMs - cursor <= targetMs + searchMs) {
                chunks.add(AudioChunk(cursor, durationMs))
                return chunks
            }
            val target = cursor + targetMs
            val boundary = quietestCut(energy, target, searchMs, quietMs) ?: target
            chunks.add(AudioChunk(cursor, boundary))
            cursor = boundary
        }
    }

    private fun quietestCut(
        energy: EnergyProfile,
        target: Long,
        searchMs: Long,
        quietMs: Long,
    ): Long? {
        val w = energy.windowMs.toLong()
        val values = energy.values
        val span = maxOf(1L, (quietMs + w - 1) / w).toInt()
        val first = ((target - searchMs) / w).toInt()
        val last = minOf(((target + searchMs) / w).toInt() - span, values.size - span)
        if (first > last) return null

        // Re-summed per candidate (span is tiny) so equal stretches tie exactly.
        fun sumAt(i: Int): Double = (i until i + span).sumOf { values[it].toDouble() }
        var bestIndex = first
        var bestSum = sumAt(first)
        for (i in first + 1..last) {
            val sum = sumAt(i)
            val better =
                sum < bestSum ||
                    (sum == bestSum && abs(cutOf(i, w, span) - target) < abs(cutOf(bestIndex, w, span) - target))
            if (better) {
                bestSum = sum
                bestIndex = i
            }
        }
        return cutOf(bestIndex, w, span).coerceIn(target - searchMs, target + searchMs)
    }

    private fun cutOf(
        index: Int,
        w: Long,
        span: Int,
    ): Long = index * w + span * w / 2
}
