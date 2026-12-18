package app.glose.data

import androidx.room.Room
import app.glose.data.db.GloseDatabase
import app.glose.data.db.RecordingEntity
import app.glose.data.db.SegmentEntity
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.SpeakerStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RecordingDaoTest {
    private lateinit var db: GloseDatabase

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() = db.close()

    private fun recording(createdAt: Long = 1L) =
        RecordingEntity(
            createdAt = createdAt,
            durationMs = 0,
            audioPath = "",
            context = null,
            modeId = 1,
            vocabulary = "",
            status = RecordingStatus.READY,
            progress = 0,
            transcribedUntilMs = 0,
            failureReason = null,
            speakerStatus = SpeakerStatus.NONE,
        )

    private fun segment(
        recordingId: Long,
        startMs: Long,
    ) = SegmentEntity(
        recordingId = recordingId,
        startMs = startMs,
        endMs = startMs + 500,
        text = "t$startMs",
        speakerId = null,
        edited = false,
    )

    @Test
    fun insertAndReadRecording() =
        runTest {
            val id = db.recordingDao().insert(recording())
            val expected = recording().copy(id = id)
            assertEquals(expected, db.recordingDao().get(id))
            assertEquals(listOf(expected), db.recordingDao().observeAll().first())
        }

    @Test
    fun observeAllIsNewestFirst() =
        runTest {
            db.recordingDao().insert(recording(createdAt = 1))
            db.recordingDao().insert(recording(createdAt = 2))
            assertEquals(
                listOf(2L, 1L),
                db
                    .recordingDao()
                    .observeAll()
                    .first()
                    .map { it.createdAt },
            )
        }

    @Test
    fun segmentsAreOrderedByStartMs() =
        runTest {
            val id = db.recordingDao().insert(recording())
            db.segmentDao().insertAll(listOf(segment(id, 3000), segment(id, 1000), segment(id, 2000)))
            val expected = listOf(1000L, 2000L, 3000L)
            assertEquals(expected, db.segmentDao().getForRecording(id).map { it.startMs })
            assertEquals(
                expected,
                db
                    .segmentDao()
                    .observeForRecording(id)
                    .first()
                    .map { it.startMs },
            )
        }

    @Test
    fun deletingRecordingDeletesItsSegments() =
        runTest {
            val id = db.recordingDao().insert(recording())
            val other = db.recordingDao().insert(recording())
            db.segmentDao().insertAll(listOf(segment(id, 0), segment(other, 0)))
            db.recordingDao().delete(id)
            assertTrue(db.segmentDao().getForRecording(id).isEmpty())
            assertEquals(1, db.segmentDao().getForRecording(other).size)
        }

    @Test
    fun saveChunkStoresSegmentsAndProgress() =
        runTest {
            val id = db.recordingDao().insert(recording())
            db.segmentDao().saveChunk(id, listOf(segment(id, 0), segment(id, 1000)), 300000, 50)
            val saved = db.recordingDao().get(id)!!
            assertEquals(300000L, saved.transcribedUntilMs)
            assertEquals(50, saved.progress)
            assertEquals(2, db.segmentDao().getForRecording(id).size)
        }

    @Test
    fun updateDetailsChangesOnlyDetails() =
        runTest {
            val id = db.recordingDao().insert(recording())
            db.recordingDao().updateDetails(id, "About a flat", 3, "LTV")
            val row = db.recordingDao().get(id)!!
            assertEquals(recording().copy(id = id, context = "About a flat", modeId = 3, vocabulary = "LTV"), row)
        }

    @Test
    fun setDurationAndStatusLeavesContextUntouched() =
        runTest {
            val id = db.recordingDao().insert(recording().copy(context = "About a flat"))
            db.recordingDao().setDurationAndStatus(id, 5_000, RecordingStatus.QUEUED)
            val row = db.recordingDao().get(id)!!
            assertEquals("About a flat", row.context)
            assertEquals(5_000L, row.durationMs)
            assertEquals(RecordingStatus.QUEUED, row.status)
            db.recordingDao().setStatus(id, RecordingStatus.PAUSED)
            assertEquals(RecordingStatus.PAUSED, db.recordingDao().get(id)!!.status)
        }
}
