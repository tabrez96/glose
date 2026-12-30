package app.glose.domain.speakers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt
import kotlin.random.Random

class SpeakerClusteringTest {
    private fun seg(
        id: Long,
        startS: Double,
        endS: Double,
    ) = TimedSegment(id, (startS * 1000).toLong(), (endS * 1000).toLong())

    private fun voice(
        axis: Int,
        seed: Int,
    ): FloatArray {
        val random = Random(seed)
        return FloatArray(16) { (if (it == axis) 1f else 0f) + (random.nextFloat() - 0.5f) * 0.1f }
    }

    private val a = 0
    private val b = 1

    /** Segments of 3 s each, one per entry of [axes] (null = voice-less), ids 1.. */
    private fun build(vararg axes: Int): Pair<List<TimedSegment>, Map<Long, FloatArray>> {
        val segments = axes.indices.map { seg(it + 1L, it * 4.0, it * 4.0 + 3) }
        val embeddings = axes.indices.associate { it + 1L to voice(axes[it], it) }
        return segments to embeddings
    }

    @Test
    fun twoVoicesGiveTwoClusters() {
        val (segments, embeddings) = build(a, b, a, b, a, b)
        val clusters = SpeakerClustering.cluster(segments, embeddings)
        assertEquals(2, clusters.size)
        assertEquals(listOf(1L, 3L, 5L), clusters[0].segmentIds)
        assertEquals(listOf(2L, 4L, 6L), clusters[1].segmentIds)
    }

    @Test
    fun oneVoiceGivesOneCluster() {
        val (segments, embeddings) = build(a, a, a, a, a, a)
        val clusters = SpeakerClustering.cluster(segments, embeddings)
        assertEquals(1, clusters.size)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), clusters[0].segmentIds)
    }

    @Test
    fun clustersAreOrderedByFirstAppearance() {
        val (segments, embeddings) = build(b, a, b, a)
        val clusters = SpeakerClustering.cluster(segments, embeddings)
        assertEquals(listOf(1L, 3L), clusters[0].segmentIds)
        assertEquals(listOf(2L, 4L), clusters[1].segmentIds)
    }

    @Test
    fun thresholdKeepsDistinctVoicesApart() {
        val (segments, embeddings) = build(a, b, a, b)
        assertEquals(2, SpeakerClustering.cluster(segments, embeddings, 0.5f).size)
        assertEquals(1, SpeakerClustering.cluster(segments, embeddings, 1.5f).size)
    }

    @Test
    fun noEmbeddingsGivesNoClusters() {
        val (segments, _) = build(a, b)
        assertTrue(SpeakerClustering.cluster(segments, emptyMap()).isEmpty())
        assertTrue(SpeakerClustering.cluster(emptyList(), emptyMap()).isEmpty())
    }

    private fun twoVoicesWithShort(short: TimedSegment): List<SpeakerCluster> {
        val segments = listOf(seg(1, 0.0, 5.0), seg(2, 20.0, 25.0), short)
        val embeddings = mapOf(1L to voice(a, 1), 2L to voice(b, 2))
        return SpeakerClustering.cluster(segments, embeddings)
    }

    @Test
    fun shortSegmentJoinsNearestClusterInTime() {
        val nearA = twoVoicesWithShort(seg(3, 6.0, 6.5))
        assertEquals(listOf(1L, 3L), nearA[0].segmentIds)
        val nearB = twoVoicesWithShort(seg(3, 18.0, 19.0))
        assertEquals(listOf(3L, 2L), nearB[1].segmentIds)
    }

    @Test
    fun shortSegmentOverlappingJoinsThatCluster() {
        val clusters = twoVoicesWithShort(seg(3, 24.5, 25.5))
        assertEquals(listOf(2L, 3L), clusters[1].segmentIds)
    }

    @Test
    fun shortSegmentTieJoinsEarlier() {
        val clusters = twoVoicesWithShort(seg(3, 12.0, 13.0))
        assertEquals(listOf(1L, 3L), clusters[0].segmentIds)
        assertEquals(listOf(2L), clusters[1].segmentIds)
    }

    @Test
    fun threeLongestSegmentsAreClips() {
        val durations = listOf(2.0, 9.0, 4.0, 7.0, 8.0)
        var start = 0.0
        val segments =
            durations.mapIndexed { i, d -> seg(i + 1L, start, start + d).also { start += d + 1 } }
        val embeddings = segments.associate { it.id to voice(a, it.id.toInt()) }
        val cluster = SpeakerClustering.cluster(segments, embeddings).single()
        val expected = listOf(2, 4, 5).map { segments[it - 1].startMs }
        assertEquals(expected, cluster.clipStartsMs)
    }

    @Test
    fun fewerClipsWhenFewerSegments() {
        val (two, twoEmb) = build(a, a)
        assertEquals(
            2,
            SpeakerClustering
                .cluster(two, twoEmb)
                .single()
                .clipStartsMs.size,
        )
        val (one, oneEmb) = build(a)
        assertEquals(
            1,
            SpeakerClustering
                .cluster(one, oneEmb)
                .single()
                .clipStartsMs.size,
        )
    }

    @Test
    fun clipTieTakesEarlierSegment() {
        val (segments, embeddings) = build(a, a, a, a)
        val cluster = SpeakerClustering.cluster(segments, embeddings).single()
        assertEquals(segments.take(3).map { it.startMs }, cluster.clipStartsMs)
    }

    @Test
    fun centroidIsNormalised() {
        val (segments, embeddings) = build(a, a, a)
        val centroid = SpeakerClustering.cluster(segments, embeddings).single().centroid
        assertEquals(1f, sqrt(centroid.sumOf { (it * it).toDouble() }).toFloat(), 1e-5f)
        assertTrue(cosineDistance(centroid, FloatArray(16) { if (it == a) 1f else 0f }) < 0.05f)
    }

    @Test
    fun needsEmbeddingFromOneSecond() {
        assertFalse(SpeakerClustering.needsEmbedding(TimedSegment(1, 0, 999)))
        assertTrue(SpeakerClustering.needsEmbedding(TimedSegment(1, 0, 1000)))
    }

    @Test
    fun mismatchedEmbeddingSizesThrow() {
        val (segments, _) = build(a, b)
        val embeddings = mapOf(1L to FloatArray(4), 2L to FloatArray(5))
        assertThrows(IllegalArgumentException::class.java) {
            SpeakerClustering.cluster(segments, embeddings)
        }
    }
}
