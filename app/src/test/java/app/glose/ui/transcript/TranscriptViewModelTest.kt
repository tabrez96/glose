package app.glose.ui.transcript

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import app.glose.data.ModeRepository
import app.glose.data.RecordingRepository
import app.glose.data.SettingsRepository
import app.glose.data.SpeakerRepository
import app.glose.data.ai.AiAnswerRepository
import app.glose.data.ai.AiResult
import app.glose.data.ai.ApiKeyStore
import app.glose.data.ai.FakeAiClient
import app.glose.data.ai.FakeKeyCipher
import app.glose.data.db.GloseDatabase
import app.glose.domain.ai.AiAnswer
import app.glose.domain.ai.AiAnswerStatus
import app.glose.domain.ai.AiProvider
import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.prompt.PromptBuilder
import app.glose.domain.speakers.SpeakerCluster
import app.glose.playback.FakeAudioPlayer
import app.glose.recording.FakeScheduler
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TranscriptViewModelTest {
    @get:Rule
    val files = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var recordings: RecordingRepository
    private lateinit var speakers: SpeakerRepository
    private lateinit var modes: ModeRepository
    private lateinit var settings: SettingsRepository
    private lateinit var keys: ApiKeyStore
    private val aiClient = FakeAiClient()
    private lateinit var aiAnswers: AiAnswerRepository
    private val scheduler = FakeScheduler()
    private val player = FakeAudioPlayer()
    private val scope = CoroutineScope(SupervisorJob())
    private val viewModelStore = ViewModelStore()
    private val now = Instant.parse("2026-12-10T12:00:00Z")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        recordings = RecordingRepository(db.recordingDao(), db.segmentDao(), files.root)
        speakers = SpeakerRepository(db.speakerDao())
        modes = ModeRepository(db.modeDao())
        settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { File(files.root, "settings.preferences_pb") })
        keys = ApiKeyStore(PreferenceDataStoreFactory.create(scope = scope) { File(files.root, "keys.preferences_pb") }, FakeKeyCipher())
        aiAnswers = AiAnswerRepository(db.aiAnswerDao(), keys, aiClient, scope, Clock.fixed(now, ZoneOffset.UTC))
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun eventually(check: suspend () -> Boolean) =
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { while (!check()) delay(10) }
        }

    private fun viewModel() =
        ViewModelProvider(
            viewModelStore,
            viewModelFactory {
                initializer {
                    TranscriptViewModel(
                        recordings,
                        speakers,
                        modes,
                        settings,
                        scheduler,
                        { player },
                        files.root,
                        Clock.fixed(now, ZoneOffset.UTC),
                        aiAnswers,
                        keys,
                    )
                }
            },
        )[TranscriptViewModel::class.java]

    /** A recording with two segments: 0-1 s "Hello LTV" and 1-2 s "World". */
    private suspend fun recording(
        status: RecordingStatus = RecordingStatus.READY,
        context: String? = "Mortgage meeting",
    ): Long {
        modes.ensureSeeded()
        val learn = modes.getDefault()
        val id = recordings.create(learn.id, "LTV, ERC", now.toEpochMilli())
        val base = recordings.getRecording(id)!!
        recordings.update(base.copy(context = context, durationMs = 2_000, status = status, progress = 40))
        recordings.saveChunk(
            id,
            listOf(Segment(0, 0, 0, 1_000, "Hello LTV", null, false), Segment(0, 0, 1_000, 2_000, "World", null, false)),
            2_000,
            40,
        )
        return id
    }

    private suspend fun TranscriptViewModel.loaded(id: Long): TranscriptUiState {
        load(id)
        val collector = scope.launch { state.collect {} }
        eventually { state.value.segments.size == 2 }
        collector.cancel()
        return state.value
    }

    private fun TranscriptViewModel.keepCollecting() = scope.launch { state.collect {} }

    @Test
    fun mapsReadyRecording() =
        runTest {
            val id = recording()
            val state = viewModel().loaded(id)
            assertEquals(TranscriptStatus.READY, state.status)
            assertEquals("Mortgage meeting", state.title)
            assertEquals(listOf("00:00", "00:01"), state.segments.map { it.time })
            assertEquals(listOf("LTV", "ERC"), state.words)
            assertEquals("Learn", state.modeName)
            assertFalse(state.loading)
        }

    @Test
    fun queuedMapsToTranscribingWithTimeLeft() =
        runTest {
            val id = recording(RecordingStatus.QUEUED)
            val state = viewModel().loaded(id)
            assertEquals(TranscriptStatus.TRANSCRIBING, state.status)
            assertEquals("About 1 minute left.", state.timeLeft)
        }

    @Test
    fun editTextSavesAndMarksEdited() =
        runTest {
            val id = recording()
            val vm = viewModel()
            val row = vm.loaded(id).segments[0]
            vm.keepCollecting()
            vm.onEditText(row, "  Hello, LTV ")
            eventually { recordings.getSegments(id)[0].edited }
            assertEquals("Hello, LTV", recordings.getSegments(id)[0].text)
            eventually {
                vm.state.value.segments[0]
                    .edited
            }
            assertEquals(
                "Hello, LTV",
                vm.state.value.segments[0]
                    .text,
            )
        }

    @Test
    fun editTextIgnoresUnchangedAndBlank() =
        runTest {
            val id = recording()
            val vm = viewModel()
            val row = vm.loaded(id).segments[0]
            vm.onEditText(row, "Hello LTV")
            vm.onEditText(row, "   ")
            delay(200)
            assertFalse(recordings.getSegments(id)[0].edited)
        }

    @Test
    fun tryAgainQueuesAndEnqueues() =
        runTest {
            val id = recording(RecordingStatus.FAILED)
            val vm = viewModel()
            vm.loaded(id)
            vm.onTryAgain()
            eventually { scheduler.retried.isNotEmpty() }
            assertEquals(listOf(id), scheduler.retried)
            assertEquals(RecordingStatus.QUEUED, recordings.getRecording(id)!!.status)
        }

    @Test
    fun sendToAiBuildsPreviewForRecordingMode() =
        runTest {
            val id = recording()
            val vm = viewModel()
            vm.load(id)
            val collector = scope.launch { vm.sendToAi.collect {} }
            val learn = modes.getDefault()
            eventually { vm.sendToAi.value.preview != "" }
            assertEquals(learn.id, vm.sendToAi.value.selectedModeId)
            assertEquals(
                PromptBuilder.build(learn.template, "Mortgage meeting", emptyList(), recordings.getSegments(id)),
                vm.sendToAi.value.preview,
            )
            collector.cancel()
        }

    @Test
    fun changingSendModeUpdatesPreview() =
        runTest {
            val id = recording()
            val vm = viewModel()
            vm.load(id)
            val collector = scope.launch { vm.sendToAi.collect {} }
            val learn = modes.getDefault()
            val meeting = modes.observeModes().first().first { it.id != learn.id }
            eventually { vm.sendToAi.value.preview != "" }
            vm.onSendModeSelected(meeting.id)
            eventually { vm.sendToAi.value.selectedModeId == meeting.id }
            val preview = vm.sendToAi.value.preview
            assertTrue(preview.startsWith(meeting.template.substringBefore("{{")))
            assertEquals(learn.id, recordings.getRecording(id)!!.modeId)
            vm.openSendToAi()
            eventually { vm.sendToAi.value.selectedModeId == learn.id }
            collector.cancel()
        }

    @Test
    fun segmentTapSeeksToStartAndPlays() =
        runTest {
            val id = recording()
            val recording: Recording = recordings.getRecording(id)!!
            File(files.root, recording.audioPath).apply { parentFile!!.mkdirs() }.writeText("audio")
            val vm = viewModel()
            val row = vm.loaded(id).segments[1]
            vm.keepCollecting()
            vm.onSegmentTap(row)
            eventually { player.isPlaying }
            assertEquals(listOf(1_000L), player.seeks)
            eventually { vm.state.value.playingSegmentId == row.id }
            vm.stopPlayback()
            assertTrue(player.released)
            assertNull(vm.state.value.playingSegmentId)
        }

    @Test
    fun missingAudioDoesNothing() =
        runTest {
            val id = recording()
            val vm = viewModel()
            val row = vm.loaded(id).segments[0]
            vm.onSegmentTap(row)
            vm.onPlayPause()
            delay(100)
            assertTrue(player.seeks.isEmpty())
            assertFalse(player.isPlaying)
        }

    @Test
    fun saveDetailsUpdatesRecording() =
        runTest {
            val id = recording()
            val vm = viewModel()
            vm.loaded(id)
            vm.onSaveDetails("  New\ncontext ", 5, " ERC ")
            eventually { recordings.getRecording(id)!!.modeId == 5L }
            val saved = recordings.getRecording(id)!!
            assertEquals("New context", saved.context)
            assertEquals("ERC", saved.vocabulary)
        }

    @Test
    fun deletedRecordingIsMissing() =
        runTest {
            val id = recording()
            val vm = viewModel()
            vm.loaded(id)
            vm.keepCollecting()
            vm.onDelete()
            eventually { vm.state.value.missing }
        }

    @Test
    fun failureMessageCopy() {
        assertTrue(failureMessage(null).startsWith("Your phone stopped Glose"))
        assertEquals("The audio file for this recording is missing.", failureMessage(app.glose.transcription.FailureReason.AUDIO_MISSING))
        assertEquals("Transcription failed. The recording is safe.", failureMessage("Transcription failed."))
    }

    @Test
    fun shareTextJoinsTitleAndSegments() =
        runTest {
            val id = recording()
            val vm = viewModel()
            vm.loaded(id)
            assertEquals("Mortgage meeting\n\nHello LTV\n\nWorld", vm.shareText())
        }

    private suspend fun withSpeakers(id: Long) {
        val ids = recordings.getSegments(id).map { it.id }
        speakers.saveClusters(
            id,
            listOf(
                SpeakerCluster(listOf(ids[0]), listOf(0L), floatArrayOf(1f)),
                SpeakerCluster(listOf(ids[1]), listOf(1_000L), floatArrayOf(1f)),
            ),
        )
        db.openHelper.writableDatabase.execSQL("UPDATE speaker SET name = 'Priya Nair', role = 'adviser' WHERE number = 1")
    }

    @Test
    fun segmentsCarrySpeakerLabels() =
        runTest {
            val id = recording()
            withSpeakers(id)
            val state = viewModel().loaded(id)
            assertEquals(listOf("Priya Nair (adviser)", "Speaker 2"), state.segments.map { it.speaker?.label })
            assertEquals(listOf("Priya Nair (adviser)", "Speaker 2"), state.speakers.map { it.label })
        }

    @Test
    fun changeSpeakerUpdatesSegment() =
        runTest {
            val id = recording()
            withSpeakers(id)
            val vm = viewModel()
            val state = vm.loaded(id)
            vm.onChangeSpeaker(state.segments[0], state.speakers[1].id)
            eventually {
                recordings
                    .getSegments(id)
                    .map { it.speakerId }
                    .distinct()
                    .size == 1
            }
            assertEquals(state.speakers[1].id, recordings.getSegments(id)[0].speakerId)
        }

    @Test
    fun someoneElseAddsSpeaker() =
        runTest {
            val id = recording()
            withSpeakers(id)
            val vm = viewModel()
            val state = vm.loaded(id)
            vm.onSomeoneElse(state.segments[0])
            eventually { speakers.getSpeakers(id).size == 3 }
            assertEquals(3, speakers.getSpeakers(id).last().index)
        }

    @Test
    fun shareTextUsesSpeakerLines() =
        runTest {
            val id = recording()
            withSpeakers(id)
            val vm = viewModel()
            vm.loaded(id)
            assertEquals("Mortgage meeting\n\nPriya Nair (adviser): Hello LTV\nSpeaker 2: World", vm.shareText())
        }

    @Test
    fun sendSavesTheAnswerAndReportsItsId() =
        runTest {
            val id = recording()
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            aiClient.reply = CompletableDeferred(AiResult.Answer("Explained"))
            val vm = viewModel()
            vm.load(id)
            val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.sendToAi.collect {} }
            eventually {
                vm.sendToAi.value.preview
                    .isNotEmpty() &&
                    vm.sendToAi.value.providers
                        .any { it.hasKey }
            }
            val sent = CompletableDeferred<Long>()
            vm.onSend(AiProvider.CLAUDE) { sent.complete(it) }
            val answerId = withContext(Dispatchers.Default) { withTimeout(5_000) { sent.await() } }
            eventually { aiAnswers.observe(answerId).first()?.text == "Explained" }
            assertEquals(vm.sendToAi.value.preview, aiClient.calls.single().prompt)
            assertTrue(keys.config(AiProvider.CLAUDE).sendConfirmed)
            collector.cancel()
        }

    @Test
    fun nothingIsSentUntilSendIsCalled() =
        runTest {
            val id = recording()
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            val vm = viewModel()
            vm.load(id)
            val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.sendToAi.collect {} }
            eventually {
                vm.sendToAi.value.providers
                    .any { it.hasKey }
            }
            assertTrue(aiClient.calls.isEmpty())
            collector.cancel()
        }

    @Test
    fun answersSummaryCountsKeptAnswersAndNamesTheLatest() {
        fun answer(
            id: Long,
            status: AiAnswerStatus,
            at: String,
        ) = AiAnswer(id, 1, AiProvider.CLAUDE, "Sonnet 5.5", "Learn", "r", null, status, null, Instant.parse(at).toEpochMilli())
        val list =
            listOf(
                answer(3, AiAnswerStatus.FAILED, "2026-12-10T11:30:00Z"),
                answer(2, AiAnswerStatus.DONE, "2026-12-10T10:52:00Z"),
                answer(1, AiAnswerStatus.DONE, "2026-12-09T10:52:00Z"),
            )
        val summary = answersSummary(list, now, ZoneOffset.UTC, Locale.UK)
        assertEquals(AnswersSummary("2 AI answers", 2, "Latest: Claude, Learn, today 10:52"), summary)
        assertNull(answersSummary(list.take(1), now, ZoneOffset.UTC, Locale.UK))
        assertNull(answersSummary(emptyList(), now, ZoneOffset.UTC, Locale.UK))
    }
}
