package app.glose.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ButtonPadding = PaddingValues(horizontal = 24.dp)

@Composable
private fun ButtonContent(
    text: String,
    icon: (@Composable () -> Unit)?,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.invoke()
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

private fun Modifier.minHeight() = heightIn(min = Spacing.ButtonHeight)

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val colors = GloseTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier.minHeight(),
        enabled = enabled,
        shape = GloseShapes.Pill,
        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
        contentPadding = ButtonPadding,
    ) { ButtonContent(text, icon) }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val colors = GloseTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.minHeight(),
        enabled = enabled,
        shape = GloseShapes.Pill,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.neutral, contentColor = colors.ink),
        border = BorderStroke(1.dp, colors.line),
        contentPadding = ButtonPadding,
    ) { ButtonContent(text, icon) }
}

@Composable
fun GloseTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val colors = GloseTheme.colors
    TextButton(
        onClick = onClick,
        modifier = modifier.minHeight(),
        enabled = enabled,
        shape = GloseShapes.Pill,
        colors = ButtonDefaults.textButtonColors(contentColor = colors.ink),
        contentPadding = ButtonPadding,
    ) { ButtonContent(text, icon) }
}

@Composable
fun RecordButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = { RecordDot() },
) {
    val colors = GloseTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier.minHeight(),
        enabled = enabled,
        shape = GloseShapes.Pill,
        colors = ButtonDefaults.buttonColors(containerColor = colors.record, contentColor = colors.onRecord),
        contentPadding = ButtonPadding,
    ) { ButtonContent(text, icon) }
}

@Composable
fun ExtendedRecordButton(
    text: String = "Record",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GloseTheme.colors
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp),
        shape = GloseShapes.Pill,
        containerColor = colors.record,
        contentColor = colors.onRecord,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RecordDot()
            Text(
                text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@Composable
fun RecordDot(size: Dp = 14.dp) {
    Box(Modifier.size(size).background(LocalContentColor.current, CircleShape))
}
