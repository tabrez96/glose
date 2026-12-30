package app.glose.ui.transcript

import androidx.compose.ui.graphics.Color
import app.glose.domain.model.Speaker
import app.glose.domain.model.label

/** How one speaker appears on S04: avatar letter, label and whether it is still unnamed. */
data class SpeakerLabel(
    val id: Long,
    val number: Int,
    val label: String,
    val initial: String,
    val named: Boolean,
)

fun speakerLabel(speaker: Speaker): SpeakerLabel {
    val name = speaker.name?.trim().orEmpty()
    return SpeakerLabel(
        id = speaker.id,
        number = speaker.index,
        label = speaker.label(),
        initial = if (name.isEmpty()) speaker.index.toString() else name.first().uppercase(),
        named = name.isNotEmpty(),
    )
}

/** ux.md speaker colours, in order: Speaker 1 gets the first, Speaker 5 the first again. */
fun speakerColor(
    colors: List<Color>,
    number: Int,
): Color = colors[(number - 1).mod(colors.size)]
