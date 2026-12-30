package app.glose.speakers

import androidx.room.Room
import androidx.work.WorkManager
import app.glose.data.RecordingRepository
import app.glose.data.SpeakerRepository
import app.glose.data.db.GloseDatabase
import app.glose.data.model.ModelRepository
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.model.SpeakerEmbeddingModel
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.speakers.SpeakerCluster
import app.glose.domain.speakers.toFloats
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import javax.inject.Provider

@RunWith(RobolectricTestRunner::class)
class DiarizerTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var recordings: RecordingRepository
    private lateinit var speakers: SpeakerRepository
    private lateinit var models: ModelRepository
    private lateinit var workManager: WorkManager
    private val extractor =
        FakeEmbeddingExtractor { pcm -> if (pcm[0] < 10_000f) floatArrayOf(1f, 0f) else floatArrayOf(0f, 1f) }

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(app, GloseDatabase::class.java).allowMainThreadQueries().build()
        recordings = RecordingRepository(db.recordingDao(), db.segmentDao(), tmp.root)
        speakers = SpeakerRepository(db.speakerDao())
        workManager = WorkManager.getInstance(app)
        models = ModelRepository(workManager, tmp.root)
    }

    @After
    fun tearDown() = db.close()

    private fun diarizer() = Diarizer(Provider { extractor }, StartEncodingDecoder(), recordings, speakers, models, tmp.root)

    private fun writeModel() {
        File(tmp.root, "models/${SpeakerEmbeddingModel.FILE_NAME}").apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(4))
    }

    /** A recording with a segment per `start to end` pair, in ms. */
    private suspend fun newRecording(
        vararg ranges: Pair<Long, Long>,
        status: RecordingStatus = RecordingStatus.READY,
        speakerStatus: SpeakerStatus = SpeakerStatus.NONE,
        withAudio: Boolean = true,
    ): Long {
        val id = recordings.create(modeId = 1, vocabulary = "", createdAt = 1)
        recordings.setDurationAndStatus(id, 20_000, status)
        recordings.saveChunk(id, ranges.map { (s, e) -> Segment(0, id, s, e, "text $s", null, false) }, 20_000, 100)
        speakers.setStatus(id, speakerStatus)
        if (withAudio) File(tmp.root, "recordings/$id.m4a").apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(4))
        return id
    }

    private suspend fun speakerStatus(id: Long) = recordings.getRecording(id)!!.speakerStatus

    @Test
    fun storesSpeakersClipsAndAssignsSegments() =
        runTest {
            writeModel()
            val id =
                newRecording(
                    0L to 2_000,
                    3_000L to 5_000,
                    6_000L to 8_000,
                    8_200L to 8_700,
                    10_000L to 12_000,
                    13_000L to 15_000,
                )
            assertEquals(DiarizeOutcome.DONE, diarizer().run(id))

            val stored = speakers.getSpeakers(id)
            assertEquals(listOf(1, 2), stored.map { it.index })
            val entities = db.speakerDao().getForRecording(id)
            assertEquals("0,3000,6000", entities[0].clipStartsMs)
            assertEquals("10000,13000", entities[1].clipStartsMs)
            assertEquals(2, entities[0].centroid.toFloats().size)

            val segments = recordings.getSegments(id).associateBy { it.startMs }
            assertTrue(segments.values.all { it.speakerId != null })
            assertEquals(stored[0].id, segments.getValue(8_200).speakerId)
            assertEquals(stored[0].id, segments.getValue(6_000).speakerId)
            assertEquals(stored[1].id, segments.getValue(13_000).speakerId)
            assertEquals(SpeakerStatus.NEEDS_NAMES, speakerStatus(id))
            assertTrue(extractor.released)
        }

    @Test
    fun noEmbeddableSegmentsLeavesNone() =
        runTest {
            writeModel()
            val id = newRecording(0L to 500, 1_000L to 1_400)
            assertEquals(DiarizeOutcome.DONE, diarizer().run(id))
            assertTrue(speakers.getSpeakers(id).isEmpty())
            assertEquals(SpeakerStatus.NONE, speakerStatus(id))
        }

    @Test
    fun missingModelEnqueuesDownloadAndWaits() =
        runTest {
            val id = newRecording(0L to 2_000)
            assertEquals(DiarizeOutcome.WAIT_FOR_MODEL, diarizer().run(id))
            assertEquals(1, workManager.getWorkInfosForUniqueWork("model-download-SPEAKER").get().size)
            assertEquals(SpeakerStatus.NONE, speakerStatus(id))
            assertTrue(extractor.loadedPaths.isEmpty())
        }

    @Test
    fun modelLoadFailureFails() =
        runTest {
            writeModel()
            val id = newRecording(0L to 2_000)
            extractor.loadError = EmbeddingException("bad model")
            assertEquals(DiarizeOutcome.FAILED, diarizer().run(id))
            assertEquals(SpeakerStatus.NONE, speakerStatus(id))
            assertTrue(extractor.released)
        }

    @Test
    fun missingAudioFails() =
        runTest {
            writeModel()
            val id = newRecording(0L to 2_000, withAudio = false)
            assertEquals(DiarizeOutcome.FAILED, diarizer().run(id))
            assertEquals(SpeakerStatus.NONE, speakerStatus(id))
        }

    @Test
    fun failedSegmentIsSkipped() =
        runTest {
            writeModel()
            val id = newRecording(0L to 2_000, 3_000L to 5_000, 6_000L to 8_000)
            extractor.failOn = setOf(3_000f)
            assertEquals(DiarizeOutcome.DONE, diarizer().run(id))
            assertEquals(SpeakerStatus.NEEDS_NAMES, speakerStatus(id))
            assertTrue(recordings.getSegments(id).all { it.speakerId != null })
        }

    @Test
    fun alreadyNamedIsLeftAlone() =
        runTest {
            writeModel()
            val id = newRecording(0L to 2_000, speakerStatus = SpeakerStatus.NAMED)
            assertEquals(DiarizeOutcome.DONE, diarizer().run(id))
            assertTrue(extractor.loadedPaths.isEmpty())
            assertEquals(SpeakerStatus.NAMED, speakerStatus(id))
        }

    @Test
    fun rerunReplacesPreviousSpeakers() =
        runTest {
            writeModel()
            val id = newRecording(0L to 2_000, 10_000L to 12_000, speakerStatus = SpeakerStatus.ANALYSING)
            val stale = SpeakerCluster(listOf(1), listOf(0), floatArrayOf(1f))
            speakers.saveClusters(id, listOf(stale, stale, stale))
            speakers.setStatus(id, SpeakerStatus.ANALYSING)
            assertEquals(3, speakers.getSpeakers(id).size)

            assertEquals(DiarizeOutcome.DONE, diarizer().run(id))
            val stored = speakers.getSpeakers(id)
            assertEquals(2, stored.size)
            assertEquals(setOf(stored[0].id, stored[1].id), recordings.getSegments(id).map { it.speakerId }.toSet())
        }

    @Test
    fun notReadyRecordingIsSkipped() =
        runTest {
            writeModel()
            val id = newRecording(0L to 2_000, status = RecordingStatus.FAILED)
            assertEquals(DiarizeOutcome.DONE, diarizer().run(id))
            assertTrue(speakers.getSpeakers(id).isEmpty())
            assertTrue(extractor.loadedPaths.isEmpty())
        }
}
