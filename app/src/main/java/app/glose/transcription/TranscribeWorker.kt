package app.glose.transcription

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class TranscribeWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
    ) : CoroutineWorker(context, params) {
        // Stub: transcription is implemented with the transcription worker.
        override suspend fun doWork(): Result = Result.success()

        companion object {
            const val KEY_RECORDING_ID = "recordingId"

            fun request(recordingId: Long): OneTimeWorkRequest =
                OneTimeWorkRequestBuilder<TranscribeWorker>()
                    .setInputData(workDataOf(KEY_RECORDING_ID to recordingId))
                    .build()

            fun uniqueName(recordingId: Long) = "transcribe-$recordingId"
        }
    }
