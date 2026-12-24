package app.glose.ui.model

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import app.glose.domain.onboarding.modelProgressText
import app.glose.ui.theme.ChipTone
import app.glose.ui.theme.GloseCard
import app.glose.ui.theme.GloseChip
import app.glose.ui.theme.GloseProgressBar
import app.glose.ui.theme.GloseShapes
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.TabularFigures

/** The two model cards and the download card, shared by the welcome model step and Settings. */
@Composable
internal fun ColumnScope.ModelPicker(
    selected: SpeechModel,
    status: ModelStatus,
    onSelectModel: (SpeechModel) -> Unit,
    onRetry: () -> Unit,
    showProgress: Boolean = true,
) {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    ModelCard(
        SpeechModel.BASE,
        "${SpeechModel.BASE.sizeMb} MB · faster, good for clear speech · about 10 min to process a 1-hour recording " +
            "on most phones",
        recommended = true,
        selected = selected == SpeechModel.BASE,
        onClick = { onSelectModel(SpeechModel.BASE) },
    )
    Spacer(Modifier.height(12.dp))
    ModelCard(
        SpeechModel.SMALL,
        "${SpeechModel.SMALL.sizeMb} MB · slower, better with accents and specialist words · about 30 min per hour " +
            "of audio",
        recommended = false,
        selected = selected == SpeechModel.SMALL,
        onClick = { onSelectModel(SpeechModel.SMALL) },
    )
    if (!showProgress) return
    Spacer(Modifier.height(12.dp))
    val p = modelProgressText(selected, status)
    GloseCard(Modifier.fillMaxWidth(), onClick = if (p.canRetry) onRetry else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.title, Modifier.weight(1f), style = type.labelLarge, color = colors.ink)
            p.amount?.let {
                Text(
                    it,
                    style = type.bodySmall.copy(fontFeatureSettings = TabularFigures),
                    color = colors.muted,
                )
            }
        }
        p.fraction?.let {
            Spacer(Modifier.height(8.dp))
            GloseProgressBar(it)
        }
        Spacer(Modifier.height(8.dp))
        Text(p.detail, style = type.bodySmall, color = colors.muted)
    }
}

@Composable
internal fun ModelCard(
    model: SpeechModel,
    description: String,
    recommended: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = GloseTheme.colors
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(GloseShapes.Card)
                .selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = GloseShapes.Card,
        color = colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.ink else colors.line),
    ) {
        Column(Modifier.padding(PaddingValues(horizontal = 16.dp, vertical = 14.dp))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    model.label,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 18.sp),
                    color = colors.ink,
                )
                if (recommended) GloseChip("Recommended", tone = ChipTone.Progress)
            }
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        }
    }
}
