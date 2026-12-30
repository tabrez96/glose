package app.glose.domain.speakers

import kotlin.math.sqrt

/** 1 - cosine similarity, in [0, 2]. 1 when either vector is all zeros. Vectors must have the same size. */
fun cosineDistance(
    a: FloatArray,
    b: FloatArray,
): Float {
    require(a.size == b.size) { "Embeddings differ in size: ${a.size} and ${b.size}" }
    var dot = 0.0
    var na = 0.0
    var nb = 0.0
    for (i in a.indices) {
        dot += a[i].toDouble() * b[i]
        na += a[i].toDouble() * a[i]
        nb += b[i].toDouble() * b[i]
    }
    if (na == 0.0 || nb == 0.0) return 1f
    return (1.0 - dot / (sqrt(na) * sqrt(nb))).coerceIn(0.0, 2.0).toFloat()
}

/** A copy scaled to length 1; an all-zero vector is returned as a zero copy. */
fun normalized(v: FloatArray): FloatArray {
    var sum = 0.0
    for (x in v) sum += x.toDouble() * x
    if (sum == 0.0) return v.copyOf()
    val norm = sqrt(sum)
    return FloatArray(v.size) { (v[it] / norm).toFloat() }
}
