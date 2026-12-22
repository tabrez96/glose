package app.glose.domain.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PcmRangeAssemblerTest {
    private fun ramp(n: Int) = ShortArray(n) { (it % 30_000).toShort() }

    @Test
    fun keepsOnlyRequestedRange() {
        val input = ramp(32_000)
        val out = PcmRangeAssembler(500, 1000).accept(0, input, 1, 16_000)
        assertEquals(8000, out.size)
        assertEquals(input[8000] / 32768f, out[0], 0f)
    }

    @Test
    fun firstPtsSetsTimeline() {
        val input = ramp(3200)
        val out = PcmRangeAssembler(1000, 1100).accept(1_000_000, input, 1, 16_000)
        assertEquals(1600, out.size)
        assertEquals(input[0] / 32768f, out[0], 0f)
    }

    @Test
    fun spansBlocks() {
        val input = ramp(32_000)
        val whole = PcmRangeAssembler(500, 1500).accept(0, input, 1, 16_000)
        val a = PcmRangeAssembler(500, 1500)
        val parts =
            a.accept(0, input.copyOfRange(0, 10_000), 1, 16_000) +
                a.accept(0, input.copyOfRange(10_000, 20_000), 1, 16_000) +
                a.accept(0, input.copyOfRange(20_000, 32_000), 1, 16_000)
        assertArrayEquals(whole, parts, 0f)
    }

    @Test
    fun downmixesStereo() {
        val out = PcmRangeAssembler(0, 10).accept(0, shortArrayOf(1000, 3000), 2, 16_000)
        assertEquals(1, out.size)
        assertEquals(2000 / 32768f, out[0], 0f)
    }

    @Test
    fun resamples48kTo16k() {
        val out = PcmRangeAssembler(0, 10_000).accept(0, ShortArray(48_000) { 16_384 }, 1, 48_000)
        assertEquals(16_000.0, out.size.toDouble(), 1.0)
        assertTrue(out.all { it == 0.5f })
    }

    @Test
    fun resamplesAcrossBlocks() {
        val a = PcmRangeAssembler(0, 10_000)
        val out = (0 until 4).flatMap { a.accept(0, ShortArray(12_000) { 16_384 }, 1, 48_000).toList() }
        assertEquals(16_000.0, out.size.toDouble(), 1.0)
        assertTrue(out.all { it == 0.5f })
    }

    @Test
    fun isDoneAfterEnd() {
        val a = PcmRangeAssembler(0, 100)
        assertFalse(a.isDone)
        a.accept(0, ramp(3200), 1, 16_000)
        assertTrue(a.isDone)
        assertEquals(0, a.accept(0, ramp(100), 1, 16_000).size)
    }
}
