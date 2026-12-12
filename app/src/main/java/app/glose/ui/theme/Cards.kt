package app.glose.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun GloseCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = GloseTheme.colors
    val inner: @Composable () -> Unit = {
        Column(
            Modifier.padding(horizontal = Spacing.CardHorizontal, vertical = Spacing.CardVertical),
            content = content,
        )
    }
    val border = BorderStroke(1.dp, colors.line)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = GloseShapes.Card,
            color = colors.surface,
            border = border,
            content = inner,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = GloseShapes.Card,
            color = colors.surface,
            border = border,
            content = inner,
        )
    }
}
