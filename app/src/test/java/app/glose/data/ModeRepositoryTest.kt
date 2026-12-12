package app.glose.data

import androidx.room.Room
import app.glose.data.db.GloseDatabase
import app.glose.data.db.RecordingEntity
import app.glose.domain.model.BuiltInMode
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.prompt.BuiltInTemplates
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ModeRepositoryTest {
    private lateinit var db: GloseDatabase
    private lateinit var repository: ModeRepository

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository = ModeRepository(db.modeDao())
    }

    @After
    fun tearDown() = db.close()

    private suspend fun idOf(builtIn: BuiltInMode) =
        repository
            .observeModes()
            .first()
            .first { it.builtIn == builtIn }
            .id

    private suspend fun defaults() = repository.observeModes().first().filter { it.isDefault }

    @Test
    fun seedsLearnAndMeetingOnce() =
        runTest {
            repository.ensureSeeded()
            repository.ensureSeeded()
            val modes = repository.observeModes().first()
            assertEquals(listOf(BuiltInMode.LEARN, BuiltInMode.MEETING), modes.map { it.builtIn })
            assertEquals(BuiltInTemplates.LEARN, modes[0].template)
            assertEquals(BuiltInTemplates.MEETING, modes[1].template)
        }

    @Test
    fun learnIsTheDefault() =
        runTest {
            assertEquals(BuiltInMode.LEARN, repository.getDefault().builtIn)
        }

    @Test
    fun setDefaultLeavesExactlyOneDefault() =
        runTest {
            val meeting = idOf(BuiltInMode.MEETING)
            repository.setDefault(meeting)
            assertEquals(listOf(meeting), defaults().map { it.id })
            val custom = repository.createCustom("Doctor", "{{transcript}}")
            repository.setDefault(custom)
            assertEquals(listOf(custom), defaults().map { it.id })
        }

    @Test
    fun reseedingDoesNotRestoreLearnAsDefault() =
        runTest {
            repository.setDefault(idOf(BuiltInMode.MEETING))
            repository.ensureSeeded()
            assertEquals(BuiltInMode.MEETING, repository.getDefault().builtIn)
        }

    @Test
    fun setDefaultWithUnknownIdKeepsDefault() =
        runTest {
            repository.ensureSeeded()
            repository.setDefault(999)
            assertEquals(listOf(BuiltInMode.LEARN), defaults().map { it.builtIn })
        }

    @Test
    fun customModeIsNotDefaultAndLast() =
        runTest {
            val id = repository.createCustom("Doctor", "...{{transcript}}")
            val last = repository.observeModes().first().last()
            assertEquals(id, last.id)
            assertFalse(last.isDefault)
            assertNull(last.builtIn)
        }

    @Test
    fun resetToOriginalRestoresNameAndTemplate() =
        runTest {
            val learn = idOf(BuiltInMode.LEARN)
            repository.updateNameAndTemplate(learn, "X", "Y")
            repository.resetToOriginal(learn)
            val mode = repository.getMode(learn)!!
            assertEquals("Learn", mode.name)
            assertEquals(BuiltInTemplates.LEARN, mode.template)
            assertTrue(mode.isDefault)
        }

    @Test
    fun resetToOriginalIgnoresCustomModes() =
        runTest {
            val custom = repository.createCustom("Doctor", "A{{transcript}}")
            repository.resetToOriginal(custom)
            assertEquals("Doctor", repository.getMode(custom)!!.name)
        }

    @Test
    fun deletingDefaultCustomModeMakesLearnDefault() =
        runTest {
            val custom = repository.createCustom("Doctor", "{{transcript}}")
            repository.setDefault(custom)
            val recordingId =
                db.recordingDao().insert(
                    RecordingEntity(
                        createdAt = 1,
                        durationMs = 0,
                        audioPath = "",
                        context = null,
                        modeId = custom,
                        vocabulary = "",
                        status = RecordingStatus.READY,
                        progress = 0,
                        transcribedUntilMs = 0,
                        failureReason = null,
                        speakerStatus = SpeakerStatus.NONE,
                    ),
                )
            assertTrue(repository.deleteCustom(custom))
            val learn = idOf(BuiltInMode.LEARN)
            assertEquals(listOf(learn), defaults().map { it.id })
            assertEquals(learn, db.recordingDao().get(recordingId)!!.modeId)
        }

    @Test
    fun builtInModesCannotBeDeleted() =
        runTest {
            val learn = idOf(BuiltInMode.LEARN)
            assertFalse(repository.deleteCustom(learn))
            assertEquals(2, repository.observeModes().first().size)
        }
}
