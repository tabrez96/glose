package app.glose.recording

import androidx.room.Room
import app.glose.data.RecordingRepository
import app.glose.data.db.GloseDatabase
import app.glose.domain.model.RecordingStatus
import app.glose.domain.recording.PauseReason
import app.glose.domain.recording.RecordingState
import app.glose.transcription.TranscriptionScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

private class FakeRecorder : RecorderController {
    val calls = mutableListOf<String>()
    val files = mutableListOf<File>()
    var failOnStart = false
    var failOnStop = false

    override fun start(output: File) {
        calls += "start"
        files += output
        if (failOnStart) throw IOException("no mic")
    }

    override fun pause() {
        calls += "pause"
    }

    override fun resume() {
        calls += "resume"
    }

    override fun stop() {
        calls += "stop"
        if (failOnStop) throw RuntimeException("nothing recorded")
    }

    override fun maxAmplitude() = 0
}

private class FakeScheduler : TranscriptionScheduler {
    val enqueued = mutableListOf<Long>()

    override fun enqueue(recordingId: Long) {
        enqueued += recordingId
    }
}

@RunWith(RobolectricTestRunner::class)
class RecordingSessionTest {
    @get:Rule
    val files = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var repository: RecordingRepository
    private val recorder = FakeRecorder()
    private val scheduler = FakeScheduler()
    private var now = 0L
    private lateinit var session: RecordingSession

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository = RecordingRepository(db.recordingDao(), db.segmentDao(), files.root)
        session =
            RecordingSession(
                recorder,
                repository,
                scheduler,
                { now },
                Clock.fixed(Instant.ofEpochMilli(100), ZoneOffset.UTC),
                files.root,
            )
    }

    @After
    fun tearDown() = db.close()

    private suspend fun rows() = repository.observeRecordings().first()

    private fun activeId() = (session.state.value as RecordingState.Active).recordingId

    @Test
    fun startCreatesRecordingAndGoesActive() =
        runTest {
            assertTrue(session.start(1, "Learn", ""))
            val state = session.state.value as RecordingState.Active
            assertFalse(state.paused)
            assertEquals(RecordingStatus.RECORDING, repository.getRecording(state.recordingId)!!.status)
            assertEquals(File(files.root, "recordings/${state.recordingId}.m4a"), recorder.files.single())
        }

    @Test
    fun pauseAndResumeKeepOneFile() =
        runTest {
            session.start(1, "Learn", "")
            val id = activeId()
            val path = repository.getRecording(id)!!.audioPath
            session.pause()
            session.resume()
            session.stop()
            assertEquals(listOf("start", "pause", "resume", "stop"), recorder.calls)
            assertEquals(1, recorder.files.size)
            assertEquals(path, repository.getRecording(id)!!.audioPath)
        }

    @Test
    fun pauseSetsPausedAndResumeSetsRecording() =
        runTest {
            session.start(1, "Learn", "")
            val id = activeId()
            session.pause()
            assertTrue((session.state.value as RecordingState.Active).paused)
            assertEquals(RecordingStatus.PAUSED, repository.getRecording(id)!!.status)
            session.resume()
            assertFalse((session.state.value as RecordingState.Active).paused)
            assertEquals(RecordingStatus.RECORDING, repository.getRecording(id)!!.status)
        }

    @Test
    fun callPauseSetsReasonCall() =
        runTest {
            session.start(1, "Learn", "")
            val id = activeId()
            session.pause(PauseReason.CALL)
            val state = session.state.value as RecordingState.Active
            assertTrue(state.paused)
            assertEquals(PauseReason.CALL, state.pauseReason)
            assertEquals(RecordingStatus.PAUSED, repository.getRecording(id)!!.status)
            assertEquals(listOf("start", "pause"), recorder.calls)
        }

    @Test
    fun resumeAfterCallClearsReason() =
        runTest {
            session.start(1, "Learn", "")
            session.pause(PauseReason.CALL)
            session.resume()
            val state = session.state.value as RecordingState.Active
            assertFalse(state.paused)
            assertEquals(null, state.pauseReason)
        }

    @Test
    fun callDuringUserPauseKeepsUserReason() =
        runTest {
            session.start(1, "Learn", "")
            session.pause()
            session.pause(PauseReason.CALL)
            assertEquals(PauseReason.USER, (session.state.value as RecordingState.Active).pauseReason)
            assertEquals(listOf("start", "pause"), recorder.calls)
        }

    @Test
    fun stopStoresDurationQueuesAndEnqueues() =
        runTest {
            session.start(1, "Learn", "")
            val id = activeId()
            now = 3_000
            session.pause()
            now = 5_000
            session.resume()
            now = 9_000
            session.stop()
            val row = repository.getRecording(id)!!
            assertEquals(7_000, row.durationMs)
            assertEquals(RecordingStatus.QUEUED, row.status)
            assertEquals(listOf(id), scheduler.enqueued)
            assertEquals(RecordingState.Idle, session.state.value)
        }

    @Test
    fun secondStartIsIgnored() =
        runTest {
            assertTrue(session.start(1, "Learn", ""))
            assertFalse(session.start(1, "Learn", ""))
            assertEquals(1, rows().size)
        }

    @Test
    fun secondStartWhileActiveKeepsRecordingAndMakesNoRecorderCalls() =
        runTest {
            session.start(1, "Learn", "")
            val before = session.state.value
            val calls = recorder.calls.toList()
            assertFalse(session.start(1, "Learn", ""))
            assertEquals(before, session.state.value)
            assertTrue(session.state.value is RecordingState.Active)
            assertEquals(calls, recorder.calls.toList())
        }

    @Test
    fun failedStartDeletesRow() =
        runTest {
            recorder.failOnStart = true
            assertFalse(session.start(1, "Learn", ""))
            assertTrue(rows().isEmpty())
            assertEquals(RecordingState.Idle, session.state.value)
        }

    @Test
    fun failedStopDeletesRowAndDoesNotEnqueue() =
        runTest {
            session.start(1, "Learn", "")
            recorder.failOnStop = true
            session.stop()
            assertTrue(rows().isEmpty())
            assertTrue(scheduler.enqueued.isEmpty())
            assertEquals(RecordingState.Idle, session.state.value)
        }

    @Test
    fun commandsWhileIdleDoNothing() =
        runTest {
            session.pause()
            session.resume()
            session.stop()
            assertTrue(recorder.calls.isEmpty())
        }

    @Test
    fun pauseTwiceAndResumeWhileRunningDoNothing() =
        runTest {
            session.start(1, "Learn", "")
            session.resume()
            session.pause()
            session.pause()
            assertEquals(listOf("start", "pause"), recorder.calls)
        }
}
