package app.glose.ui.modes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import app.glose.data.ModeRepository
import app.glose.data.db.GloseDatabase
import app.glose.domain.model.BuiltInMode
import app.glose.domain.prompt.BuiltInTemplates
import app.glose.domain.prompt.TRANSCRIPT_TAG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ModeEditorViewModelTest {
    private lateinit var db: GloseDatabase
    private lateinit var repo: ModeRepository
    private lateinit var vm: ModeEditorViewModel
    private val viewModelStore = ViewModelStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repo = ModeRepository(db.modeDao())
        vm =
            ViewModelProvider(
                viewModelStore,
                viewModelFactory { initializer { ModeEditorViewModel(repo) } },
            )[ModeEditorViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        db.close()
        Dispatchers.resetMain()
    }

    private val state get() = vm.state.value

    private suspend fun idOf(builtIn: BuiltInMode) =
        repo
            .observeModes()
            .first()
            .first { it.builtIn == builtIn }
            .id

    /** load() reads Room on its own executor, so wait for it to finish. */
    private suspend fun loadAndWait(id: Long) {
        vm.load(id)
        vm.state.first { !it.loading }
    }

    private suspend fun awaitDone() = vm.state.first { it.done }

    private fun withoutTranscript() = TextFieldValue(BuiltInTemplates.LEARN.replace(TRANSCRIPT_TAG, ""), TextRange(0))

    @Test
    fun `hasLoaded is false until load is called`() =
        runTest {
            repo.ensureSeeded()
            assertFalse(vm.hasLoaded)
            loadAndWait(0)
            assertTrue(vm.hasLoaded)
        }

    @Test
    fun `new mode starts empty with starter template`() =
        runTest {
            repo.ensureSeeded()
            loadAndWait(0)
            assertEquals("", state.name)
            assertEquals(BuiltInTemplates.NEW_MODE, state.instructions.text)
            assertTrue(state.isNew)
            assertFalse(state.canSave)
            assertEquals("New mode", state.title)
        }

    @Test
    fun `loads existing mode`() =
        runTest {
            val id = idOf(BuiltInMode.LEARN)
            loadAndWait(id)
            assertEquals("Learn", state.name)
            assertEquals(BuiltInTemplates.LEARN, state.instructions.text)
            assertEquals(BuiltInMode.LEARN, state.builtIn)
            assertTrue(state.isDefault)
            assertTrue(state.useForNewRecordings)
        }

    @Test
    fun `saving without transcript tag shows error and does not save`() =
        runTest {
            val id = idOf(BuiltInMode.LEARN)
            loadAndWait(id)
            vm.onInstructionsChange(withoutTranscript())
            vm.onSave()
            assertTrue(state.showTranscriptError)
            assertFalse(state.done)
            assertEquals(BuiltInTemplates.LEARN, repo.getMode(id)!!.template)
        }

    @Test
    fun `editing instructions clears the error`() =
        runTest {
            loadAndWait(idOf(BuiltInMode.LEARN))
            vm.onInstructionsChange(withoutTranscript())
            vm.onSave()
            assertTrue(state.showTranscriptError)
            vm.onInstructionsChange(withoutTranscript().copy(text = "x"))
            assertFalse(state.showTranscriptError)
        }

    @Test
    fun `saves name and instructions`() =
        runTest {
            val id = idOf(BuiltInMode.MEETING)
            loadAndWait(id)
            vm.onNameChange("  Standup  ")
            vm.onInstructionsChange(TextFieldValue("Notes $TRANSCRIPT_TAG"))
            vm.onSave()
            awaitDone()
            assertTrue(state.done)
            val saved = repo.getMode(id)!!
            assertEquals("Standup", saved.name)
            assertEquals("Notes $TRANSCRIPT_TAG", saved.template)
        }

    @Test
    fun `reset restores built-in template and name`() =
        runTest {
            val id = idOf(BuiltInMode.MEETING)
            loadAndWait(id)
            vm.onNameChange("Standup")
            vm.onInstructionsChange(TextFieldValue("Notes $TRANSCRIPT_TAG"))
            vm.onSave()
            awaitDone()
            loadAndWait(id)
            vm.onReset()
            vm.state.first { it.name == "Meeting" }
            assertEquals("Meeting", state.name)
            assertEquals(BuiltInTemplates.MEETING, state.instructions.text)
            assertEquals("Meeting", repo.getMode(id)!!.name)
            assertEquals(BuiltInTemplates.MEETING, repo.getMode(id)!!.template)
            assertFalse(state.done)
        }

    private suspend fun createPlain(asDefault: Boolean = false): Long {
        repo.ensureSeeded()
        loadAndWait(0)
        vm.onNameChange("Plain English")
        vm.onUseForNewRecordingsChange(asDefault)
        vm.onSave()
        awaitDone()
        return repo
            .observeModes()
            .first()
            .first { it.name == "Plain English" }
            .id
    }

    @Test
    fun `creates custom mode`() =
        runTest {
            val id = createPlain()
            val mode = repo.getMode(id)!!
            assertNull(mode.builtIn)
            assertEquals(BuiltInTemplates.NEW_MODE, mode.template)
            assertFalse(mode.isDefault)
            assertTrue(state.done)
        }

    @Test
    fun `creates custom mode as default`() =
        runTest {
            val id = createPlain(asDefault = true)
            val defaults = repo.observeModes().first().filter { it.isDefault }
            assertEquals(listOf(id), defaults.map { it.id })
        }

    @Test
    fun `sets existing custom mode as default on save`() =
        runTest {
            val id = createPlain()
            loadAndWait(id)
            assertFalse(state.isDefault)
            vm.onUseForNewRecordingsChange(true)
            vm.onSave()
            awaitDone()
            assertTrue(repo.getMode(id)!!.isDefault)
            assertFalse(repo.getMode(idOf(BuiltInMode.LEARN))!!.isDefault)
        }

    @Test
    fun `default switch cannot be turned off for the default mode`() =
        runTest {
            loadAndWait(idOf(BuiltInMode.LEARN))
            vm.onUseForNewRecordingsChange(false)
            assertTrue(state.useForNewRecordings)
        }

    @Test
    fun `deletes custom mode`() =
        runTest {
            val id = createPlain()
            loadAndWait(id)
            vm.onDelete()
            awaitDone()
            assertNull(repo.getMode(id))
            assertTrue(state.done)
        }

    @Test
    fun `delete does nothing for built-in modes`() =
        runTest {
            val id = idOf(BuiltInMode.LEARN)
            loadAndWait(id)
            vm.onDelete()
            assertNotNull(repo.getMode(id))
            assertFalse(state.done)
        }

    @Test
    fun `insert tag adds missing transcript tag`() =
        runTest {
            val id = idOf(BuiltInMode.LEARN)
            loadAndWait(id)
            vm.onInstructionsChange(withoutTranscript())
            vm.onInsertTag(TRANSCRIPT_TAG)
            vm.onSave()
            awaitDone()
            assertTrue(state.done)
            assertTrue(TRANSCRIPT_TAG in repo.getMode(id)!!.template)
        }

    @Test
    fun `load resets previous edits`() =
        runTest {
            loadAndWait(idOf(BuiltInMode.LEARN))
            vm.onNameChange("Edited")
            vm.onInstructionsChange(withoutTranscript())
            vm.onSave()
            loadAndWait(idOf(BuiltInMode.MEETING))
            assertEquals("Meeting", state.name)
            assertEquals(BuiltInTemplates.MEETING, state.instructions.text)
            assertFalse(state.showTranscriptError)
            assertFalse(state.done)
        }

    @Test
    fun `missing mode closes the screen`() =
        runTest {
            repo.ensureSeeded()
            loadAndWait(999)
            assertTrue(state.done)
        }

    @Test
    fun `done does not leak into the next load and is consumed on close`() =
        runTest {
            repo.ensureSeeded()
            val learn = idOf(BuiltInMode.LEARN)
            val meeting = idOf(BuiltInMode.MEETING)
            loadAndWait(learn)
            vm.onSave()
            awaitDone()
            assertTrue(state.done)
            vm.onClosed()
            assertFalse(state.done)
            loadAndWait(meeting)
            assertFalse(state.done)
        }

    @Test
    fun `second save while saving creates one mode`() =
        runTest {
            repo.ensureSeeded()
            loadAndWait(0)
            vm.onNameChange("Plain English")
            vm.onSave()
            assertFalse(state.canSave)
            vm.onSave()
            awaitDone()
            assertEquals(1, repo.observeModes().first().count { it.name == "Plain English" })
        }

    @Test
    fun `delete is ignored while loading`() =
        runTest {
            val id = createPlain()
            vm.load(id)
            vm.onDelete()
            assertFalse(state.done)
            loadAndWait(id)
            assertNotNull(repo.getMode(id))
        }

    @Test
    fun `ranged selection keeps its direction`() =
        runTest {
            repo.ensureSeeded()
            loadAndWait(0)
            vm.onInstructionsChange(TextFieldValue("abcdefghij", TextRange(8, 4)))
            assertEquals(TextRange(8, 4), state.instructions.selection)
        }
}
