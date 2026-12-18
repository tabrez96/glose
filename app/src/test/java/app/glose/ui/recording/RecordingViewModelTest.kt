package app.glose.ui.recording

import androidx.room.Room
import app.glose.data.ModeRepository
import app.glose.data.RecordingRepository
import app.glose.data.db.GloseDatabase
import app.glose.domain.recording.PauseReason
import app.glose.domain.recording.RecordingState
import app.glose.recording.FakeCommands
import app.glose.recording.FakeRecorder
import app.glose.recording.FakeScheduler
import app.glose.recording.RecordingSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class RecordingViewModelTest {
    @get:Rule
    val files = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var recordings: RecordingRepository
    private lateinit var modes: ModeRepository
    private lateinit var session: RecordingSession
    private val commands = FakeCommands()
    private var now = 0L

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        recordings = RecordingRepository(db.recordingDao(), db.segmentDao(), files.root)
        modes = ModeRepository(db.modeDao())
        session =
            RecordingSession(
                FakeRecorder(),
                recordings,
                FakeScheduler(),
                { now },
                Clock.fixed(Instant.ofEpochMilli(100), ZoneOffset.UTC),
                files.root,
            )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    /** Room's suspend queries run on its own executor, so wait for them in real time. */
    private suspend fun eventually(check: suspend () -> Boolean) =
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { while (!check()) delay(10) }
        }

    private fun viewModel() = RecordingViewModel(session, recordings, modes, commands) { now }

    private suspend fun startRecording(vocabulary: String = "LTV"): Long {
        modes.ensureSeeded()
        val learn = modes.getDefault()
        session.start(learn.id, learn.name, vocabulary)
        return (session.state.value as RecordingState.Active).recordingId
    }

    @Test
    fun loadsDetailsFromRow() =
        runTest {
            val id = startRecording("LTV, ERC")
            recordings.updateDetails(id, "About a flat", 1, "LTV, ERC")
            val vm = viewModel()
            eventually { vm.context == "About a flat" }
            assertEquals("LTV, ERC", vm.vocabulary)
        }

    @Test
    fun contextIsSavedToRecording() =
        runTest {
            val vm = viewModel()
            val id = startRecording()
            eventually { vm.vocabulary == "LTV" }
            vm.onContextChange("Mortgage\nadviser ")
            assertEquals("Mortgage adviser ", vm.context)
            eventually { recordings.getRecording(id)!!.context == "Mortgage adviser" }
            vm.onContextChange("   ")
            eventually { recordings.getRecording(id)!!.context == null }
        }

    @Test
    fun vocabularyIsSavedToRecording() =
        runTest {
            val vm = viewModel()
            val id = startRecording()
            eventually { vm.vocabulary == "LTV" }
            vm.onVocabularyChange("LTV, ERC")
            eventually { recordings.getRecording(id)!!.vocabulary == "LTV, ERC" }
        }

    @Test
    fun modeIsSavedToRecordingAndNotificationNameUpdates() =
        runTest {
            val vm = viewModel()
            val id = startRecording()
            eventually { vm.vocabulary == "LTV" }
            val meeting = modes.observeModes().first().first { it.name == "Meeting" }
            vm.onModeSelected(ModeChoice(meeting.id, meeting.name))
            eventually { recordings.getRecording(id)!!.modeId == meeting.id }
            assertEquals("Meeting", (session.state.value as RecordingState.Active).modeName)
            val state = vm.state.first { it.selectedModeId == meeting.id }
            assertEquals(listOf("Learn", "Meeting"), state.modes.map { it.name })
        }

    @Test
    fun pauseResumeAndStopCallCommands() =
        runTest {
            val vm = viewModel()
            startRecording()
            val seen = vm.state.first { !it.loading }
            assertFalse(seen.paused)
            vm.onPauseResume()
            session.pause()
            vm.state.first { it.paused }
            vm.onPauseResume()
            vm.onStop()
            assertEquals(listOf("pause", "resume", "stop"), commands.calls)
        }

    @Test
    fun callPauseShowsInterruptedState() =
        runTest {
            val vm = viewModel()
            startRecording()
            now = 4_000
            session.pause(PauseReason.CALL)
            val state = vm.state.first { it.paused }
            assertEquals(PauseReason.CALL, state.pauseReason)
            assertEquals(4_000L, state.elapsedMs)
        }

    @Test
    fun editAfterRecordingEndedDoesNotChangeThatRecording() =
        runTest {
            val vm = viewModel()
            val id = startRecording()
            eventually { vm.vocabulary == "LTV" }
            session.stop()
            eventually { vm.vocabulary.isEmpty() }
            vm.onVocabularyChange("late edit")
            delay(200)
            assertEquals("LTV", recordings.getRecording(id)!!.vocabulary)
        }

    @Test
    fun newSessionAfterIdleDoesNotStartFinished() =
        runTest {
            val vm = viewModel()
            startRecording()
            val collector = launch { vm.state.collect {} }
            vm.state.first { !it.loading && !it.finished }
            session.stop()
            vm.state.first { it.finished }
            collector.cancel()
            // The state stops being shared after 5 s without collectors.
            withContext(Dispatchers.Default) { delay(5_500) }
            startRecording()
            assertFalse(vm.state.first().finished)
        }

    @Test
    fun idleSessionFinishesScreen() =
        runTest {
            val vm = viewModel()
            startRecording()
            assertFalse(vm.state.first { !it.loading }.finished)
            session.stop()
            assertTrue(vm.state.first { it.finished }.finished)
        }
}
