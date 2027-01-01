package app.glose.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.ai.ApiKeyStore
import app.glose.data.ai.ProviderConfig
import app.glose.domain.ai.AiModel
import app.glose.domain.ai.AiProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ApiKeysViewModel
    @Inject
    constructor(
        private val keys: ApiKeyStore,
    ) : ViewModel() {
        val providers: StateFlow<List<ProviderConfig>> =
            keys.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

        /** Saved without contacting the provider: the key is first used when the user sends. */
        fun onSaveKey(
            provider: AiProvider,
            key: String,
            model: AiModel,
        ) {
            if (key.isBlank()) return
            viewModelScope.launch {
                keys.save(provider, key)
                keys.setModel(provider, model)
            }
        }

        fun onSelectModel(
            provider: AiProvider,
            model: AiModel,
        ) {
            viewModelScope.launch { keys.setModel(provider, model) }
        }

        fun onRemove(provider: AiProvider) {
            viewModelScope.launch { keys.remove(provider) }
        }
    }
