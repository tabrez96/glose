package app.glose.ui.recording

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import app.glose.data.RecordingRepository
import app.glose.data.SettingsRepository
import app.glose.data.db.GloseDatabase
import app.glose.domain.recording.RecordingState
import app.glose.recording.FakeCommands
import app.glose.recording.FakeRecorder
import app.glose.recording.FakeScheduler
import app.glose.recording.RecordingSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class RecordStartViewModelTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var recordings: RecordingRepository
    private lateinit var session: RecordingSession
    private val commands = FakeCommands()

    private object SettingsRepositoryStub {
        // Own scope: runBlocking has no TestScope.backgroundScope.
        fun create(dir: File) =
            SettingsRepository(
                PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO)) { File(dir, "stub.preferences_pb") },
            )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        recordings = RecordingRepository(db.recordingDao(), db.segmentDao(), tmp.root)
        session =
            RecordingSession(
                FakeRecorder(),
                recordings,
                FakeScheduler(),
                { 0 },
                Clock.fixed(Instant.ofEpochMilli(100), ZoneOffset.UTC),
                tmp.root,
            )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.settings() =
        SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "settings.preferences_pb") })

    private fun TestScope.viewModel(settings: SettingsRepository = settings()) = RecordStartViewModel(session, settings, commands)

    @Test
    fun consentOnShowsSheet() =
        runTest {
            val vm = viewModel()
            vm.onRecord()
            // DataStore reads on its own thread, so wait in real time.
            withContext(Dispatchers.Default) { withTimeout(5_000) { vm.showConsent.first { it } } }
            assertTrue(vm.showConsent.value)
        }

    @Test
    fun cancelHidesSheetAndStartsNothing() =
        runTest {
            val settings = settings()
            val vm = viewModel(settings)
            vm.onRecord()
            withContext(Dispatchers.Default) { withTimeout(5_000) { vm.showConsent.first { it } } }
            vm.onConsentCancelled()
            assertFalse(vm.showConsent.value)
            assertTrue(commands.calls.isEmpty())
            assertTrue(recordings.observeRecordings().first().isEmpty())
            assertTrue(settings.settings.first().consentReminder)
        }

    @Test
    fun confirmWithDontRemindTurnsSettingOffAndChecksMic() =
        runTest {
            val settings = settings()
            val vm = viewModel(settings)
            vm.onRecord()
            withContext(Dispatchers.Default) { withTimeout(5_000) { vm.showConsent.first { it } } }
            advanceUntilIdle()
            vm.onConsentConfirmed(dontRemindAgain = true)
            assertEquals(RecordStartEvent.CheckMicAndStart, vm.events.first())
            assertFalse(vm.showConsent.value)
            assertFalse(settings.settings.first().consentReminder)
        }

    @Test
    fun confirmWithoutDontRemindKeepsSetting() =
        runTest {
            val settings = settings()
            val vm = viewModel(settings)
            vm.onConsentConfirmed(dontRemindAgain = false)
            advanceUntilIdle()
            assertTrue(settings.settings.first().consentReminder)
            assertEquals(RecordStartEvent.CheckMicAndStart, vm.events.first())
        }

    @Test
    fun consentOffGoesStraightToMicCheck() =
        runTest {
            val settings = settings()
            settings.setConsentReminder(false)
            val vm = viewModel(settings)
            vm.onRecord()
            advanceUntilIdle()
            assertFalse(vm.showConsent.value)
            assertEquals(RecordStartEvent.CheckMicAndStart, vm.events.first())
        }

    @Test
    fun activeRecordingOpensWithoutConsent() =
        runTest {
            session.start(1, "Learn", "")
            val vm = viewModel()
            vm.onRecord()
            advanceUntilIdle()
            assertFalse(vm.showConsent.value)
            assertEquals(RecordStartEvent.OpenRecording, vm.events.first())
            assertTrue(commands.calls.isEmpty())
        }

    @Test
    fun startRecordingOpensOnceActive() =
        runBlocking {
            val vm = RecordStartViewModel(session, SettingsRepositoryStub.create(tmp.root), commands)
            vm.startRecording()
            assertTrue(commands.calls == listOf("start"))
            session.start(1, "Learn", "")
            assertEquals(RecordStartEvent.OpenRecording, vm.events.first())
        }

    @Test
    fun startWithoutPermissionSendsMicDenied() =
        runTest {
            commands.startResult = false
            val vm = viewModel()
            vm.startRecording()
            assertEquals(RecordStartEvent.MicDenied, vm.events.first())
        }

    @Test
    fun startThatNeverBecomesActiveSendsNothing() =
        runTest {
            val vm = viewModel()
            vm.startRecording()
            testScheduler.advanceTimeBy(3_500)
            vm.onMicDenied()
            assertEquals(RecordStartEvent.MicDenied, vm.events.first())
        }
}
