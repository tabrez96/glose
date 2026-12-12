package app.glose.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val BarCentres = listOf(0.26f, 0.38f, 0.50f, 0.62f, 0.74f)
private val BarHeights = listOf(0.30f, 0.50f, 0.62f, 0.50f, 0.30f)

/** The brand mark: sound bars on a navy tile with a highlighter band across the middle. */
@Composable
fun GloseMark(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) {
    Canvas(modifier.size(size).semantics { contentDescription = "Glose" }) {
        val s = this.size.width
        drawRoundRect(Navy, size = this.size, cornerRadius = CornerRadius(0.22f * s))
        val barWidth = 0.07f * s

        fun drawBars(
            color: Color,
            indices: IntRange,
        ) {
            for (i in indices) {
                val h = BarHeights[i] * s
                drawRoundRect(
                    color,
                    topLeft = Offset(BarCentres[i] * s - barWidth / 2, (s - h) / 2),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2),
                )
            }
        }
        drawBars(White, BarCentres.indices)
        val bandStart = Offset(0.32f * s, 0.32f * s)
        val bandSize = Size(0.36f * s, 0.36f * s)
        drawRoundRect(Highlighter, bandStart, bandSize, CornerRadius(0.04f * s))
        clipRect(bandStart.x, bandStart.y, bandStart.x + bandSize.width, bandStart.y + bandSize.height) {
            drawBars(Navy, 1..3)
        }
    }
}
