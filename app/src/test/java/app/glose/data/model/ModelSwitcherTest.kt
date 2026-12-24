package app.glose.data.model

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.work.WorkInfo
import androidx.work.WorkManager
import app.glose.data.SettingsRepository
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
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

@RunWith(RobolectricTestRunner::class)
class ModelSwitcherTest {
    @get:Rule val tmp = TemporaryFolder()

    private val workManager get() = WorkManager.getInstance(RuntimeEnvironment.getApplication())

    @Before
    fun setUp() {
        // WorkManager is a process-wide singleton that outlives each Robolectric test; start every test with no work.
        workManager.cancelAllWork().result.get()
        workManager.pruneWork().result.get()
    }

    private class Fixture(
        val switcher: ModelSwitcher,
        val settings: SettingsRepository,
        val models: ModelRepository,
    )

    private fun TestScope.fixture(): Fixture {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "settings.preferences_pb") }
        val settings = SettingsRepository(store)
        val models = ModelRepository(workManager, tmp.root)
        return Fixture(ModelSwitcher(settings, models), settings, models)
    }

    private fun Fixture.install(model: SpeechModel) {
        models.modelFile(model).apply {
            parentFile?.mkdirs()
            writeText("model")
        }
    }

    private fun states(model: SpeechModel) =
        workManager.getWorkInfosForUniqueWork(ModelDownloadWorker.uniqueName(model)).get().map { it.state }

    @Test
    fun switchKeepsOldModelAndEnqueuesNew() =
        runTest {
            val f = fixture()
            f.install(SpeechModel.BASE)
            f.switcher.switchTo(SpeechModel.SMALL)
            val s = f.settings.settings.first()
            assertTrue(f.models.isDownloaded(SpeechModel.BASE))
            assertEquals(SpeechModel.BASE, s.speechModel)
            assertEquals(SpeechModel.SMALL, s.pendingSpeechModel)
            assertEquals(listOf(WorkInfo.State.ENQUEUED), states(SpeechModel.SMALL))
        }

    @Test
    fun completeSwitchPromotesAndDeletesOld() =
        runTest {
            val f = fixture()
            f.install(SpeechModel.BASE)
            f.switcher.switchTo(SpeechModel.SMALL)
            f.install(SpeechModel.SMALL)
            f.switcher.completeSwitch(SpeechModel.SMALL)
            val s = f.settings.settings.first()
            assertEquals(SpeechModel.SMALL, s.speechModel)
            assertNull(s.pendingSpeechModel)
            assertFalse(f.models.isDownloaded(SpeechModel.BASE))
            assertTrue(f.models.isDownloaded(SpeechModel.SMALL))
        }

    @Test
    fun completeSwitchIgnoresNonPending() =
        runTest {
            val f = fixture()
            f.install(SpeechModel.BASE)
            f.switcher.completeSwitch(SpeechModel.BASE)
            val s = f.settings.settings.first()
            assertEquals(SpeechModel.BASE, s.speechModel)
            assertNull(s.pendingSpeechModel)
            assertTrue(f.models.isDownloaded(SpeechModel.BASE))
        }

    @Test
    fun switchBackCancelsPending() =
        runTest {
            val f = fixture()
            f.install(SpeechModel.BASE)
            f.switcher.switchTo(SpeechModel.SMALL)
            f.switcher.switchTo(SpeechModel.BASE)
            val s = f.settings.settings.first()
            assertNull(s.pendingSpeechModel)
            assertEquals(SpeechModel.BASE, s.speechModel)
            assertEquals(listOf(WorkInfo.State.CANCELLED), states(SpeechModel.SMALL))
            assertTrue(f.models.isDownloaded(SpeechModel.BASE))
        }

    @Test
    fun switchWithoutOldFileSwitchesAtOnce() =
        runTest {
            val f = fixture()
            f.switcher.switchTo(SpeechModel.SMALL)
            val s = f.settings.settings.first()
            assertEquals(SpeechModel.SMALL, s.speechModel)
            assertNull(s.pendingSpeechModel)
            assertEquals(listOf(WorkInfo.State.ENQUEUED), states(SpeechModel.SMALL))
        }

    @Test
    fun switchToDownloadedModelPromotesAtOnce() =
        runTest {
            val f = fixture()
            f.install(SpeechModel.BASE)
            f.install(SpeechModel.SMALL)
            f.switcher.switchTo(SpeechModel.SMALL)
            val s = f.settings.settings.first()
            assertEquals(SpeechModel.SMALL, s.speechModel)
            assertNull(s.pendingSpeechModel)
            assertFalse(f.models.isDownloaded(SpeechModel.BASE))
        }
}
