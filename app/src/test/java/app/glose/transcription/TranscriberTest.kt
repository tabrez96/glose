package app.glose.transcription

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import app.glose.data.RecordingRepository
import app.glose.data.SettingsRepository
import app.glose.data.db.GloseDatabase
import app.glose.data.model.ModelRepository
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.SpeechModel
import app.glose.domain.transcription.transcriptionProgress
import app.glose.whisper.WhisperCancelledException
import app.glose.whisper.WhisperException
import app.glose.whisper.WhisperSegment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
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
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Provider

@RunWith(RobolectricTestRunner::class)
class TranscriberTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var recordings: RecordingRepository
    private lateinit var models: ModelRepository
    private val engine = FakeWhisperEngine()
    private val decoder = FakeAudioDecoder()
    private val progress = mutableListOf<Int>()

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(app, GloseDatabase::class.java).allowMainThreadQueries().build()
        recordings = RecordingRepository(db.recordingDao(), db.segmentDao(), tmp.root)
        models = ModelRepository(WorkManager.getInstance(app), tmp.root)
    }

    @After
    fun tearDown() = db.close()

    private fun TestScope.settings() =
        SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "settings.preferences_pb") })

    private fun TestScope.transcriber(
        settings: SettingsRepository = settings(),
        engine: FakeWhisperEngine = this@TranscriberTest.engine,
        decoder: FakeAudioDecoder = this@TranscriberTest.decoder,
    ) = Transcriber(Provider { engine }, decoder, recordings, settings, models, tmp.root)

    private fun writeModel(name: String = "ggml-base.bin") {
        File(tmp.root, "models/$name").apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(4))
    }

    private suspend fun newRecording(
        status: RecordingStatus = RecordingStatus.QUEUED,
        vocabulary: String = "",
        withAudio: Boolean = true,
    ): Long {
        val id = recordings.create(modeId = 1, vocabulary = vocabulary, createdAt = 1)
        recordings.setDurationAndStatus(id, 700_000, status)
        if (withAudio) File(tmp.root, "recordings/$id.m4a").apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(4))
        return id
    }

    private suspend fun Transcriber.runCollecting(id: Long) = run(id) { progress.add(it) }

    @Test
    fun segmentsAreOffsetByChunkStart() =
        runTest {
            writeModel()
            val id = newRecording()
            assertEquals(TranscribeOutcome.DONE, transcriber().runCollecting(id))
            val ranges = decoder.ranges
            assertEquals(0L, ranges.first().first)
            assertEquals(700_000L, ranges.last().second)
            ranges.zipWithNext().forEach { (a, b) -> assertEquals(a.second, b.first) }
            val segments = recordings.getSegments(id)
            assertEquals(ranges.size, segments.size)
            segments.forEachIndexed { i, s ->
                assertEquals(ranges[i].first + 1_000, s.startMs)
                assertEquals(ranges[i].first + 2_500, s.endMs)
                assertEquals("chunk $i", s.text)
            }
        }

    @Test
    fun segmentsPastTheChunkEndAreClamped() =
        runTest {
            writeModel()
            val id = newRecording()
            engine.script = { listOf(WhisperSegment(10_000_000, 11_000_000, "late")) }
            transcriber().runCollecting(id)
            val segments = recordings.getSegments(id)
            decoder.ranges.forEachIndexed { i, r ->
                assertEquals(r.second, segments[i].startMs)
                assertEquals(r.second, segments[i].endMs)
            }
        }

    @Test
    fun progressIsSavedPerChunkAndReported() =
        runTest {
            writeModel()
            val id = newRecording()
            transcriber().runCollecting(id)
            val ranges = decoder.ranges
            assertEquals(3, ranges.size)
            val expected =
                listOf(0) + ranges.map { transcriptionProgress(it.second, 700_000) } + 100
            assertEquals(expected, progress)
            val recording = recordings.getRecording(id)!!
            assertEquals(RecordingStatus.READY, recording.status)
            assertEquals(100, recording.progress)
            assertEquals(700_000L, recording.transcribedUntilMs)
            assertTrue(engine.released)
        }

    @Test
    fun silentChunkStillMovesTheResumePoint() =
        runTest {
            writeModel()
            val id = newRecording()
            engine.script = { emptyList() }
            transcriber().runCollecting(id)
            assertTrue(recordings.getSegments(id).isEmpty())
            assertEquals(700_000L, recordings.getRecording(id)!!.transcribedUntilMs)
        }

    @Test
    fun emptyAudioIsReadyWithNoSegments() =
        runTest {
            writeModel()
            val id = newRecording()
            decoder.durationMs = 0
            assertEquals(TranscribeOutcome.DONE, transcriber().runCollecting(id))
            assertEquals(RecordingStatus.READY, recordings.getRecording(id)!!.status)
            assertTrue(decoder.ranges.isEmpty())
        }

    @Test
    fun resumesAfterKillFromLastFinishedChunk() =
        runTest {
            writeModel()
            val id = newRecording()
            val settings = settings()
            val first = FakeWhisperEngine().apply { throwOnCall = mapOf(1 to WhisperCancelledException()) }
            val firstDecoder = FakeAudioDecoder()
            val result = runCatching { transcriber(settings = settings, engine = first, decoder = firstDecoder).runCollecting(id) }
            assertTrue(result.exceptionOrNull() is CancellationException)
            val stopped = recordings.getRecording(id)!!
            assertEquals(1, recordings.getSegments(id).size)
            assertEquals(firstDecoder.ranges[0].second, stopped.transcribedUntilMs)
            assertEquals(RecordingStatus.TRANSCRIBING, stopped.status)
            assertTrue(first.released)

            val secondDecoder = FakeAudioDecoder()
            assertEquals(TranscribeOutcome.DONE, transcriber(settings = settings, decoder = secondDecoder).runCollecting(id))
            assertEquals(firstDecoder.ranges[0].second, secondDecoder.ranges.first().first)
            assertEquals(1 + secondDecoder.ranges.size, recordings.getSegments(id).size)
            assertEquals(3, recordings.getSegments(id).size)
            assertEquals(RecordingStatus.READY, recordings.getRecording(id)!!.status)
        }

    @Test
    fun missingModelWaitsAndRetries() =
        runTest {
            val id = newRecording()
            assertEquals(TranscribeOutcome.WAIT_FOR_MODEL, transcriber().runCollecting(id))
            assertTrue(engine.loadedPaths.isEmpty())
            assertEquals(RecordingStatus.QUEUED, recordings.getRecording(id)!!.status)
            assertEquals(ListenableWorker.Result.retry(), TranscribeOutcome.WAIT_FOR_MODEL.toWorkResult())
        }

    @Test
    fun requestHasLinearTwoMinuteBackoff() {
        val spec = TranscribeWorker.request(5).workSpec
        assertEquals(androidx.work.BackoffPolicy.LINEAR, spec.backoffPolicy)
        assertEquals(120_000L, spec.backoffDelayDuration)
    }

    @Test
    fun workResultMapping() {
        assertEquals(ListenableWorker.Result.success(), TranscribeOutcome.DONE.toWorkResult())
        assertEquals(ListenableWorker.Result.failure(), TranscribeOutcome.FAILED.toWorkResult())
    }

    @Test
    fun transcriptionErrorStoresReasonAndFails() =
        runTest {
            writeModel()
            val id = newRecording()
            engine.throwOnCall = mapOf(0 to WhisperException("boom"))
            assertEquals(TranscribeOutcome.FAILED, transcriber().runCollecting(id))
            val recording = recordings.getRecording(id)!!
            assertEquals(RecordingStatus.FAILED, recording.status)
            assertEquals(FailureReason.TRANSCRIPTION_FAILED, recording.failureReason)
            assertTrue(engine.released)
        }

    @Test
    fun unreadableAudioStoresReason() =
        runTest {
            writeModel()
            val id = newRecording()
            decoder.failWith = IOException()
            assertEquals(TranscribeOutcome.FAILED, transcriber().runCollecting(id))
            assertEquals(FailureReason.AUDIO_UNREADABLE, recordings.getRecording(id)!!.failureReason)
        }

    @Test
    fun cancellationWhileReadingAudioLeavesTranscribing() =
        runTest {
            writeModel()
            val id = newRecording()
            decoder.failWith = CancellationException("stopped")
            val result = runCatching { transcriber().runCollecting(id) }
            assertTrue(result.exceptionOrNull() is CancellationException)
            val stopped = recordings.getRecording(id)!!
            assertEquals(RecordingStatus.TRANSCRIBING, stopped.status)
            assertEquals(null, stopped.failureReason)
        }

    @Test
    fun cancellingTheParentJobAbortsTheEngine() =
        runTest {
            writeModel()
            val id = newRecording()
            engine.blockUntilCancelled = true
            val transcriber = transcriber()
            val job = launch(Dispatchers.Default) { transcriber.runCollecting(id) }
            withContext(Dispatchers.Default) { assertTrue(engine.entered.await(10, TimeUnit.SECONDS)) }
            job.cancelAndJoin()
            assertTrue(engine.cancelCalled)
            assertTrue(engine.released)
            val stopped = recordings.getRecording(id)!!
            assertEquals(RecordingStatus.TRANSCRIBING, stopped.status)
            assertNull(stopped.failureReason)
        }

    @Test
    fun missingAudioStoresReason() =
        runTest {
            writeModel()
            val id = newRecording(withAudio = false)
            assertEquals(TranscribeOutcome.FAILED, transcriber().runCollecting(id))
            val recording = recordings.getRecording(id)!!
            assertEquals(RecordingStatus.FAILED, recording.status)
            assertEquals(FailureReason.AUDIO_MISSING, recording.failureReason)
        }

    @Test
    fun unloadableModelStoresReason() =
        runTest {
            writeModel()
            val id = newRecording()
            engine.loadError = WhisperException("bad model")
            assertEquals(TranscribeOutcome.FAILED, transcriber().runCollecting(id))
            assertEquals(FailureReason.MODEL_UNLOADABLE, recordings.getRecording(id)!!.failureReason)
            assertTrue(engine.released)
        }

    @Test
    fun promptCombinesRecordingAndGlobalVocabulary() =
        runTest {
            writeModel()
            val id = newRecording(vocabulary = "kubelet")
            val settings = settings().also { it.setGlobalVocabulary("etcd, Kubelet") }
            transcriber(settings).runCollecting(id)
            assertTrue(engine.prompts.isNotEmpty())
            assertTrue(engine.prompts.all { it == "kubelet, etcd" })
        }

    @Test
    fun loadsSelectedModel() =
        runTest {
            writeModel("ggml-small.bin")
            val id = newRecording()
            val settings = settings().also { it.setSpeechModel(SpeechModel.SMALL) }
            transcriber(settings).runCollecting(id)
            assertEquals(listOf(File(tmp.root, "models/ggml-small.bin").path), engine.loadedPaths)
        }

    @Test
    fun readyRecordingIsLeftAlone() =
        runTest {
            writeModel()
            val id = newRecording(status = RecordingStatus.READY)
            assertEquals(TranscribeOutcome.DONE, transcriber().runCollecting(id))
            assertTrue(engine.loadedPaths.isEmpty())
            assertEquals(RecordingStatus.READY, recordings.getRecording(id)!!.status)
        }

    @Test
    fun deletedRecordingIsDone() =
        runTest {
            writeModel()
            assertEquals(TranscribeOutcome.DONE, transcriber().runCollecting(999))
            assertTrue(engine.loadedPaths.isEmpty())
        }

    @Test
    fun retryAfterFailureClearsReason() =
        runTest {
            writeModel()
            val id = newRecording(status = RecordingStatus.FAILED)
            recordings.failTranscription(id, "old reason")
            assertEquals(TranscribeOutcome.DONE, transcriber().runCollecting(id))
            val recording = recordings.getRecording(id)!!
            assertEquals(RecordingStatus.READY, recording.status)
            assertNull(recording.failureReason)
        }
}
