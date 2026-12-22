package app.glose.transcription

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import app.glose.domain.audio.PcmRangeAssembler
import app.glose.domain.audio.WHISPER_SAMPLE_RATE
import java.io.File
import java.io.IOException
import java.nio.ByteOrder
import javax.inject.Inject

interface AudioDecoder {
    /** Duration of the first audio track in ms. Throws IOException if the file has none. */
    fun durationMs(file: File): Long

    /**
     * Decodes [startMs, endMs) of [file] to 16 kHz mono floats in -1..1, handing them to [onPcm]
     * in order, in blocks of any size. Blocking; call from a background thread.
     */
    fun decode(
        file: File,
        startMs: Long,
        endMs: Long,
        onPcm: (FloatArray) -> Unit,
    )

    /** The whole range as one array. Use it for chunks, not whole recordings. */
    fun decodeRange(
        file: File,
        startMs: Long,
        endMs: Long,
    ): FloatArray {
        val out = FloatArray(((endMs - startMs) * WHISPER_SAMPLE_RATE / 1000).toInt())
        var filled = 0
        decode(file, startMs, endMs) { block ->
            val n = minOf(block.size, out.size - filled)
            block.copyInto(out, filled, 0, n)
            filled += n
        }
        return out.copyOf(filled)
    }
}

class MediaCodecAudioDecoder
    @Inject
    constructor() : AudioDecoder {
        override fun durationMs(file: File): Long {
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(file.path)
                val index = audioTrack(extractor, file)
                return extractor.getTrackFormat(index).getLong(MediaFormat.KEY_DURATION) / 1000
            } finally {
                extractor.release()
            }
        }

        override fun decode(
            file: File,
            startMs: Long,
            endMs: Long,
            onPcm: (FloatArray) -> Unit,
        ) {
            require(startMs >= 0 && endMs >= startMs)
            if (endMs == startMs) return
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(file.path)
                val index = audioTrack(extractor, file)
                val format = extractor.getTrackFormat(index)
                extractor.selectTrack(index)
                // Every AAC frame is a sync frame, so this lands at or just before startMs;
                // the assembler trims the rest.
                extractor.seekTo(startMs * 1000, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
                codec.configure(format, null, null, 0)
                codec.start()
                pump(extractor, codec, format, PcmRangeAssembler(startMs, endMs), onPcm)
            } finally {
                codec?.let {
                    runCatching { it.stop() }
                    it.release()
                }
                extractor.release()
            }
        }

        private fun pump(
            extractor: MediaExtractor,
            codec: MediaCodec,
            format: MediaFormat,
            assembler: PcmRangeAssembler,
            onPcm: (FloatArray) -> Unit,
        ) {
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            while (!outputDone) {
                if (!inputDone) {
                    val idx = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (idx >= 0) {
                        val size = extractor.readSampleData(codec.getInputBuffer(idx)!!, 0)
                        if (size < 0) {
                            codec.queueInputBuffer(idx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(idx, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val out = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val changed = codec.outputFormat
                    sampleRate = changed.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = changed.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else if (out >= 0) {
                    val buffer = codec.getOutputBuffer(out)!!
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    buffer.order(ByteOrder.nativeOrder())
                    val shorts = ShortArray(info.size / 2)
                    buffer.asShortBuffer().get(shorts)
                    val pcm = assembler.accept(info.presentationTimeUs, shorts, channels, sampleRate)
                    if (pcm.isNotEmpty()) onPcm(pcm)
                    codec.releaseOutputBuffer(out, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0 || assembler.isDone) {
                        outputDone = true
                    }
                }
            }
        }

        private fun audioTrack(
            extractor: MediaExtractor,
            file: File,
        ): Int {
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("audio/")) return i
            }
            throw IOException("No audio track in ${file.name}")
        }

        private companion object {
            const val TIMEOUT_US = 10_000L
        }
    }
