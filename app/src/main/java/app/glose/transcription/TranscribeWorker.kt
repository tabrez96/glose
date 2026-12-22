package app.glose.transcription

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

@HiltWorker
class TranscribeWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val transcriber: Transcriber,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val id = inputData.getLong(KEY_RECORDING_ID, -1)
            if (id < 0) return Result.failure()
            ensureTranscriptionChannel(applicationContext)
            return transcriber.run(id) { progress -> showProgress(progress) }.toWorkResult()
        }

        private suspend fun showProgress(progress: Int) {
            val notification = buildTranscriptionNotification(applicationContext, progress)
            val info =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ForegroundInfo(TRANSCRIPTION_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    ForegroundInfo(TRANSCRIPTION_NOTIFICATION_ID, notification)
                }
            try {
                setForeground(info)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                // Android 12+ refuses a foreground start from the background; the work still runs and resumes if stopped.
            }
        }

        companion object {
            const val KEY_RECORDING_ID = "recordingId"

            fun request(recordingId: Long): OneTimeWorkRequest =
                OneTimeWorkRequestBuilder<TranscribeWorker>()
                    .setInputData(workDataOf(KEY_RECORDING_ID to recordingId))
                    .setBackoffCriteria(BackoffPolicy.LINEAR, 2, TimeUnit.MINUTES)
                    .build()

            fun uniqueName(recordingId: Long) = "transcribe-$recordingId"
        }
    }

internal fun TranscribeOutcome.toWorkResult(): ListenableWorker.Result =
    when (this) {
        TranscribeOutcome.DONE -> ListenableWorker.Result.success()
        TranscribeOutcome.WAIT_FOR_MODEL -> ListenableWorker.Result.retry()
        TranscribeOutcome.FAILED -> ListenableWorker.Result.failure()
    }
