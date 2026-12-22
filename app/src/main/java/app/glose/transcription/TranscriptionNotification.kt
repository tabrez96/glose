package app.glose.transcription

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.glose.MainActivity
import app.glose.R
import app.glose.domain.transcription.transcribingNotificationTitle

const val TRANSCRIPTION_CHANNEL_ID = "transcription"
const val TRANSCRIPTION_NOTIFICATION_ID = 2

fun ensureTranscriptionChannel(context: Context) {
    val channel =
        NotificationChannel(TRANSCRIPTION_CHANNEL_ID, "Transcription", NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(false)
        }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

fun buildTranscriptionNotification(
    context: Context,
    progress: Int,
): Notification {
    val open =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    return Notification
        .Builder(context, TRANSCRIPTION_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_recording)
        .setContentTitle(transcribingNotificationTitle(progress))
        .setProgress(100, progress, false)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setCategory(Notification.CATEGORY_PROGRESS)
        .setContentIntent(open)
        .build()
}
