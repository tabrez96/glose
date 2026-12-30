package app.glose.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import app.glose.MainActivity
import app.glose.R
import app.glose.domain.recording.WidgetModel
import app.glose.domain.time.formatElapsed
import app.glose.recording.RecordLauncherActivity
import app.glose.recording.RecordingService
import app.glose.recording.openRecordingPendingIntent
import app.glose.recording.servicePendingIntent

enum class WidgetSize(
    val provider: Class<out AppWidgetProvider>,
    @LayoutRes val layout: Int,
) {
    WIDE(RecordWidget4x1::class.java, R.layout.widget_record_4x1),
    SQUARE(RecordWidget2x2::class.java, R.layout.widget_record_2x2),
}

private const val RECORDING_HINT = "Tap to open · square to stop"

/** Differs from the 0 (transcription notification) and 2 ([openRecordingPendingIntent]): all target MainActivity and extras don't count when matching. */
private const val OPEN_APP_REQUEST = 1

fun widgetViews(
    context: Context,
    model: WidgetModel,
    size: WidgetSize,
): RemoteViews {
    val views = RemoteViews(context.packageName, size.layout)
    val wide = size == WidgetSize.WIDE
    when (model) {
        is WidgetModel.Idle -> {
            views.setViewVisibility(R.id.widget_title, View.VISIBLE)
            views.setTextViewText(R.id.widget_title, context.getString(if (wide) R.string.app_name else R.string.widget_record))
            views.setViewVisibility(R.id.widget_timer, View.GONE)
            views.setChronometer(R.id.widget_timer, 0L, null, false)
            if (wide) views.setTextViewText(R.id.widget_subtitle, model.subtitle)
            views.setImageViewResource(R.id.widget_button, R.drawable.ic_widget_record)
            views.setContentDescription(R.id.widget_button, context.getString(R.string.widget_record))
            val record = RecordLauncherActivity.pendingIntent(context)
            views.setOnClickPendingIntent(R.id.widget_button, record)
            val root =
                if (wide) {
                    PendingIntent.getActivity(
                        context,
                        OPEN_APP_REQUEST,
                        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                } else {
                    record
                }
            views.setOnClickPendingIntent(R.id.widget_root, root)
        }

        is WidgetModel.Recording, is WidgetModel.Paused -> {
            if (model is WidgetModel.Recording) {
                views.setViewVisibility(R.id.widget_title, View.GONE)
                views.setViewVisibility(R.id.widget_timer, View.VISIBLE)
                views.setChronometer(R.id.widget_timer, model.chronometerBaseMs, if (wide) "Recording · %s" else "%s", true)
            } else if (model is WidgetModel.Paused) {
                // Static text: a Chronometer would recompute its time from the clock whenever the views are re-applied.
                views.setViewVisibility(R.id.widget_timer, View.GONE)
                views.setChronometer(R.id.widget_timer, 0L, null, false)
                views.setViewVisibility(R.id.widget_title, View.VISIBLE)
                views.setTextViewText(R.id.widget_title, "Paused · ${formatElapsed(model.elapsedMs)}")
            }
            if (wide) views.setTextViewText(R.id.widget_subtitle, RECORDING_HINT)
            views.setImageViewResource(R.id.widget_button, R.drawable.ic_widget_stop)
            views.setContentDescription(R.id.widget_button, context.getString(R.string.widget_stop))
            views.setOnClickPendingIntent(
                R.id.widget_button,
                servicePendingIntent(context, RecordingService.ACTION_STOP),
            )
            views.setOnClickPendingIntent(R.id.widget_root, openRecordingPendingIntent(context))
        }
    }
    return views
}
