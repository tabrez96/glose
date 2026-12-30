package app.glose.data.model

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.glose.domain.model.SpeechModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException
import java.util.concurrent.TimeUnit

@HiltWorker
class ModelDownloadWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val downloader: ModelDownloader,
        private val repository: ModelRepository,
        private val switcher: ModelSwitcher,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val key = inputData.getString(KEY_MODEL)
            val speech = SpeechModel.entries.firstOrNull { it.name == key }
            if (speech == null && key != SPEAKER_MODEL) return Result.failure()
            return try {
                val onProgress: suspend (Long, Long) -> Unit = { bytes, total ->
                    setProgress(workDataOf(KEY_BYTES to bytes, KEY_TOTAL to total))
                }
                if (speech != null) {
                    downloader.download(speech, repository.modelFile(speech), onProgress)
                    switcher.completeSwitch(speech)
                } else {
                    downloader.downloadSpeakerModel(repository.speakerModelFile(), onProgress)
                }
                Result.success()
            } catch (e: IOException) {
                if (runAttemptCount < MAX_ATTEMPTS - 1) Result.retry() else Result.failure()
            }
        }

        companion object {
            const val KEY_MODEL = "model"
            const val KEY_BYTES = "bytes"
            const val KEY_TOTAL = "total"
            const val MAX_ATTEMPTS = 3

            /** Input value of [KEY_MODEL] for the speaker-embedding model. */
            const val SPEAKER_MODEL = "SPEAKER"
            const val SPEAKER_MODEL_WORK = "model-download-$SPEAKER_MODEL"

            fun request(
                model: SpeechModel,
                wifiOnly: Boolean = true,
            ): OneTimeWorkRequest = build(model.name, wifiOnly)

            fun speakerModelRequest(wifiOnly: Boolean = true): OneTimeWorkRequest = build(SPEAKER_MODEL, wifiOnly)

            private fun build(
                modelKey: String,
                wifiOnly: Boolean,
            ): OneTimeWorkRequest =
                OneTimeWorkRequestBuilder<ModelDownloadWorker>()
                    .setConstraints(
                        Constraints
                            .Builder()
                            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                            .build(),
                    ).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                    .setInputData(workDataOf(KEY_MODEL to modelKey))
                    .build()

            fun uniqueName(model: SpeechModel) = "model-download-${model.name}"
        }
    }
