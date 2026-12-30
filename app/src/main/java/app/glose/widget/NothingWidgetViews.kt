package app.glose.widget

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import app.glose.R
import app.glose.domain.recording.WidgetModel
import app.glose.domain.time.formatElapsed
import app.glose.domain.time.spokenElapsed
import app.glose.domain.widget.DotMatrix
import app.glose.recording.RecordLauncherActivity
import app.glose.recording.RecordingService
import app.glose.recording.openRecordingPendingIntent
import app.glose.recording.servicePendingIntent

private const val TITLE_DOT_PX = 4
private const val TIMER_DOT_PX = 8

/** [nowMs] is on the elapsed clock and gives the timer of a running recording. */
fun nothingWidgetViews(
    context: Context,
    model: WidgetModel,
    nowMs: Long,
): RemoteViews {
    val title = dotMatrixBitmap(DotMatrix.render("GLOSE"), TITLE_DOT_PX)
    if (model is WidgetModel.Idle) {
        val views = RemoteViews(context.packageName, R.layout.widget_nothing_ready)
        views.setImageViewBitmap(R.id.nothing_title, title)
        val record = RecordLauncherActivity.pendingIntent(context)
        views.setOnClickPendingIntent(R.id.nothing_button, record)
        views.setOnClickPendingIntent(R.id.nothing_root, record)
        return views
    }
    val views = RemoteViews(context.packageName, R.layout.widget_nothing_recording)
    views.setImageViewBitmap(R.id.nothing_title, title)
    val recording = model is WidgetModel.Recording
    val elapsed =
        when (model) {
            is WidgetModel.Recording -> (nowMs - model.chronometerBaseMs).coerceAtLeast(0)
            is WidgetModel.Paused -> model.elapsedMs
            is WidgetModel.Idle -> 0L
        }
    views.setViewVisibility(R.id.nothing_rec_dot, if (recording) View.VISIBLE else View.GONE)
    views.setViewVisibility(R.id.nothing_rec_label, if (recording) View.VISIBLE else View.GONE)
    views.setViewVisibility(R.id.nothing_paused_label, if (recording) View.GONE else View.VISIBLE)
    val grid = DotMatrix.render(formatElapsed(elapsed))
    views.setImageViewBitmap(R.id.nothing_timer_lit, dotMatrixBitmap(grid, TIMER_DOT_PX))
    views.setImageViewBitmap(R.id.nothing_timer_unlit, dotMatrixBitmap(grid, TIMER_DOT_PX, allDots = true))
    views.setContentDescription(R.id.nothing_timer_lit, "${if (recording) "Recording" else "Paused"}, ${spokenElapsed(elapsed)}")
    views.setOnClickPendingIntent(R.id.nothing_button, servicePendingIntent(context, RecordingService.ACTION_STOP))
    views.setOnClickPendingIntent(R.id.nothing_root, openRecordingPendingIntent(context))
    return views
}
