package app.glose.ui.recordings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.ModeRepository
import app.glose.data.RecordingRepository
import app.glose.domain.model.RecordingStatus
import app.glose.domain.recordings.RecordingSection
import app.glose.domain.recordings.buildSections
import app.glose.domain.recordings.excerpt
import app.glose.domain.vocabulary.parseVocabulary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.util.Locale
import javax.inject.Inject

data class RecordingsUiState(
    val loading: Boolean = true,
    val hasRecordings: Boolean = false,
    val query: String = "",
    val sections: List<RecordingSection> = emptyList(),
)

@HiltViewModel
class RecordingsViewModel
    @Inject
    constructor(
        private val recordingRepository: RecordingRepository,
        private val modeRepository: ModeRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val query = MutableStateFlow("")

        @OptIn(ExperimentalCoroutinesApi::class)
        val state: StateFlow<RecordingsUiState> =
            combine(recordingRepository.observeRecordings(), modeRepository.observeModes(), query) { r, m, q ->
                Triple(r, m, q)
            }.mapLatest { (recordings, modes, q) ->
                val matches = if (q.isBlank()) emptySet() else recordingRepository.recordingIdsWithText(q.trim())
                val excerpts =
                    recordings
                        .filter { it.status == RecordingStatus.READY }
                        .mapNotNull { recording ->
                            val texts = recordingRepository.getSegments(recording.id).map { it.text }
                            excerpt(texts, parseVocabulary(recording.vocabulary))?.let { recording.id to it }
                        }.toMap()
                RecordingsUiState(
                    loading = false,
                    hasRecordings = recordings.isNotEmpty(),
                    query = q,
                    sections =
                        buildSections(
                            recordings,
                            modes.associate { it.id to it.name },
                            excerpts,
                            clock.instant(),
                            clock.zone,
                            Locale.getDefault(),
                            q,
                            matches,
                        ),
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecordingsUiState())

        fun onQueryChange(value: String) {
            query.value = value
        }
    }
