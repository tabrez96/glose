package app.glose.domain.speakers

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Little-endian float32 bytes, for the centroid BLOB. */
fun FloatArray.toBytes(): ByteArray {
    val buffer = ByteBuffer.allocate(size * Float.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
    buffer.asFloatBuffer().put(this)
    return buffer.array()
}

/** The reverse of [toBytes]. */
fun ByteArray.toFloats(): FloatArray {
    require(size % Float.SIZE_BYTES == 0) { "Not a float array: $size bytes" }
    val out = FloatArray(size / Float.SIZE_BYTES)
    ByteBuffer
        .wrap(this)
        .order(ByteOrder.LITTLE_ENDIAN)
        .asFloatBuffer()
        .get(out)
    return out
}

/** "1000,5000,9000"; empty string for an empty list. */
fun encodeClipStarts(starts: List<Long>): String = starts.joinToString(",")

fun decodeClipStarts(raw: String): List<Long> = if (raw.isBlank()) emptyList() else raw.split(",").map { it.trim().toLong() }
