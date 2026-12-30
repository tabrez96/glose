package app.glose.ui.recordings

import androidx.room.Room
import app.glose.data.ModeRepository
import app.glose.data.RecordingRepository
import app.glose.data.SpeakerRepository
import app.glose.data.db.GloseDatabase
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.Segment
import app.glose.domain.recordings.CardStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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
class RecordingsViewModelTest {
    @get:Rule
    val files = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var repository: RecordingRepository
    private lateinit var viewModel: RecordingsViewModel
    private val now = Instant.parse("2026-12-10T12:00:00Z")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository = RecordingRepository(db.recordingDao(), db.segmentDao(), files.root)
        viewModel =
            RecordingsViewModel(
                repository,
                ModeRepository(db.modeDao()),
                SpeakerRepository(db.speakerDao()),
                Clock.fixed(now, ZoneOffset.UTC),
            )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun readyRecording(
        vocabulary: String = "",
        text: String? = null,
    ): Long {
        val id = repository.create(modeId = 1, vocabulary = vocabulary, createdAt = now.toEpochMilli())
        if (text != null) repository.saveChunk(id, listOf(Segment(0, 0, 0, 500, text, null, false)), 500, 100)
        repository.update(repository.getRecording(id)!!.copy(status = RecordingStatus.READY))
        return id
    }

    @Test
    fun emptyDatabaseShowsEmptyState() =
        runTest {
            viewModel.state.launchIn(backgroundScope)
            val state = viewModel.state.first { !it.loading }
            assertFalse(state.hasRecordings)
        }

    @Test
    fun cardsUpdateLiveFromRoom() =
        runTest {
            viewModel.state.launchIn(backgroundScope)
            val id = repository.create(modeId = 1, vocabulary = "", createdAt = now.toEpochMilli())
            val first =
                viewModel.state
                    .first { it.sections.isNotEmpty() }
                    .sections
                    .single()
                    .cards
                    .single()
            assertEquals(CardStatus.RECORDING, first.status)

            repository.update(repository.getRecording(id)!!.copy(status = RecordingStatus.TRANSCRIBING, progress = 38))
            val second =
                viewModel.state.first {
                    it.sections
                        .singleOrNull()
                        ?.cards
                        ?.single()
                        ?.status == CardStatus.TRANSCRIBING
                }
            assertEquals(
                38,
                second.sections
                    .single()
                    .cards
                    .single()
                    .progress,
            )

            repository.update(repository.getRecording(id)!!.copy(status = RecordingStatus.READY))
            viewModel.state.first {
                it.sections
                    .singleOrNull()
                    ?.cards
                    ?.single()
                    ?.status == CardStatus.READY
            }
        }

    @Test
    fun searchMatchesTranscriptText() =
        runTest {
            viewModel.state.launchIn(backgroundScope)
            readyRecording(text = "the kubelet restarts")
            viewModel.state.first { it.hasRecordings }

            viewModel.onQueryChange("kubelet")
            assertEquals(
                1,
                viewModel.state
                    .first { it.query == "kubelet" }
                    .sections
                    .single()
                    .cards.size,
            )

            viewModel.onQueryChange("nothing")
            val none = viewModel.state.first { it.query == "nothing" }
            assertTrue(none.sections.isEmpty())
            assertTrue(none.hasRecordings)
        }

    @Test
    fun readyCardHasExcerpt() =
        runTest {
            viewModel.state.launchIn(backgroundScope)
            readyRecording(vocabulary = "kubelet", text = "the kubelet restarts")
            val card =
                viewModel.state
                    .first {
                        it.sections
                            .singleOrNull()
                            ?.cards
                            ?.singleOrNull()
                            ?.let { c -> c.status == CardStatus.READY && c.excerpt != null } == true
                    }.sections
                    .single()
                    .cards
                    .single()
            assertTrue(card.excerpt!!.contains("kubelet"))
            assertEquals(listOf("kubelet"), card.words)
        }
}
