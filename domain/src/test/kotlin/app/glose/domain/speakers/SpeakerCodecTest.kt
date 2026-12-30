package app.glose.domain.speakers

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakerCodecTest {
    @Test
    fun floatsRoundTrip() {
        val floats = floatArrayOf(0.25f, -1.5f, 3f)
        assertEquals(12, floats.toBytes().size)
        assertArrayEquals(floats, floats.toBytes().toFloats(), 0f)
    }

    @Test
    fun emptyFloatsRoundTrip() {
        assertEquals(0, FloatArray(0).toBytes().size)
        assertEquals(0, ByteArray(0).toFloats().size)
    }

    @Test
    fun bytesAreLittleEndian() {
        assertArrayEquals(byteArrayOf(0, 0, -128, 63), floatArrayOf(1f).toBytes())
    }

    @Test(expected = IllegalArgumentException::class)
    fun bytesNotAMultipleOfFourThrow() {
        ByteArray(5).toFloats()
    }

    @Test
    fun clipStartsRoundTrip() {
        assertEquals("1000,5000,9000", encodeClipStarts(listOf(1000, 5000, 9000)))
        assertEquals(listOf(1000L, 5000L, 9000L), decodeClipStarts("1000, 5000,9000"))
    }

    @Test
    fun emptyClipStartsAreAnEmptyString() {
        assertEquals("", encodeClipStarts(emptyList()))
        assertTrue(decodeClipStarts("").isEmpty())
    }
}
