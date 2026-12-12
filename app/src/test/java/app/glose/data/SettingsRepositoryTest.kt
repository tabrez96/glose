package app.glose.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.dataStore() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "settings.preferences_pb") }

    @Test
    fun defaults() =
        runTest {
            val settings = SettingsRepository(dataStore()).settings.first()
            assertEquals(
                Settings(onboardingDone = false, consentReminder = true, speechModel = SpeechModel.BASE, globalVocabulary = ""),
                settings,
            )
        }

    @Test
    fun settersPersist() =
        runTest {
            val repository = SettingsRepository(dataStore())
            repository.setSpeechModel(SpeechModel.SMALL)
            assertEquals(SpeechModel.SMALL, repository.settings.first().speechModel)
            repository.setConsentReminder(false)
            assertEquals(false, repository.settings.first().consentReminder)
            repository.setOnboardingDone(true)
            assertEquals(true, repository.settings.first().onboardingDone)
            repository.setGlobalVocabulary("kubelet, etcd")
            assertEquals("kubelet, etcd", repository.settings.first().globalVocabulary)
        }

    @Test
    fun unknownSpeechModelFallsBackToBase() =
        runTest {
            val store = dataStore()
            store.edit { it[SettingsRepository.SPEECH_MODEL] = "TINY" }
            assertEquals(SpeechModel.BASE, SettingsRepository(store).settings.first().speechModel)
        }
}
