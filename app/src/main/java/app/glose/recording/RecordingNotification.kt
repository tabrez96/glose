package app.glose.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import app.glose.MainActivity
import app.glose.R
import app.glose.domain.recording.RecordingState
import app.glose.domain.recording.recordingNotificationText
import app.glose.domain.recording.recordingNotificationTitle

const val RECORDING_CHANNEL_ID = "recording"
const val RECORDING_NOTIFICATION_ID = 1

/** Record red from the design's colours. */
private const val RECORD_RED = 0xFFC8442F.toInt()

fun ensureRecordingChannel(context: Context) {
    val channel =
        NotificationChannel(RECORDING_CHANNEL_ID, "Recording", NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(false)
        }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

fun buildRecordingNotification(
    context: Context,
    state: RecordingState.Active,
    elapsedMs: Long,
): Notification {
    val open =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_OPEN_RECORDING, true),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    val (toggleLabel, toggleAction) =
        if (state.paused) {
            "Resume" to RecordingService.ACTION_RESUME
        } else {
            "Pause" to RecordingService.ACTION_PAUSE
        }
    return Notification
        .Builder(context, RECORDING_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_recording)
        .setColor(RECORD_RED)
        .setContentTitle(recordingNotificationTitle(state.paused, elapsedMs, state.pauseReason))
        .setContentText(recordingNotificationText(state.modeName))
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setCategory(Notification.CATEGORY_SERVICE)
        .setContentIntent(open)
        .addAction(action(context, toggleLabel, toggleAction))
        .addAction(action(context, "Stop and save", RecordingService.ACTION_STOP))
        .build()
}

private fun action(
    context: Context,
    label: String,
    action: String,
): Notification.Action =
    Notification.Action
        .Builder(
            Icon.createWithResource(context, R.drawable.ic_notification_recording),
            label,
            servicePendingIntent(context, action),
        ).build()

private fun servicePendingIntent(
    context: Context,
    action: String,
): PendingIntent =
    PendingIntent.getService(
        context,
        action.hashCode(),
        RecordingService.intent(context, action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
