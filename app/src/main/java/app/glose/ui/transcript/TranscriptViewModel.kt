package app.glose.ui.transcript

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.glose.data.AppFilesDir
import app.glose.data.ModeRepository
import app.glose.data.RecordingRepository
import app.glose.data.SettingsRepository
import app.glose.data.SpeakerRepository
import app.glose.data.ai.AiAnswerRepository
import app.glose.data.ai.ApiKeyStore
import app.glose.domain.ai.AiAnswer
import app.glose.domain.ai.AiAnswerStatus
import app.glose.domain.ai.AiProvider
import app.glose.domain.ai.answerTime
import app.glose.domain.ai.answersCountText
import app.glose.domain.model.RecordingStatus
import app.glose.domain.recording.normaliseContext
import app.glose.domain.recordings.recordingTitle
import app.glose.domain.time.formatElapsed
import app.glose.domain.transcript.exportText
import app.glose.domain.transcript.segmentAt
import app.glose.domain.transcript.timeLeftText
import app.glose.domain.transcript.transcriptMeta
import app.glose.domain.vocabulary.parseVocabulary
import app.glose.playback.AudioPlayer
import app.glose.playback.PlaybackState
import app.glose.playback.SegmentPlayback
import app.glose.transcription.FailureReason
import app.glose.transcription.TranscriptionScheduler
import app.glose.ui.recording.ModeChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Provider

enum class TranscriptStatus { TRANSCRIBING, READY, FAILED }

data class SegmentRow(
    val id: Long,
    val startMs: Long,
    val endMs: Long,
    val time: String,
    val text: String,
    val edited: Boolean,
    val speaker: SpeakerLabel? = null,
)

data class TranscriptUiState(
    val loading: Boolean = true,
    /** The recording no longer exists (deleted), so the screen closes. */
    val missing: Boolean = false,
    val title: String = "",
    val meta: String = "",
    val modeName: String = "",
    val status: TranscriptStatus = TranscriptStatus.TRANSCRIBING,
    val progress: Int = 0,
    val timeLeft: String = "",
    val failureMessage: String = "",
    val words: List<String> = emptyList(),
    val segments: List<SegmentRow> = emptyList(),
    val durationMs: Long = 0,
    val positionMs: Long = 0,
    val playing: Boolean = false,
    val playingSegmentId: Long? = null,
    val context: String = "",
    val vocabulary: String = "",
    val modes: List<ModeChoice> = emptyList(),
    val selectedModeId: Long = 0,
    val speakers: List<SpeakerLabel> = emptyList(),
    val answers: AnswersSummary? = null,
)

/** The S04 card: how many answers are kept, and the newest to open. */
data class AnswersSummary(
    val title: String,
    val latestId: Long,
    val latest: String,
)

/** Failed attempts are not answers; null when there is nothing to show. */
internal fun answersSummary(
    answers: List<AiAnswer>,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
): AnswersSummary? {
    val kept = answers.filter { it.status != AiAnswerStatus.FAILED }
    val latest = kept.firstOrNull() ?: return null
    val time = if (latest.status == AiAnswerStatus.SENDING) "sending now" else answerTime(latest.createdAt, now, zone, locale)
    return AnswersSummary(answersCountText(kept.size), latest.id, "Latest: ${latest.provider.displayName}, ${latest.modeName}, $time")
}

internal fun failureMessage(reason: String?): String =
    when (reason) {
        null -> "Your phone stopped Glose while it was working (this can happen to save battery). The recording is safe."
        FailureReason.AUDIO_MISSING -> "The audio file for this recording is missing."
        else -> "$reason The recording is safe."
    }

