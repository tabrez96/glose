package app.glose.ui.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.work.WorkManager
import app.glose.data.ModeRepository
import app.glose.data.SettingsRepository
import app.glose.data.ai.ApiKeyStore
import app.glose.data.ai.FakeKeyCipher
import app.glose.data.db.GloseDatabase
import app.glose.data.model.ModelDownloadWorker
import app.glose.data.model.ModelRepository
import app.glose.data.model.ModelSwitcher
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SettingsViewModelTest {
    @get:Rule val tmp = TemporaryFolder()

    private val viewModelStore = ViewModelStore()
    private lateinit var db: GloseDatabase

    private val workManager get() = WorkManager.getInstance(RuntimeEnvironment.getApplication())

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // WorkManager is a process-wide singleton that outlives each Robolectric test; start every test with no work.
        workManager.cancelAllWork().result.get()
        workManager.pruneWork().result.get()
        db =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        db.close()
        Dispatchers.resetMain()
    }

    private fun keys(store: DataStore<Preferences>) = ApiKeyStore(store, FakeKeyCipher())

    private class Fixture(
        val viewModel: SettingsViewModel,
        val settings: SettingsRepository,
        val models: ModelRepository,
    )

    private fun TestScope.fixture(): Fixture {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "settings.preferences_pb") }
        val settings = SettingsRepository(store)
        val models = ModelRepository(workManager, tmp.root)
        val viewModel =
            ViewModelProvider(
                viewModelStore,
                viewModelFactory {
                    initializer {
                        SettingsViewModel(settings, ModeRepository(db.modeDao()), models, ModelSwitcher(settings, models), keys(store))
                    }
                },
            )[SettingsViewModel::class.java]
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return Fixture(viewModel, settings, models)
    }

    private fun Fixture.install(model: SpeechModel) {
        models.modelFile(model).apply {
            parentFile?.mkdirs()
            writeText("model")
        }
    }

    @Test
    fun stateListsSeededModesWithDefault() =
        runTest {
            val f = fixture()
            val state = f.viewModel.state.first { it.modes.isNotEmpty() }
            assertEquals(setOf("Learn", "Meeting"), state.modes.map { it.name }.toSet())
            assertTrue(state.modes.first { it.name == "Learn" }.isDefault)
            assertFalse(state.modes.first { it.name == "Meeting" }.isDefault)
        }

    @Test
    fun stateIsLoadedOnceSettingsAreRead() =
        runTest {
            val f = fixture()
            assertTrue(
                f.viewModel.state
                    .first { it.loaded }
                    .loaded,
            )
        }

    @Test
    fun consentReminderChangeIsPersisted() =
        runTest {
            val f = fixture()
            // Let the first reads finish before changing the setting, so the test doesn't race the view model's start-up.
            f.viewModel.state.first { it.loaded }
            f.viewModel.onConsentReminderChange(false)
            f.viewModel.state.first { !it.consentReminder }
            assertFalse(
                f.settings.settings
                    .first()
                    .consentReminder,
            )
        }

    @Test
    fun saveVocabularyTrimsAndPersists() =
        runTest {
            val f = fixture()
            f.viewModel.onSaveVocabulary("  LTV, physio \n")
            val saved = f.settings.settings.first { it.globalVocabulary.isNotEmpty() }
            assertEquals("LTV, physio", saved.globalVocabulary)
        }

    @Test
    fun selectModelEnqueuesDownloadAndKeepsOld() =
        runTest {
            val f = fixture()
            f.install(SpeechModel.BASE)
            f.viewModel.onSelectModel(SpeechModel.SMALL)
            advanceUntilIdle()
            val state = f.viewModel.state.first { it.pendingModel == SpeechModel.SMALL }
            assertEquals(SpeechModel.BASE, state.speechModel)
            assertTrue(f.models.isDownloaded(SpeechModel.BASE))
            assertTrue(
                workManager
                    .getWorkInfosForUniqueWork(ModelDownloadWorker.uniqueName(SpeechModel.SMALL))
                    .get()
                    .isNotEmpty(),
            )
        }

    @Test
    fun deleteModelRemovesFile() =
        runTest {
            val f = fixture()
            f.install(SpeechModel.BASE)
            f.viewModel.state.first { it.speechModelStatus == ModelStatus.Ready }
            f.viewModel.onDeleteModel()
            advanceUntilIdle()
            assertFalse(f.models.isDownloaded(SpeechModel.BASE))
            f.viewModel.state.first { it.speechModelStatus == ModelStatus.NotDownloaded }
        }

    @Test
    fun opensAndPromotesAFinishedPendingModel() =
        runTest {
            val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "settings.preferences_pb") }
            val settings = SettingsRepository(store)
            val models = ModelRepository(workManager, tmp.root)
            settings.setPendingSpeechModel(SpeechModel.SMALL)
            models.modelFile(SpeechModel.SMALL).apply {
                parentFile?.mkdirs()
                writeText("model")
            }
            ViewModelProvider(
                viewModelStore,
                viewModelFactory {
                    initializer {
                        SettingsViewModel(settings, ModeRepository(db.modeDao()), models, ModelSwitcher(settings, models), keys(store))
                    }
                },
            )[SettingsViewModel::class.java]
            advanceUntilIdle()
            assertEquals(SpeechModel.SMALL, settings.settings.first().speechModel)
        }
}
