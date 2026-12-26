package app.glose.ui.modes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.ModeRepository
import app.glose.domain.model.BuiltInMode
import app.glose.domain.model.Mode
import app.glose.domain.prompt.BuiltInTemplates
import app.glose.domain.prompt.TextSelection
import app.glose.domain.prompt.insertTag
import app.glose.domain.prompt.snapToTag
import app.glose.domain.prompt.validateTemplate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModeEditorUiState(
    val loading: Boolean = true,
    /** 0 for a new mode that is not saved yet. */
    val modeId: Long = 0,
    val builtIn: BuiltInMode? = null,
    val name: String = "",
    val instructions: TextFieldValue = TextFieldValue(""),
    /** True when the saved mode is already the default: the switch is on and cannot be turned off here. */
    val isDefault: Boolean = false,
    val useForNewRecordings: Boolean = false,
    val showTranscriptError: Boolean = false,
    /** Saved, deleted or the mode no longer exists: the screen closes. */
    val done: Boolean = false,
    /** A save is in flight: further saves are ignored. */
    val saving: Boolean = false,
) {
    val isNew: Boolean get() = modeId == 0L
    val title: String get() = name.trim().ifEmpty { if (isNew) "New mode" else "" }
    val canSave: Boolean get() = !loading && !saving && name.isNotBlank()
}

private fun atEnd(text: String) = TextFieldValue(text, TextRange(text.length))

@HiltViewModel
class ModeEditorViewModel
    @Inject
    constructor(
        private val modes: ModeRepository,
    ) : ViewModel() {
        private val _state = MutableStateFlow(ModeEditorUiState())
        val state: StateFlow<ModeEditorUiState> = _state
        private var loadJob: Job? = null

        /** False for a fresh ViewModel (for example after process death), true once [load] has been called. */
        var hasLoaded = false
            private set

        /** The ViewModel is activity-scoped, so every call starts from scratch. */
        fun load(id: Long) {
            hasLoaded = true
            loadJob?.cancel()
            _state.value = ModeEditorUiState(loading = true, modeId = id)
            loadJob =
                viewModelScope.launch {
                    if (id == 0L) {
                        _state.update { it.copy(instructions = atEnd(BuiltInTemplates.NEW_MODE), loading = false) }
                        return@launch
                    }
                    val mode = modes.getMode(id)
                    if (mode == null) {
                        _state.update { it.copy(loading = false, done = true) }
                    } else {
                        _state.update {
                            it.copy(
                                loading = false,
                                builtIn = mode.builtIn,
                                name = mode.name,
                                instructions = atEnd(mode.template),
                                isDefault = mode.isDefault,
                                useForNewRecordings = mode.isDefault,
                            )
                        }
                    }
                }
        }

        /** The screen has closed: forget `done` so the next visit does not close at once. */
        fun onClosed() = _state.update { it.copy(done = false) }

        fun onNameChange(name: String) = _state.update { it.copy(name = name) }

        fun onInstructionsChange(value: TextFieldValue) {
            val snapped = snapToTag(value.text, TextSelection(value.selection.start, value.selection.end))
            _state.update {
                it.copy(
                    instructions = value.copy(selection = TextRange(snapped.start, snapped.end)),
                    showTranscriptError = false,
                )
            }
        }

        fun onInsertTag(tag: String) {
            _state.update {
                val value = it.instructions
                val edit = insertTag(value.text, TextSelection(value.selection.min, value.selection.max), tag)
                it.copy(
                    instructions = TextFieldValue(edit.text, TextRange(edit.selection.start, edit.selection.end)),
                    showTranscriptError = false,
                )
            }
        }

        fun onUseForNewRecordingsChange(on: Boolean) = _state.update { if (it.isDefault) it else it.copy(useForNewRecordings = on) }

        fun onSave() {
            val s = _state.value
            if (!s.canSave) return
            val text = s.instructions.text
            if (validateTemplate(text) != null) {
                _state.update { it.copy(showTranscriptError = true) }
                return
            }
            _state.update { it.copy(saving = true) }
            viewModelScope.launch {
                val name = s.name.trim()
                if (s.isNew) {
                    val id = modes.createCustom(name, text)
                    if (s.useForNewRecordings) modes.setDefault(id)
                } else {
                    modes.updateNameAndTemplate(s.modeId, name, text)
                    if (s.useForNewRecordings && !s.isDefault) modes.setDefault(s.modeId)
                }
                _state.update { it.copy(done = true) }
            }
        }

        fun onReset() {
            val s = _state.value
            if (s.builtIn == null) return
            viewModelScope.launch {
                modes.resetToOriginal(s.modeId)
                val mode: Mode = modes.getMode(s.modeId) ?: return@launch
                _state.update {
                    it.copy(name = mode.name, instructions = atEnd(mode.template), showTranscriptError = false)
                }
            }
        }

        fun onDelete() {
            val s = _state.value
            if (s.loading || s.builtIn != null || s.isNew) return
            viewModelScope.launch {
                modes.deleteCustom(s.modeId)
                _state.update { it.copy(done = true) }
            }
        }
    }
