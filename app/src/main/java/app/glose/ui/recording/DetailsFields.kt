package app.glose.ui.recording

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.glose.ui.theme.ChipTone
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseTheme

/** The context, mode and words fields, shared by the recording screen (S03) and Edit details (S04). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.DetailsFields(
    context: String,
    vocabulary: String,
    modes: List<ModeChoice>,
    selectedModeId: Long?,
    onContextChange: (String) -> Unit,
    onVocabularyChange: (String) -> Unit,
    onModeSelected: (ModeChoice) -> Unit,
) {
    Spacer(Modifier.height(16.dp))
    FieldLabel("What's this about? (optional)")
    OutlinedTextField(context, onContextChange, Modifier.fillMaxWidth(), maxLines = 3, shape = GloseShapes.Card)
    Spacer(Modifier.height(16.dp))
    FieldLabel("Mode")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        modes.forEach { mode ->
            val isSelected = mode.id == selectedModeId
            GloseChip(
                mode.name,
                modifier = Modifier.semantics { selected = isSelected },
                tone = if (isSelected) ChipTone.Selected else ChipTone.Neutral,
                onClick = { onModeSelected(mode) },
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    FieldLabel("Words to listen for (optional)")
    OutlinedTextField(vocabulary, onVocabularyChange, Modifier.fillMaxWidth(), singleLine = true, shape = GloseShapes.Card)
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp), color = GloseTheme.colors.ink)
    Spacer(Modifier.height(8.dp))
}
