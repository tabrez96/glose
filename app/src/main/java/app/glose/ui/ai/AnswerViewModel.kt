package app.glose.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.RecordingRepository
import app.glose.data.ai.AiAnswerRepository
import app.glose.domain.ai.AiAnswer
import app.glose.domain.ai.AiAnswerStatus
import app.glose.domain.ai.AiFailure
import app.glose.domain.ai.AiProvider
import app.glose.domain.ai.AnswerPosition
import app.glose.domain.ai.answerPosition
import app.glose.domain.ai.answerTime
import app.glose.domain.model.Recording
import app.glose.domain.recordings.recordingTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.Locale
import javax.inject.Inject

data class AnswerUiState(
    /** The answer this state describes, so a result left over from another answer is not applied to the open one. */
    val id: Long? = null,
    val loading: Boolean = true,
    /** The answer no longer exists (deleted or cancelled), so the screen closes. */
    val missing: Boolean = false,
    val recordingTitle: String = "",
    /** "Claude · Sonnet 5.5 · Learn · today 10:52" */
    val sourceLine: String = "",
    val provider: AiProvider = AiProvider.CLAUDE,
    val status: AiAnswerStatus = AiAnswerStatus.SENDING,
    val text: String = "",
    val failure: AiFailure? = null,
    val request: String = "",
    /** Set only when the recording has more than one kept answer. */
    val position: AnswerPosition? = null,
)

@HiltViewModel
class AnswerViewModel
    @Inject
    constructor(
        private val answers: AiAnswerRepository,
        private val recordings: RecordingRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val answerId = MutableStateFlow<Long?>(null)

        @OptIn(ExperimentalCoroutinesApi::class)
        val state: StateFlow<AnswerUiState> =
            answerId
                .flatMapLatest { id ->
                    if (id == null) {
                        flowOf(AnswerUiState())
                    } else {
                        answers.observe(id).flatMapLatest { answer ->
                            if (answer == null) {
                                flowOf(AnswerUiState(id = id, loading = false, missing = true))
                            } else {
                                combine(
                                    recordings.observeRecording(answer.recordingId),
                                    answers.observeForRecording(answer.recordingId),
                                ) { recording, siblings -> toUiState(answer, recording, answerPosition(siblings, answer.id)) }
                            }
                        }
                    }
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnswerUiState())

        private fun toUiState(
            answer: AiAnswer,
            recording: Recording?,
            position: AnswerPosition?,
        ): AnswerUiState {
            val locale = Locale.getDefault()
            val whenText =
                if (answer.status ==
                    AiAnswerStatus.SENDING
                ) {
                    "sending now"
                } else {
                    answerTime(answer.createdAt, clock.instant(), clock.zone, locale)
                }
            return AnswerUiState(
                id = answer.id,
                loading = false,
                recordingTitle = recording?.let { recordingTitle(it, clock.zone, locale) }.orEmpty(),
                sourceLine = "${answer.provider.displayName} · ${answer.modelLabel} · ${answer.modeName} · $whenText",
                provider = answer.provider,
                status = answer.status,
                text = answer.text.orEmpty(),
                failure = answer.failure,
                request = answer.request,
                position = position,
            )
        }

        fun load(id: Long) {
            answerId.value = id
        }

        /** The pager moves within the recording's answers without leaving the screen. */
        fun onOpenAnswer(id: Long) {
            answerId.value = id
        }

        /** Acts on the answer on screen, like Cancel. */
        fun onTryAgain() {
            val id = state.value.id ?: return
            viewModelScope.launch { answers.retry(id) }
        }

        /** Acts on the answer on screen, which can lag the requested one for a moment after paging. */
        fun onCancelOrDelete() {
            val id = state.value.id ?: return
            viewModelScope.launch { answers.cancel(id) }
        }
    }
