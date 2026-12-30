package app.glose.data

import androidx.room.Room
import app.glose.data.db.GloseDatabase
import app.glose.domain.model.Segment
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.recordings.SpeakerTally
import app.glose.domain.speakers.SpeakerCluster
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SpeakerRepositoryTest {
    @get:Rule
    val files = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var recordings: RecordingRepository
    private lateinit var speakers: SpeakerRepository

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        recordings = RecordingRepository(db.recordingDao(), db.segmentDao(), files.root)
        speakers = SpeakerRepository(db.speakerDao())
    }

    @After
    fun tearDown() = db.close()

    private fun cluster(
        vararg segmentIds: Long,
        clipStart: Long = 0,
    ) = SpeakerCluster(segmentIds.toList(), listOf(clipStart), floatArrayOf(1f, 0f))

    /** A recording with three segments: 0 s, 41 s and 52 s. */
    private suspend fun seed(): Pair<Long, List<Long>> {
        val id = recordings.create(modeId = 1, vocabulary = "", createdAt = 10)
        val starts = listOf(0L, 41_000L, 52_000L)
        recordings.saveChunk(id, starts.map { Segment(0, 0, it, it + 1_000, "text $it", null, false) }, 60_000, 100)
        return id to recordings.getSegments(id).map { it.id }
    }

    @Test
    fun setSegmentSpeakerChangesOnlyThatSegment() =
        runTest {
            val (rec, segs) = seed()
            val (other, otherSegs) = seed()
            speakers.saveClusters(rec, listOf(cluster(segs[0], segs[1]), cluster(segs[2])))
            speakers.saveClusters(other, listOf(cluster(otherSegs[0], otherSegs[1], otherSegs[2])))
            val list = speakers.getSpeakers(rec)
            val before = recordings.getSegments(rec).map { it.speakerId }

            speakers.setSegmentSpeaker(segs[1], list[1].id)

            val after = recordings.getSegments(rec).map { it.speakerId }
            assertEquals(before[0], after[0])
            assertEquals(list[1].id, after[1])
            assertEquals(before[2], after[2])
            val otherSpeaker = speakers.getSpeakers(other).single().id
            assertEquals(listOf(otherSpeaker, otherSpeaker, otherSpeaker), recordings.getSegments(other).map { it.speakerId })
        }

    @Test
    fun addSpeakerForSegmentCreatesNextNumber() =
        runTest {
            val (rec, segs) = seed()
            speakers.saveClusters(rec, listOf(cluster(segs[0], segs[1]), cluster(segs[2])))
            speakers.setStatus(rec, SpeakerStatus.NAMED)

            val id = speakers.addSpeakerForSegment(rec, segs[1], 52_000)

            val list = speakers.getSpeakers(rec)
            assertEquals(listOf(1, 2, 3), list.map { it.index })
            val added = list.last()
            assertEquals(id, added.id)
            assertNull(added.name)
            assertNull(added.role)
            val entity = db.speakerDao().getForRecording(rec).last()
            assertTrue(entity.centroid.isEmpty())
            assertEquals("52000", entity.clipStartsMs)
            val owners = recordings.getSegments(rec).map { it.speakerId }
            assertEquals(id, owners[1])
            assertEquals(1, owners.count { it == id })
            assertEquals(SpeakerStatus.NEEDS_NAMES, recordings.getRecording(rec)!!.speakerStatus)
        }

    @Test
    fun addSpeakerForSegmentOnRecordingWithoutSpeakers() =
        runTest {
            val (rec, segs) = seed()
            speakers.addSpeakerForSegment(rec, segs[0], 0)
            assertEquals(listOf(1), speakers.getSpeakers(rec).map { it.index })
        }

    @Test
    fun observeTalliesCountsTotalAndUnnamed() =
        runTest {
            val (rec, segs) = seed()
            seed()
            speakers.saveClusters(rec, listOf(cluster(segs[0], segs[1]), cluster(segs[2])))
            db.openHelper.writableDatabase.execSQL("UPDATE speaker SET name = 'Priya' WHERE number = 1")

            assertEquals(mapOf(rec to SpeakerTally(2, 1)), speakers.observeTallies().first())
        }
}
