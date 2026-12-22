package app.glose.transcription

import android.media.MediaFormat
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowMediaCodec
import org.robolectric.shadows.ShadowMediaExtractor
import org.robolectric.shadows.util.DataSource
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
class MediaCodecAudioDecoderTest {
    private lateinit var file: File
    private val decoder = MediaCodecAudioDecoder()

    @Before
    fun setUp() {
        file = File.createTempFile("fixture", ".m4a")
        ShadowMediaCodec.addDecoder(
            MediaFormat.MIMETYPE_AUDIO_AAC,
            ShadowMediaCodec.CodecConfig(4096, 4096) { input, output -> output.put(input) },
        )
        val format =
            MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, 16_000, 1).apply {
                setLong(MediaFormat.KEY_DURATION, 3_000_000L)
            }
        ShadowMediaExtractor.addTrack(DataSource.toDataSource(file.path), format, fixtureBytes())
    }

    @After
    fun tearDown() {
        ShadowMediaCodec.clearCodecs()
        file.delete()
    }

    /** 3 s of 16 kHz mono PCM where each sample's value is the millisecond it belongs to. */
    private fun fixtureBytes(): ByteArray {
        val buffer = ByteBuffer.allocate(48_000 * 2).order(ByteOrder.nativeOrder())
        for (n in 0 until 48_000) buffer.putShort((n / 16).toShort())
        return buffer.array()
    }

    @Test
    fun decodesRequestedRange() {
        val pcm = decoder.decodeRange(file, 1000, 2000)
        assertEquals(16_000, pcm.size)
        assertEquals(1000, (pcm.first() * 32768).roundToInt())
        assertEquals(1999, (pcm.last() * 32768).roundToInt())
    }

    @Test
    fun decodesWholeFile() {
        assertEquals(48_000, decoder.decodeRange(file, 0, 3000).size)
    }

    @Test
    fun durationFromTrack() {
        assertEquals(3000L, decoder.durationMs(file))
    }

    @Test
    fun emptyRangeIsEmpty() {
        assertTrue(decoder.decodeRange(file, 500, 500).isEmpty())
    }
}
