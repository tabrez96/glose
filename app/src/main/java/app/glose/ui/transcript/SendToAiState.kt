package app.glose.ui.transcript

import app.glose.domain.model.Mode
import app.glose.domain.model.Recording
import app.glose.domain.model.Segment
import app.glose.domain.prompt.PromptBuilder
import app.glose.domain.prompt.lengthLine
import app.glose.domain.prompt.transcriptWordCount
import app.glose.ui.recording.ModeChoice

data class SendToAiState(
    val modes: List<ModeChoice> = emptyList(),
    val selectedModeId: Long = 0,
    val preview: String = "",
    val length: String = "",
)

/** The mode chosen in the sheet, else the recording's mode, else the default, else the first. */
internal fun sendToAiState(
    recording: Recording?,
    segments: List<Segment>,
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
        // Speaker names arrive with M2; until then the request says "Speakers not identified."
        preview = PromptBuilder.build(mode.template, recording.context, emptyList(), segments),
        length = lengthLine(recording.durationMs, transcriptWordCount(segments)),
    )
}
