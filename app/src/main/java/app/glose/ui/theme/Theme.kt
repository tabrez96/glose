package app.glose.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Follows the system dark setting; there is no in-app switch. */
@Composable
fun GloseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkGloseColors else LightGloseColors
    CompositionLocalProvider(LocalGloseColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = GloseTypography,
            shapes = GloseMaterialShapes,
            content = content,
        )
    }
}

object GloseTheme {
    val colors: GloseColors
        @Composable @ReadOnlyComposable
        get() = LocalGloseColors.current
}
