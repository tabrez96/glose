package app.glose.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class Settings(
    val onboardingDone: Boolean = false,
    val consentReminder: Boolean = true,
    val speechModel: SpeechModel = SpeechModel.BASE,
    val globalVocabulary: String = "",
)

@Singleton
class SettingsRepository
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) {
        val settings: Flow<Settings> = dataStore.data.map { it.toSettings() }

        suspend fun setOnboardingDone(done: Boolean) {
            dataStore.edit { it[ONBOARDING_DONE] = done }
        }

        suspend fun setConsentReminder(enabled: Boolean) {
            dataStore.edit { it[CONSENT_REMINDER] = enabled }
        }

        suspend fun setSpeechModel(model: SpeechModel) {
            dataStore.edit { it[SPEECH_MODEL] = model.name }
        }

        suspend fun setGlobalVocabulary(vocabulary: String) {
            dataStore.edit { it[GLOBAL_VOCABULARY] = vocabulary }
        }

        private fun Preferences.toSettings(): Settings {
            val defaults = Settings()
            val rawModel = this[SPEECH_MODEL]
            return Settings(
                onboardingDone = this[ONBOARDING_DONE] ?: defaults.onboardingDone,
                consentReminder = this[CONSENT_REMINDER] ?: defaults.consentReminder,
                speechModel = SpeechModel.entries.firstOrNull { it.name == rawModel } ?: defaults.speechModel,
                globalVocabulary = this[GLOBAL_VOCABULARY] ?: defaults.globalVocabulary,
            )
        }

        internal companion object {
            val ONBOARDING_DONE = booleanPreferencesKey("onboardingDone")
            val CONSENT_REMINDER = booleanPreferencesKey("consentReminder")
            val SPEECH_MODEL = stringPreferencesKey("speechModel")
            val GLOBAL_VOCABULARY = stringPreferencesKey("globalVocabulary")
        }
    }
