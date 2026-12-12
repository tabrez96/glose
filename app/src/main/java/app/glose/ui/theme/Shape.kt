package app.glose.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object GloseShapes {
    val Card = RoundedCornerShape(16.dp)
    val Sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val Pill = CircleShape
}

object Spacing {
    val Grid = 4.dp
    val Screen = 16.dp
    val CardHorizontal = 16.dp
    val CardVertical = 14.dp
    val CardGap = 12.dp
    val ButtonHeight = 48.dp
    val TouchTarget = 48.dp
}

internal val GloseMaterialShapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        medium = GloseShapes.Card,
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(24.dp),
    )
