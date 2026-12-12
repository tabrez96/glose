package app.glose.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** OpenType feature that keeps digits the same width, for timers and times. */
val TabularFigures = "tnum"

private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
) = TextStyle(
    fontFamily = FontFamily.Default,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
)

val GloseTypography =
    Typography(
        displayLarge = style(56, 64, FontWeight.Light).copy(fontFeatureSettings = TabularFigures),
        titleLarge = style(30, 36, FontWeight.SemiBold),
        titleMedium = style(22, 28, FontWeight.SemiBold),
        titleSmall = style(20, 26, FontWeight.SemiBold),
        bodyLarge = style(16, 24, FontWeight.Normal),
        bodyMedium = style(15, 22, FontWeight.Normal),
        bodySmall = style(13, 18, FontWeight.Normal),
        labelLarge = style(16, 20, FontWeight.SemiBold),
        labelMedium = style(13, 18, FontWeight.Bold).copy(letterSpacing = 0.8.sp),
        labelSmall = style(13, 16, FontWeight.Medium),
    )
