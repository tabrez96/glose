package app.glose.domain.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChunkPlannerTest {
    private fun profile(
        durationMs: Long,
        value: Float,
        quiet: List<IntRange> = emptyList(),
    ) = EnergyProfile(
        100,
        FloatArray((durationMs / 100).toInt()) { i -> if (quiet.any { i in it }) 0f else value },
    )

    private val empty = EnergyProfile(100, FloatArray(0))

    @Test
    fun shortAudioIsOneChunk() {
        assertEquals(listOf(AudioChunk(0, 180_000)), ChunkPlanner.plan(180_000, profile(180_000, 0.5f)))
        assertEquals(listOf(AudioChunk(0, 330_000)), ChunkPlanner.plan(330_000, profile(330_000, 0.5f)))
    }

    @Test
    fun zeroDurationIsNoChunks() {
        assertTrue(ChunkPlanner.plan(0, empty).isEmpty())
    }

    @Test
    fun boundaryMovesToQuietestWindow() {
        val d = 720_000L
        val chunks = ChunkPlanner.plan(d, profile(d, 0.5f, listOf(2900..2904, 6120..6124)))
        assertEquals(290_250L, chunks[0].endMs)
        assertEquals(612_250L, chunks[1].endMs)
    }

    @Test
    fun quietOutsideSearchRangeIsIgnored() {
        val d = 720_000L
        val chunks = ChunkPlanner.plan(d, profile(d, 0.5f, listOf(2500..2504)))
        assertEquals(299_950L, chunks[0].endMs)
    }

    @Test
    fun tiesPickTheCutClosestToTarget() {
        val chunks = ChunkPlanner.plan(720_000, profile(720_000, 0f))
        assertEquals(299_950L, chunks[0].endMs)
    }

    @Test
    fun missingProfileFallsBackToTarget() {
        val chunks = ChunkPlanner.plan(720_000, empty)
        assertEquals(300_000L, chunks[0].endMs)
        assertEquals(600_000L, chunks[1].endMs)
    }

    @Test
    fun chunksCoverWholeDurationWithoutGapsOrOverlap() {
        val random = Random(42)
        for (d in listOf(1L, 330_000L, 330_001L, 61 * 60_000L)) {
            val energy = EnergyProfile(100, FloatArray((d / 100).toInt() + 1) { random.nextFloat() })
            val chunks = ChunkPlanner.plan(d, energy)
            assertEquals(0L, chunks.first().startMs)
            assertEquals(d, chunks.last().endMs)
            chunks.zipWithNext().forEach { (a, b) -> assertEquals(a.endMs, b.startMs) }
            assertTrue(chunks.all { it.endMs > it.startMs })
        }
    }
}