private fun RecordingStatus.toTranscriptStatus(): TranscriptStatus =
    when (this) {
        RecordingStatus.READY -> TranscriptStatus.READY
        RecordingStatus.FAILED -> TranscriptStatus.FAILED
        else -> TranscriptStatus.TRANSCRIBING
    }

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TranscriptViewModel
    @Inject
    constructor(
        private val recordings: RecordingRepository,
        private val speakers: SpeakerRepository,
        modeRepository: ModeRepository,
        settingsRepository: SettingsRepository,
        private val scheduler: TranscriptionScheduler,
        private val players: Provider<AudioPlayer>,
        @param:AppFilesDir private val filesDir: File,
        private val clock: Clock,
        private val answers: AiAnswerRepository,
        private val apiKeys: ApiKeyStore,
    ) : ViewModel() {
        private val recordingId = MutableStateFlow<Long?>(null)
        private val playbackState = MutableStateFlow(PlaybackState())
        private var playback: SegmentPlayback? = null
        private var ticker: Job? = null
        private val playbackLock = Mutex()
        private var playbackGeneration = 0
        private val sendModeId = MutableStateFlow<Long?>(null)

        val state: StateFlow<TranscriptUiState> =
            recordingId
                .flatMapLatest { id ->
                    if (id == null) {
                        flowOf(TranscriptUiState())
                    } else {
                        val content =
                            combine(
                                recordings.observeRecording(id),
                                recordings.observeSegments(id),
                                speakers.observeSpeakers(id),
                                ::Triple,
                            )
                        combine(
                            content,
                            modeRepository.observeModes(),
                            settingsRepository.settings,
                            playbackState,
                            answers.observeForRecording(id),
                        ) { (recording, segments, speakerList), modes, settings, playing, answerList ->
                            if (recording == null) {
                                TranscriptUiState(loading = false, missing = true)
                            } else {
                                val locale = Locale.getDefault()
                                val labels = speakerList.map(::speakerLabel)
                                val byId = labels.associateBy { it.id }
                                TranscriptUiState(
                                    loading = false,
                                    title = recordingTitle(recording, clock.zone, locale),
                                    meta = transcriptMeta(recording, clock.instant(), clock.zone, locale),
                                    modeName = modes.firstOrNull { it.id == recording.modeId }?.name.orEmpty(),
                                    status = recording.status.toTranscriptStatus(),
                                    progress = recording.progress,
                                    timeLeft = timeLeftText(recording.durationMs, recording.transcribedUntilMs, settings.speechModel),
                                    failureMessage = failureMessage(recording.failureReason),
                                    words = parseVocabulary(recording.vocabulary),
                                    segments =
                                        segments.map {
                                            SegmentRow(
                                                it.id,
                                                it.startMs,
                                                it.endMs,
                                                formatElapsed(it.startMs),
                                                it.text,
                                                it.edited,
                                                it.speakerId?.let(byId::get),
                                            )
                                        },
                                    durationMs = recording.durationMs,
                                    positionMs = playing.positionMs,
                                    playing = playing.playing,
                                    playingSegmentId = if (playing.playing) segmentAt(segments, playing.positionMs)?.id else null,
                                    context = recording.context.orEmpty(),
                                    vocabulary = recording.vocabulary,
                                    modes = modes.map { ModeChoice(it.id, it.name) },
                                    selectedModeId = recording.modeId,
                                    speakers = labels,
                                    answers = answersSummary(answerList, clock.instant(), clock.zone, locale),
                                )
                            }
                        }.onStart { emit(TranscriptUiState()) }
                    }
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TranscriptUiState())

        /** The S05 sheet; collected only while the sheet is open. */
        val sendToAi: StateFlow<SendToAiState> =
            recordingId
                .flatMapLatest { id ->
                    if (id == null) {
                        flowOf(SendToAiState())
                    } else {
                        combine(
                            combine(
                                recordings.observeRecording(id),
                                recordings.observeSegments(id),
                                speakers.observeSpeakers(id),
                                modeRepository.observeModes(),
                                sendModeId,
                            ) { recording, segments, speakerList, modes, chosen ->
                                sendToAiState(recording, segments, speakerList, modes, chosen)
                            },
                            apiKeys.observe(),
                        ) { state, providers -> state.copy(providers = providers) }.onStart { emit(SendToAiState()) }
                    }
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SendToAiState())

        /** Each opening of the sheet starts on the recording's own mode. */
        fun openSendToAi() {
            sendModeId.value = null
        }

        /** Applies to the request only; the recording keeps its saved mode. */
        fun onSendModeSelected(id: Long) {
            sendModeId.value = id
        }

        /**
         * Sends the request shown in the sheet. Only called from the Send button; the answer screen takes over from here.
         * If the sheet is closed before the request is saved, nothing is sent.
         */
        fun onSend(
            provider: AiProvider,
            onSent: (Long) -> Unit,
        ) {
            val id = recordingId.value ?: return
            val sheet = sendToAi.value
            if (sheet.preview.isEmpty()) return
            val modeName =
                sheet.modes
                    .firstOrNull { it.id == sheet.selectedModeId }
                    ?.name
                    .orEmpty()
            viewModelScope.launch {
                apiKeys.confirmSend(provider)
                onSent(answers.send(id, provider, modeName, sheet.preview))
            }
        }

        fun load(id: Long) {
            if (recordingId.value == id) return
            sendModeId.value = null
            stopPlayback()
            recordingId.value = id
        }

        fun onSegmentTap(segment: SegmentRow) = withPlayback { it.playSegment(segment.startMs, segment.endMs) }

        fun onPlayPause() = withPlayback { it.toggle() }

        private fun withPlayback(action: (SegmentPlayback) -> Unit) {
            val generation = playbackGeneration
            viewModelScope.launch {
                playbackLock.withLock {
                    if (generation != playbackGeneration) return@withLock
                    val p = playback ?: openPlayback(generation) ?: return@withLock
                    action(p)
                    playbackState.value = p.tick()
                    ticker?.cancel()
                    ticker =
                        viewModelScope.launch {
                            while (playbackState.value.playing) {
                                delay(TICK_MS)
                                playbackState.value = p.tick()
                            }
                        }
                }
            }
        }

        /** Opens the recording's audio once; null if the file is missing, unreadable or the screen has left meanwhile. */
        private suspend fun openPlayback(generation: Int): SegmentPlayback? {
            val id = recordingId.value ?: return null
            val recording = recordings.getRecording(id) ?: return null
            if (generation != playbackGeneration) return null
            val file = File(filesDir, recording.audioPath)
            if (!file.isFile) return null
            val player = players.get()
            return try {
                player.open(file)
                SegmentPlayback(player).also { playback = it }
            } catch (e: IOException) {
                player.release()
                null
            } catch (e: IllegalStateException) {
                player.release()
                null
            }
        }

        /** Called when the screen leaves and before another recording loads. */
        fun stopPlayback() {
            playbackGeneration++
            ticker?.cancel()
            ticker = null
            playback?.release()
            playback = null
            playbackState.value = PlaybackState()
        }

        override fun onCleared() = stopPlayback()

        /** Saves [text] for [segment] unless it is blank or unchanged. */
        fun onEditText(
            segment: SegmentRow,
            text: String,
        ) {
            val trimmed = text.trim()
            if (trimmed.isEmpty() || trimmed == segment.text) return
            viewModelScope.launch { recordings.updateSegmentText(segment.id, trimmed) }
        }

        fun onSaveDetails(
            context: String,
            modeId: Long,
            vocabulary: String,
        ) {
            val id = recordingId.value ?: return
            viewModelScope.launch { recordings.updateDetails(id, normaliseContext(context), modeId, vocabulary.trim()) }
        }

        fun onTryAgain() {
            val id = recordingId.value ?: return
            viewModelScope.launch {
                recordings.queueTranscription(id)
                scheduler.retry(id)
            }
        }

        fun onDelete() {
            val id = recordingId.value ?: return
            stopPlayback()
            viewModelScope.launch { recordings.delete(id) }
        }

        fun onChangeSpeaker(
            segment: SegmentRow,
            speakerId: Long,
        ) {
            if (segment.speaker?.id == speakerId) return
            viewModelScope.launch { speakers.setSegmentSpeaker(segment.id, speakerId) }
        }

        fun onSomeoneElse(segment: SegmentRow) {
            val id = recordingId.value ?: return
            viewModelScope.launch { speakers.addSpeakerForSegment(id, segment.id, segment.startMs) }
        }

        /** Plain paragraphs without speakers; "Name (role): text" lines when the recording has speakers. */
        suspend fun shareText(): String {
            val title = state.value.title
            val id = recordingId.value ?: return title
            val segments = recordings.getSegments(id)
            val speakerList = speakers.getSpeakers(id)
            return if (speakerList.isEmpty()) {
                exportText(title, segments.map { it.text })
            } else {
                exportText(title, speakerList, segments)
            }
        }

        private companion object {
            const val TICK_MS = 50L
        }
    }
