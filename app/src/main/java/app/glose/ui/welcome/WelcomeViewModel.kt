package app.glose.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.SettingsRepository
import app.glose.data.model.ModelRepository
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

enum class WelcomeStep { CONSENT, MIC_DENIED, MODEL }

data class WelcomeUiState(
    val step: WelcomeStep = WelcomeStep.CONSENT,
    val consentReminder: Boolean = true,
    val model: SpeechModel = SpeechModel.BASE,
    val modelStatus: ModelStatus = ModelStatus.NotDownloaded,
)

@HiltViewModel
class WelcomeViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
        private val modelRepository: ModelRepository,
    ) : ViewModel() {
        private val step = MutableStateFlow(WelcomeStep.CONSENT)

        /** Keeps read-then-write model changes from overlapping. */
        private val modelSelectionLock = Mutex()

        @OptIn(ExperimentalCoroutinesApi::class)
        val state: StateFlow<WelcomeUiState> =
            combine(
                step,
                settingsRepository.settings,
                settingsRepository.settings
                    .map { it.speechModel }
                    .distinctUntilChanged()
                    // Seeded, so step changes never wait for WorkManager's first database query.
                    // The model travels with its status, so a new model is never paired with the old one's progress.
                    .flatMapLatest { model ->
                        modelRepository.status(model).onStart { emit(ModelStatus.NotDownloaded) }.map { model to it }
                    },
            ) { step, settings, (model, status) ->
                WelcomeUiState(step, settings.consentReminder, model, status)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WelcomeUiState())

        fun onConsentReminderChange(enabled: Boolean) {
            viewModelScope.launch { settingsRepository.setConsentReminder(enabled) }
        }

        fun onMicResult(granted: Boolean) {
            if (granted) goToModelStep() else step.value = WelcomeStep.MIC_DENIED
        }

        fun onNotNow() = goToModelStep()

        /** Back from either later step; a running download keeps going. */
        fun onBack() {
            step.value = WelcomeStep.CONSENT
        }

        private fun goToModelStep() {
            step.value = WelcomeStep.MODEL
            viewModelScope.launch {
                modelSelectionLock.withLock {
                    // Writes the default explicitly, so the choice is stored even if it is never changed.
                    val model = settingsRepository.settings.first().speechModel
                    settingsRepository.setSpeechModel(model)
                    modelRepository.download(model)
                }
            }
        }

        fun onSelectModel(model: SpeechModel) {
            viewModelScope.launch {
                modelSelectionLock.withLock {
                    val old = settingsRepository.settings.first().speechModel
                    if (old != model) {
                        // Deleting cancels the old download and its part file, so only one model is fetched.
                        modelRepository.delete(old)
                        settingsRepository.setSpeechModel(model)
                    }
                    modelRepository.download(model)
                }
            }
        }

        fun onRetry() {
            viewModelScope.launch {
                modelSelectionLock.withLock {
                    modelRepository.retry(settingsRepository.settings.first().speechModel)
                }
            }
        }

        fun finish(onDone: () -> Unit) {
            viewModelScope.launch {
                settingsRepository.setOnboardingDone(true)
                onDone()
            }
        }
    }
