package app.glose.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.ModeRepository
import app.glose.data.SettingsRepository
import app.glose.data.ai.ApiKeyStore
import app.glose.data.ai.ProviderConfig
import app.glose.data.model.ModelRepository
import app.glose.data.model.ModelSwitcher
import app.glose.domain.model.Mode
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val modes: List<Mode> = emptyList(),
    val speechModel: SpeechModel = SpeechModel.BASE,
    val speechModelStatus: ModelStatus = ModelStatus.NotDownloaded,
    val pendingModel: SpeechModel? = null,
    val pendingStatus: ModelStatus? = null,
    val globalVocabulary: String = "",
    val consentReminder: Boolean = true,
    /** "Claude: saved · OpenAI: not set" */
    val aiKeysSummary: String = "",
    /** False until the stored settings have been read once. */
    val loaded: Boolean = false,
)

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
        private val modeRepository: ModeRepository,
        private val modelRepository: ModelRepository,
        private val modelSwitcher: ModelSwitcher,
        apiKeys: ApiKeyStore,
    ) : ViewModel() {
        /** The models travel with their statuses, so a model is never paired with another model's progress. */
        private data class Statuses(
            val current: SpeechModel,
            val currentStatus: ModelStatus,
            val pending: SpeechModel?,
            val pendingStatus: ModelStatus?,
        )

        @OptIn(ExperimentalCoroutinesApi::class)
        val state: StateFlow<SettingsUiState> =
            combine(
                modeRepository.observeModes(),
                settingsRepository.settings,
                settingsRepository.settings
                    .map { it.speechModel to it.pendingSpeechModel }
                    .distinctUntilChanged()
                    .flatMapLatest { (current, pending) ->
                        combine(
                            modelRepository.status(current).onStart { emit(ModelStatus.NotDownloaded) },
                            pending?.let { modelRepository.status(it).onStart { emit(ModelStatus.Waiting) } } ?: flowOf(null),
                        ) { currentStatus, pendingStatus -> Statuses(current, currentStatus, pending, pendingStatus) }
                    },
                apiKeys.observe(),
            ) { modes, settings, statuses, providers ->
                SettingsUiState(
                    modes = modes,
                    speechModel = statuses.current,
                    speechModelStatus = statuses.currentStatus,
                    pendingModel = statuses.pending,
                    pendingStatus = statuses.pendingStatus,
                    globalVocabulary = settings.globalVocabulary,
                    consentReminder = settings.consentReminder,
                    aiKeysSummary = aiKeysSummary(providers),
                    loaded = true,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

        init {
            // Catches up when the download finished but the process died before the switch was recorded.
            viewModelScope.launch {
                settingsRepository.settings.first().pendingSpeechModel?.let {
                    if (modelRepository.isDownloaded(it)) modelSwitcher.completeSwitch(it) else modelRepository.download(it)
                }
            }
        }

        fun onSelectModel(model: SpeechModel) {
            viewModelScope.launch { modelSwitcher.switchTo(model) }
        }

        fun onRetryModel() {
            viewModelScope.launch {
                val s = settingsRepository.settings.first()
                modelRepository.retry(s.pendingSpeechModel ?: s.speechModel)
            }
        }

        fun onDeleteModel() {
            viewModelScope.launch { modelRepository.delete(settingsRepository.settings.first().speechModel) }
        }

        fun onDownloadModel() {
            viewModelScope.launch { modelRepository.download(settingsRepository.settings.first().speechModel) }
        }

        fun onConsentReminderChange(enabled: Boolean) {
            viewModelScope.launch { settingsRepository.setConsentReminder(enabled) }
        }

        fun onSaveVocabulary(text: String) {
            viewModelScope.launch { settingsRepository.setGlobalVocabulary(text.trim()) }
        }
    }

internal fun aiKeysSummary(providers: List<ProviderConfig>): String =
    providers.joinToString(" · ") { "${it.provider.displayName}: ${if (it.hasKey) "saved" else "not set"}" }
