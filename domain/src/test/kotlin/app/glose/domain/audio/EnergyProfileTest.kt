package app.glose.domain.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class EnergyProfileTest {
    @Test
    fun rmsPerWindow() {
        val b = EnergyProfileBuilder()
        b.add(FloatArray(1600) { 0.5f } + FloatArray(1600))
        assertArrayEquals(floatArrayOf(0.5f, 0f), b.build().values, 1e-6f)
    }

    @Test
    fun windowsSpanAddCalls() {
        val b = EnergyProfileBuilder()
        b.add(FloatArray(800) { 0.5f })
        b.add(FloatArray(800))
        assertArrayEquals(floatArrayOf(0.35355f), b.build().values, 1e-5f)
    }

    @Test
    fun partialLastWindowIncluded() {
        val b = EnergyProfileBuilder()
        b.add(FloatArray(2000) { 0.1f })
        val p = b.build()
        assertArrayEquals(floatArrayOf(0.1f, 0.1f), p.values, 1e-6f)
        assertEquals(100, p.windowMs)
    }
}
