package app.glose.ui.recording

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.ModeRepository
import app.glose.data.RecordingRepository
import app.glose.domain.recording.PauseReason
import app.glose.domain.recording.RecordingState
import app.glose.domain.recording.normaliseContext
import app.glose.domain.recording.pushLevel
import app.glose.recording.ElapsedClock
import app.glose.recording.RecordingCommands
import app.glose.recording.RecordingSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

data class ModeChoice(
    val id: Long,
    val name: String,
)

data class RecordingUiState(
    val loading: Boolean = true,
    /** The session is idle, so the screen closes. */
    val finished: Boolean = false,
    val paused: Boolean = false,
    val pauseReason: PauseReason? = null,
    val elapsedMs: Long = 0,
    val levels: List<Float> = emptyList(),
    val modes: List<ModeChoice> = emptyList(),
    val selectedModeId: Long? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RecordingViewModel
    @Inject
    constructor(
        private val session: RecordingSession,
        private val recordings: RecordingRepository,
        modeRepository: ModeRepository,
        private val commands: RecordingCommands,
        private val elapsedClock: ElapsedClock,
    ) : ViewModel() {
        // Compose state, so typing never lags behind a flow.
        var context by mutableStateOf("")
            private set
        var vocabulary by mutableStateOf("")
            private set

        private var recordingId: Long? = null
        private var modeId: Long = 0
        private val saveMutex = Mutex()

        init {
            // Load the row once per recording, so database echoes never overwrite typing.
            viewModelScope.launch {
                session.state
                    .map { (it as? RecordingState.Active)?.recordingId }
                    .distinctUntilChanged()
                    .collect { id ->
                        // Forget the previous recording, so edits never reach it or wait on it.
                        recordingId = null
                        context = ""
                        vocabulary = ""
                        if (id != null) {
                            recordings.getRecording(id)?.let {
                                recordingId = id
                                modeId = it.modeId
                                context = it.context.orEmpty()
                                vocabulary = it.vocabulary
                            }
                        }
                    }
            }
        }

        private val recordingFlow =
            session.state.flatMapLatest { state ->
                (state as? RecordingState.Active)?.let { recordings.observeRecording(it.recordingId) } ?: flowOf(null)
            }
        private val ticks =
            flow {
                while (true) {
                    emit(Unit)
                    delay(1_000)
                }
            }
        private val levelFlow =
            flow {
                var levels = emptyList<Float>()
                while (true) {
                    levels = pushLevel(levels, session.level())
                    emit(levels)
                    delay(100)
                }
            }

        val state: StateFlow<RecordingUiState> =
            combine(session.state, recordingFlow, modeRepository.observeModes(), ticks, levelFlow) { s, recording, modes, _, levels ->
                when (s) {
                    is RecordingState.Active -> {
                        RecordingUiState(
                            loading = false,
                            paused = s.paused,
                            pauseReason = s.pauseReason,
                            elapsedMs = s.elapsedMs(elapsedClock.nowMs()),
                            levels = levels,
                            modes = modes.map { ModeChoice(it.id, it.name) },
                            selectedModeId = recording?.modeId,
                        )
                    }

                    RecordingState.Idle -> {
                        RecordingUiState(loading = false, finished = true)
                    }
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), RecordingUiState())

        fun onContextChange(value: String) {
            context = value.replace('\n', ' ')
            save()
        }

        fun onVocabularyChange(value: String) {
            vocabulary = value
            save()
        }

        fun onModeSelected(mode: ModeChoice) {
            modeId = mode.id
            save()
            viewModelScope.launch { session.updateModeName(mode.name) }
        }

        fun onPauseResume() {
            if (state.value.paused) commands.resume() else commands.pause()
        }

        fun onStop() = commands.stop()

        private fun save() {
            val id = recordingId ?: return
            val c = normaliseContext(context)
            val m = modeId
            val v = vocabulary
            // The mutex is fair, so writes land in the order they were typed.
            viewModelScope.launch { saveMutex.withLock { recordings.updateDetails(id, c, m, v) } }
        }
    }
