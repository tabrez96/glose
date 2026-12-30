package app.glose.speakers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Runs after [app.glose.transcription.TranscribeWorker]. No foreground notification: it takes about a minute. */
@HiltWorker
class DiarizeWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val diarizer: Diarizer,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val id = inputData.getLong(KEY_RECORDING_ID, -1)
            if (id < 0) return Result.failure()
            return diarizer.run(id).toWorkResult()
        }

        companion object {
            const val KEY_RECORDING_ID = "recordingId"

            fun request(recordingId: Long): OneTimeWorkRequest =
                OneTimeWorkRequestBuilder<DiarizeWorker>()
                    .setInputData(workDataOf(KEY_RECORDING_ID to recordingId))
                    .setBackoffCriteria(BackoffPolicy.LINEAR, 2, TimeUnit.MINUTES)
                    .build()
        }
    }

internal fun DiarizeOutcome.toWorkResult(): ListenableWorker.Result =
    when (this) {
        DiarizeOutcome.DONE -> ListenableWorker.Result.success()
        DiarizeOutcome.WAIT_FOR_MODEL -> ListenableWorker.Result.retry()
        DiarizeOutcome.FAILED -> ListenableWorker.Result.failure()
    }
