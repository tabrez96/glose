package app.glose.data

import androidx.room.Room
import app.glose.data.db.GloseDatabase
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.model.SpeakerStatus
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class RecordingRepositoryTest {
    @get:Rule
    val files = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var repository: RecordingRepository

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository = RecordingRepository(db.recordingDao(), db.segmentDao(), files.root)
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

    @Test
    fun deleteRemovesAudioFileAndSegments() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            val file = File(files.root, audioPathFor(id)).apply { parentFile!!.mkdirs() }
            file.writeText("audio")
            repository.saveChunk(id, listOf(Segment(0, 0, 0, 500, "hello", null, false)), 500, 10)
            assertTrue(file.exists())

            repository.delete(id)

            assertFalse(file.exists())
            assertNull(repository.getRecording(id))
            assertTrue(repository.getSegments(id).isEmpty())
        }

    @Test
    fun deleteKeepsRowsWhenTheFileCantBeRemoved() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            // A non-empty directory at the audio path can't be deleted, like a file in a read-only folder.
            val blocked = File(files.root, audioPathFor(id)).apply { mkdirs() }
            File(blocked, "child").writeText("x")

            assertFalse(repository.delete(id))

            assertTrue(blocked.exists())
            assertNotNull(repository.getRecording(id))
        }

    @Test
    fun deleteWithoutAudioFileRemovesRows() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            repository.delete(id)
            assertNull(repository.getRecording(id))
        }

    @Test
    fun deleteOfMissingIdDoesNothing() =
        runTest {
            repository.delete(404)
        }

    @Test
    fun recordingIdsWithTextEscapesWildcards() =
        runTest {
            val a = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            val b = repository.create(modeId = 1, vocabulary = "", createdAt = 2)
            repository.saveChunk(a, listOf(Segment(0, 0, 0, 500, "50% off Kubelet", null, false)), 500, 10)
            repository.saveChunk(b, listOf(Segment(0, 0, 0, 500, "500 off", null, false)), 500, 10)

            assertEquals(setOf(a), repository.recordingIdsWithText("50%"))
            assertEquals(setOf(a), repository.recordingIdsWithText("kubelet"))
            assertTrue(repository.recordingIdsWithText("5_0").isEmpty())
        }

    @Test
    fun startTranscriptionSetsStatusAndClearsReason() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            repository.failTranscription(id, "old")
            repository.startTranscription(id)
            val recording = repository.getRecording(id)!!
            assertEquals(RecordingStatus.TRANSCRIBING, recording.status)
            assertNull(recording.failureReason)
        }

    @Test
    fun finishTranscriptionSetsReadyAt100() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            repository.finishTranscription(id)
            val recording = repository.getRecording(id)!!
            assertEquals(RecordingStatus.READY, recording.status)
            assertEquals(100, recording.progress)
        }

    @Test
    fun failTranscriptionStoresReason() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            repository.failTranscription(id, "Transcription failed.")
            val recording = repository.getRecording(id)!!
            assertEquals(RecordingStatus.FAILED, recording.status)
            assertEquals("Transcription failed.", recording.failureReason)
        }

    @Test
    fun updateSegmentTextMarksEdited() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            repository.saveChunk(id, listOf(Segment(0, 0, 0, 500, "helo", null, false)), 500, 10)
            val segmentId = repository.getSegments(id).single().id

            repository.updateSegmentText(segmentId, "hello")

            val segment = repository.getSegments(id).single()
            assertEquals("hello", segment.text)
            assertTrue(segment.edited)
        }

    @Test
    fun queueTranscriptionSetsQueued() =
        runTest {
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = 1)
            repository.failTranscription(id, "boom")

            repository.queueTranscription(id)

            assertEquals(RecordingStatus.QUEUED, repository.getRecording(id)!!.status)
        }
}
