package app.glose.data

import androidx.room.Room
import app.glose.data.db.GloseDatabase
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.model.SpeakerStatus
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
class RecordingRepositoryTest {
    private lateinit var db: GloseDatabase
    private lateinit var repository: RecordingRepository

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository = RecordingRepository(db.recordingDao(), db.segmentDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun createStartsRecordingWithAudioPath() =
        runTest {
            val id = repository.create(modeId = 7, vocabulary = "kubelet", createdAt = 10)
            val recording = repository.getRecording(id)!!
            assertEquals(RecordingStatus.RECORDING, recording.status)
            assertEquals(SpeakerStatus.NONE, recording.speakerStatus)
            assertEquals(0, recording.progress)
            assertEquals(7L, recording.modeId)
            assertEquals("kubelet", recording.vocabulary)
            assertEquals("recordings/$id.m4a", recording.audioPath)
        }

    @Test
    fun deleteRemovesSegments() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            repository.saveChunk(id, listOf(Segment(99, 0, 0, 500, "hello", null, false)), 500, 10)
            assertEquals(1, repository.getSegments(id).size)
            assertEquals(id, repository.getSegments(id).single().recordingId)
            repository.delete(id)
            assertTrue(repository.getSegments(id).isEmpty())
        }
}
