package app.glose.ui.transcript

import app.glose.data.ai.ProviderConfig
import app.glose.domain.model.Mode
import app.glose.domain.model.Recording
import app.glose.domain.model.Segment
import app.glose.domain.model.Speaker
import app.glose.domain.prompt.PromptBuilder
import app.glose.domain.prompt.lengthLine
import app.glose.domain.prompt.transcriptWordCount
import app.glose.ui.recording.ModeChoice

data class SendToAiState(
    val modes: List<ModeChoice> = emptyList(),
    val selectedModeId: Long = 0,
    val preview: String = "",
    val length: String = "",
    /** Both providers, with or without a key; filled in by the view model. */
    val providers: List<ProviderConfig> = emptyList(),
)

/** The mode chosen in the sheet, else the recording's mode, else the default, else the first. */
internal fun sendToAiState(
    recording: Recording?,
    segments: List<Segment>,
    speakers: List<Speaker>,
    modes: List<Mode>,
    chosenModeId: Long?,
): SendToAiState {
    if (recording == null) return SendToAiState()
    val mode =
        modes.firstOrNull { it.id == chosenModeId }
            ?: modes.firstOrNull { it.id == recording.modeId }
            ?: modes.firstOrNull { it.isDefault }
            ?: modes.firstOrNull()
            ?: return SendToAiState()
    return SendToAiState(
        modes = modes.map { ModeChoice(it.id, it.name) },
        selectedModeId = mode.id,
        preview = PromptBuilder.build(mode.template, recording.context, speakers, segments),
        length = lengthLine(recording.durationMs, transcriptWordCount(segments)),
    )
}
