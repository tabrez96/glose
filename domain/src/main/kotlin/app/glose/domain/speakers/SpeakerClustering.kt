package app.glose.domain.speakers

/** A transcript segment as clustering sees it, [startMs, endMs). */
data class TimedSegment(
    val id: Long,
    val startMs: Long,
    val endMs: Long,
)

// Plain class: a FloatArray breaks data-class equals. Tests compare segmentIds and clipStartsMs.
class SpeakerCluster(
    /** Every segment of this speaker, in time order. */
    val segmentIds: List<Long>,
    /** Up to three clip starts: the longest segments, listed in time order. */
    val clipStartsMs: List<Long>,
    /** Normalised mean of the members' normalised embeddings (only segments that had one). */
    val centroid: FloatArray,
)

object SpeakerClustering {
    /** Segments shorter than this get no embedding; they join the nearest speaker in time. */
    const val MIN_EMBEDDING_MS = 1_000L

    /** Merge clusters closer than this. A starting value; tuned on device later. */
    const val DEFAULT_THRESHOLD = 0.5f
    const val CLIPS_PER_SPEAKER = 3

    fun needsEmbedding(segment: TimedSegment): Boolean = segment.endMs - segment.startMs >= MIN_EMBEDDING_MS

    private class Group(
        val sum: FloatArray,
        val members: MutableList<TimedSegment>,
        var active: Boolean = true,
    )

    /**
     * Clusters [segments] by voice. [embeddings] maps segment id to its embedding; segments without one
     * (too short, or extraction failed) are assigned to the speaker of the nearest embedded segment in time.
     * Clusters are ordered by their earliest segment, so index + 1 is "Speaker N".
     * Returns an empty list when no segment has an embedding.
     */
    fun cluster(
        segments: List<TimedSegment>,
        embeddings: Map<Long, FloatArray>,
        threshold: Float = DEFAULT_THRESHOLD,
    ): List<SpeakerCluster> {
        val sorted = segments.sortedWith(compareBy({ it.startMs }, { it.id }))
        val (embedded, short) = sorted.partition { it.id in embeddings }
        if (embedded.isEmpty()) return emptyList()
        require(embedded.map { embeddings.getValue(it.id).size }.distinct().size == 1) {
            "Embeddings differ in size"
        }

        val groups =
            embedded.map { Group(normalized(embeddings.getValue(it.id)), mutableListOf(it)) }
        val n = groups.size
        val dist = Array(n) { FloatArray(n) }
        for (i in 0 until n) {
            for (j in i + 1 until n) dist[i][j] = cosineDistance(groups[i].sum, groups[j].sum)
        }

        while (true) {
            var bestI = -1
            var bestJ = -1
            var best = Float.MAX_VALUE
            for (i in 0 until n) {
                if (!groups[i].active) continue
                for (j in i + 1 until n) {
                    if (groups[j].active && dist[i][j] < best) {
                        best = dist[i][j]
                        bestI = i
                        bestJ = j
                    }
                }
            }
            if (bestI < 0 || best >= threshold) break
            val target = groups[bestI]
            val gone = groups[bestJ]
            for (k in target.sum.indices) target.sum[k] += gone.sum[k]
            target.members.addAll(gone.members)
            gone.active = false
            for (k in 0 until n) {
                if (k == bestI || !groups[k].active) continue
                val d = cosineDistance(target.sum, groups[k].sum)
                if (k < bestI) dist[k][bestI] = d else dist[bestI][k] = d
            }
        }

        val slotOf = HashMap<Long, Group>()
        for (g in groups) if (g.active) g.members.forEach { slotOf[it.id] = g }
        for (s in short) {
            val nearest = embedded.minWith(compareBy<TimedSegment> { gap(s, it) }.thenBy { it.startMs })
            slotOf.getValue(nearest.id).members.add(s)
        }

        return groups
            .filter { it.active }
            .map { g ->
                val members = g.members.sortedWith(compareBy({ it.startMs }, { it.id }))
                g to members
            }.sortedWith(compareBy({ it.second.first().startMs }, { it.second.first().id }))
            .map { (g, members) ->
                SpeakerCluster(
                    segmentIds = members.map { it.id },
                    clipStartsMs =
                        members
                            .sortedWith(compareByDescending<TimedSegment> { it.endMs - it.startMs }.thenBy { it.startMs })
                            .take(CLIPS_PER_SPEAKER)
                            .map { it.startMs }
                            .sorted(),
                    centroid = normalized(g.sum),
                )
            }
    }

    private fun gap(
        a: TimedSegment,
        b: TimedSegment,
    ): Long = maxOf(0L, maxOf(a.startMs, b.startMs) - minOf(a.endMs, b.endMs))
}
