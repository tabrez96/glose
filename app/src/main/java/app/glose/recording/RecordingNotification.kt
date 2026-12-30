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
import app.glose.domain.recording.CONSENT_REMINDER_NOTIFICATION_TEXT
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

/** Not 0 (the transcription notification's) nor 1 (the widget's): extras don't count when matching. */
private const val OPEN_RECORDING_REQUEST = 2

/** Opens the recording screen (S03). */
fun openRecordingPendingIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(
        context,
        OPEN_RECORDING_REQUEST,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_OPEN_RECORDING, true),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

fun buildRecordingNotification(
    context: Context,
    state: RecordingState.Active,
    elapsedMs: Long,
    consentReminder: Boolean = false,
): Notification {
    val (toggleLabel, toggleAction) =
        if (state.paused) {
            "Resume" to RecordingService.ACTION_RESUME
        } else {
            "Pause" to RecordingService.ACTION_PAUSE
        }
    val text = if (consentReminder) CONSENT_REMINDER_NOTIFICATION_TEXT else recordingNotificationText(state.modeName)
    val builder =
        Notification
            .Builder(context, RECORDING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_recording)
            .setColor(RECORD_RED)
            .setContentTitle(recordingNotificationTitle(state.paused, elapsedMs, state.pauseReason))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setContentIntent(openRecordingPendingIntent(context))
            .addAction(action(context, toggleLabel, toggleAction))
            .addAction(action(context, "Stop and save", RecordingService.ACTION_STOP))
    if (consentReminder) {
        builder
            .setStyle(Notification.BigTextStyle().bigText(CONSENT_REMINDER_NOTIFICATION_TEXT))
            .addAction(discardAction(context, state.recordingId))
    }
    return builder.build()
}

/** Bound to one recording: its own request code keeps another recording's action from rewriting this intent. */
private fun discardAction(
    context: Context,
    recordingId: Long,
): Notification.Action =
    Notification.Action
        .Builder(
            Icon.createWithResource(context, R.drawable.ic_notification_recording),
            "Stop and delete",
            PendingIntent.getService(
                context,
                recordingId.toInt(),
                RecordingService
                    .intent(context, RecordingService.ACTION_DISCARD)
                    .putExtra(RecordingService.EXTRA_RECORDING_ID, recordingId),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        ).build()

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

internal fun servicePendingIntent(
    context: Context,
    action: String,
): PendingIntent =
    PendingIntent.getService(
        context,
        action.hashCode(),
        RecordingService.intent(context, action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
