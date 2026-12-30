package app.glose.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class ChipTone { Neutral, Selected, Success, Voices, Progress, Recording, Danger }

@Composable
fun GloseChip(
    text: String,
    modifier: Modifier = Modifier,
    tone: ChipTone = ChipTone.Neutral,
    onClick: (() -> Unit)? = null,
) {
    val colors = GloseTheme.colors
    val (container, content) =
        when (tone) {
            ChipTone.Neutral -> colors.neutral to colors.ink
            ChipTone.Selected -> colors.primary to colors.onPrimary
            ChipTone.Success -> colors.successSoft to colors.successText
            ChipTone.Voices -> colors.voicesSoft to colors.voicesText
            ChipTone.Progress -> colors.highlightedWord to colors.highlightedWordText
            ChipTone.Recording -> colors.record to colors.onRecord
            ChipTone.Danger -> colors.dangerSoft to colors.dangerText
        }
    val label: @Composable () -> Unit = {
        Box(
            Modifier.heightIn(min = 28.dp).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = MaterialTheme.typography.labelSmall)
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.minimumInteractiveComponentSize(),
            shape = GloseShapes.Pill,
            color = container,
            contentColor = content,
            content = label,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = GloseShapes.Pill,
            color = container,
            contentColor = content,
            content = label,
        )
    }
}
