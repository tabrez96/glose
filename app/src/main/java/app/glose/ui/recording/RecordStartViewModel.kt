package app.glose.ui.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.SettingsRepository
import app.glose.domain.recording.RecordingState
import app.glose.recording.RecordingCommands
import app.glose.recording.RecordingSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

sealed interface RecordStartEvent {
    /** The UI checks (or asks for) the microphone permission, then calls [RecordStartViewModel.startRecording]. */
    data object CheckMicAndStart : RecordStartEvent

    data object OpenRecording : RecordStartEvent

    data object MicDenied : RecordStartEvent
}

private const val START_TIMEOUT_MS = 3_000L

@HiltViewModel
class RecordStartViewModel
    @Inject
    constructor(
        private val session: RecordingSession,
        private val settings: SettingsRepository,
        private val commands: RecordingCommands,
    ) : ViewModel() {
        private val _showConsent = MutableStateFlow(false)
        val showConsent: StateFlow<Boolean> = _showConsent.asStateFlow()
        private val _events = Channel<RecordStartEvent>(Channel.BUFFERED)
        val events: Flow<RecordStartEvent> = _events.receiveAsFlow()

        fun onRecord() {
            viewModelScope.launch {
                when {
                    session.state.value is RecordingState.Active -> _events.send(RecordStartEvent.OpenRecording)
                    settings.settings.first().consentReminder -> _showConsent.value = true
                    else -> _events.send(RecordStartEvent.CheckMicAndStart)
                }
            }
        }

        fun onConsentConfirmed(dontRemindAgain: Boolean) {
            _showConsent.value = false
            viewModelScope.launch {
                if (dontRemindAgain) settings.setConsentReminder(false)
                _events.send(RecordStartEvent.CheckMicAndStart)
            }
        }

        fun onConsentCancelled() {
            _showConsent.value = false
        }

        fun startRecording() {
            viewModelScope.launch {
                if (!commands.start()) {
                    _events.send(RecordStartEvent.MicDenied)
                    return@launch
                }
                // Open S03 only once the timer is really running; if the mic is busy, stay on S02.
                val active = withTimeoutOrNull(START_TIMEOUT_MS) { session.state.first { it is RecordingState.Active } }
                if (active != null) _events.send(RecordStartEvent.OpenRecording)
            }
        }

        fun onMicDenied() {
            viewModelScope.launch { _events.send(RecordStartEvent.MicDenied) }
        }
    }
