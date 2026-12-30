package app.glose.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import app.glose.domain.widget.DotGrid

/** Draws [grid] as round white dots on transparent; [allDots] draws every cell (the faint unlit layer). */
fun dotMatrixBitmap(
    grid: DotGrid,
    dotPx: Int,
    allDots: Boolean = false,
): Bitmap {
    val pitch = dotPx + dotPx / 2
    val bitmap = Bitmap.createBitmap(grid.width * pitch, grid.height * pitch, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    for (y in 0 until grid.height) {
        for (x in 0 until grid.width) {
            if (allDots || grid.isLit(x, y)) {
                canvas.drawCircle(x * pitch + pitch / 2f, y * pitch + pitch / 2f, dotPx / 2f, paint)
            }
        }
    }
    return bitmap
}
