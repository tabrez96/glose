package app.glose.ui.theme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun GloseSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = GloseTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors =
            SwitchDefaults.colors(
                checkedTrackColor = colors.primary,
                checkedThumbColor = colors.onPrimary,
                checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = colors.line,
                uncheckedThumbColor = colors.surface,
                uncheckedBorderColor = Color.Transparent,
            ),
    )
}

@Composable
fun GloseProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val colors = GloseTheme.colors
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth().height(8.dp).clip(GloseShapes.Pill),
        color = colors.primary,
        trackColor = colors.line,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}
