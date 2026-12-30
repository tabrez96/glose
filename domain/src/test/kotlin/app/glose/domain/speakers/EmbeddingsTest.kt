package app.glose.domain.speakers

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.math.sqrt

class EmbeddingsTest {
    private val v = floatArrayOf(1f, 2f, 3f)

    @Test
    fun identicalVectorsHaveZeroDistance() {
        assertEquals(0f, cosineDistance(v, v), 1e-6f)
        assertEquals(0f, cosineDistance(v, FloatArray(3) { v[it] * 3 }), 1e-6f)
    }

    @Test
    fun orthogonalVectorsHaveDistanceOne() {
        assertEquals(1f, cosineDistance(floatArrayOf(1f, 0f), floatArrayOf(0f, 1f)), 1e-6f)
    }

    @Test
    fun oppositeVectorsHaveDistanceTwo() {
        assertEquals(2f, cosineDistance(v, FloatArray(3) { -v[it] }), 1e-6f)
    }

    @Test
    fun zeroVectorHasDistanceOne() {
        assertEquals(1f, cosineDistance(FloatArray(3), v), 0f)
        assertEquals(1f, cosineDistance(v, FloatArray(3)), 0f)
    }

    @Test
    fun differentSizesThrow() {
        assertThrows(IllegalArgumentException::class.java) { cosineDistance(floatArrayOf(1f), v) }
    }

    @Test
    fun normalizedHasUnitLength() {
        val n = normalized(v)
        assertEquals(1f, sqrt(n.sumOf { (it * it).toDouble() }).toFloat(), 1e-6f)
        assertArrayEquals(FloatArray(3), normalized(FloatArray(3)), 0f)
    }
}
