package app.glose.ui.welcome

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.WorkManager
import app.glose.data.SettingsRepository
import app.glose.data.model.ModelDownloadWorker
import app.glose.data.model.ModelRepository
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.CompletableDeferred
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
class WelcomeViewModelTest {
    @get:Rule val tmp = TemporaryFolder()

    private val viewModelStore = ViewModelStore()

    private val workManager get() = WorkManager.getInstance(RuntimeEnvironment.getApplication())

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // WorkManager is a process-wide singleton that outlives each Robolectric test; start every test with no work.
        workManager.cancelAllWork().result.get()
        workManager.pruneWork().result.get()
    }

    @After
    fun tearDown() {
        // Cancels the view model's coroutines, so a download it started late cannot reach the next test's WorkManager.
        viewModelStore.clear()
        Dispatchers.resetMain()
    }

    private class Fixture(
        val viewModel: WelcomeViewModel,
        val settings: SettingsRepository,
        val dataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>,
    )

    private fun TestScope.fixture(): Fixture {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "settings.preferences_pb") }
        val settings = SettingsRepository(store)
        val viewModel =
            ViewModelProvider(
                viewModelStore,
                viewModelFactory { initializer { WelcomeViewModel(settings, ModelRepository(workManager, tmp.root)) } },
            )[WelcomeViewModel::class.java]
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return Fixture(viewModel, settings, store)
    }

    private fun work(model: SpeechModel) = workManager.getWorkInfosForUniqueWork(ModelDownloadWorker.uniqueName(model)).get()

    @Test
    fun micDeniedShowsMicDeniedStep() =
        runTest {
            val f = fixture()
            f.viewModel.onMicResult(false)
            advanceUntilIdle()
            f.viewModel.state.first { it.step == WelcomeStep.MIC_DENIED }
            assertTrue(work(SpeechModel.BASE).isEmpty())
        }

    @Test
    fun micGrantedEnqueuesDefaultModelAndStoresIt() =
        runTest {
            val f = fixture()
            f.viewModel.onMicResult(true)
            advanceUntilIdle()
            f.viewModel.state.first { it.step == WelcomeStep.MODEL && it.modelStatus != ModelStatus.NotDownloaded }
            assertEquals("BASE", f.dataStore.data.first()[SettingsRepository.SPEECH_MODEL])
            assertTrue(work(SpeechModel.BASE).isNotEmpty())
        }

    @Test
    fun notNowGoesToModelStep() =
        runTest {
            val f = fixture()
            f.viewModel.onMicResult(false)
            f.viewModel.onNotNow()
            advanceUntilIdle()
            f.viewModel.state.first { it.step == WelcomeStep.MODEL && it.modelStatus != ModelStatus.NotDownloaded }
            assertTrue(work(SpeechModel.BASE).isNotEmpty())
        }

    @Test
    fun selectingSmallStoresItAndCancelsBase() =
        runTest {
            val f = fixture()
            f.viewModel.onMicResult(true)
            f.viewModel.state.first { it.step == WelcomeStep.MODEL && it.modelStatus != ModelStatus.NotDownloaded }
            f.viewModel.onSelectModel(SpeechModel.SMALL)
            f.viewModel.state.first { it.model == SpeechModel.SMALL && it.modelStatus != ModelStatus.NotDownloaded }
            assertEquals(
                SpeechModel.SMALL,
                f.settings.settings
                    .first()
                    .speechModel,
            )
            assertTrue(work(SpeechModel.SMALL).isNotEmpty())
            assertTrue(work(SpeechModel.BASE).none { !it.state.isFinished })
        }

    @Test
    fun consentSwitchPersists() =
        runTest {
            val f = fixture()
            f.viewModel.onConsentReminderChange(false)
            f.settings.settings.first { !it.consentReminder }
        }

    @Test
    fun finishSetsOnboardingDoneThenCallsBack() =
        runTest {
            val f = fixture()
            val done = CompletableDeferred<Unit>()
            f.viewModel.finish { done.complete(Unit) }
            done.await()
            assertTrue(
                f.settings.settings
                    .first()
                    .onboardingDone,
            )
        }

    @Test
    fun backReturnsToConsent() =
        runTest {
            val f = fixture()
            f.viewModel.onMicResult(true)
            advanceUntilIdle()
            f.viewModel.state.first { it.step == WelcomeStep.MODEL }
            f.viewModel.onBack()
            advanceUntilIdle()
            f.viewModel.state.first { it.step == WelcomeStep.CONSENT }
        }
}
