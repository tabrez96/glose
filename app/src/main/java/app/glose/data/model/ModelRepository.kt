package app.glose.data.model

import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import app.glose.data.AppFilesDir
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeakerEmbeddingModel
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModelRepository
    @Inject
    constructor(
        private val workManager: WorkManager,
        @AppFilesDir private val filesDir: File,
    ) {
        private val filesChanged = MutableStateFlow(0)

        val modelsDir: File get() = File(filesDir, "models")

        fun modelFile(model: SpeechModel): File = File(modelsDir, model.fileName)

        fun isDownloaded(model: SpeechModel): Boolean = modelFile(model).isFile

        fun speakerModelFile(): File = File(modelsDir, SpeakerEmbeddingModel.FILE_NAME)

        fun isSpeakerModelDownloaded(): Boolean = speakerModelFile().isFile

        /** Starts the speaker model download unless it is on the device or queued or running. Wi-Fi only by default. */
        fun downloadSpeakerModel(wifiOnly: Boolean = true) {
            if (isSpeakerModelDownloaded()) return
            workManager.enqueueUniqueWork(
                ModelDownloadWorker.SPEAKER_MODEL_WORK,
                ExistingWorkPolicy.KEEP,
                ModelDownloadWorker.speakerModelRequest(wifiOnly),
            )
        }

        /** Starts the download unless the model is on the device or already queued or running. Wi-Fi only by default. */
        fun download(
            model: SpeechModel,
            wifiOnly: Boolean = true,
        ) {
            if (isDownloaded(model)) return
            enqueue(model, wifiOnly, ExistingWorkPolicy.KEEP)
        }

        /**
         * Starts again after a failure; the part file is kept, so it resumes. Running work is left alone, so two
         * workers never write the same part file; finished (failed) work is replaced.
         */
        fun retry(
            model: SpeechModel,
            wifiOnly: Boolean = true,
        ) {
            if (isDownloaded(model)) return
            enqueue(model, wifiOnly, ExistingWorkPolicy.KEEP)
        }

        fun delete(model: SpeechModel) {
            workManager.cancelUniqueWork(ModelDownloadWorker.uniqueName(model))
            // Part first: a download that publishes before this runs gets its target deleted below, and one that
            // publishes after finds no part file and fails, so the model is never left behind.
            val part = File(modelFile(model).path + ModelDownloader.PART_SUFFIX)
            part.delete()
            File(part.path + ModelDownloader.ETAG_SUFFIX).delete()
            modelFile(model).delete()
            filesChanged.update { it + 1 }
        }

        fun status(model: SpeechModel): Flow<ModelStatus> =
            workManager
                .getWorkInfosForUniqueWorkFlow(ModelDownloadWorker.uniqueName(model))
                .combine(filesChanged) { infos, _ -> modelStatus(infos.lastOrNull(), isDownloaded(model)) }

        private fun enqueue(
            model: SpeechModel,
            wifiOnly: Boolean,
            policy: ExistingWorkPolicy,
        ) {
            workManager.enqueueUniqueWork(
                ModelDownloadWorker.uniqueName(model),
                policy,
                ModelDownloadWorker.request(model, wifiOnly),
            )
        }
    }

internal fun modelStatus(
    info: WorkInfo?,
    downloaded: Boolean,
): ModelStatus =
    when {
        downloaded -> {
            ModelStatus.Ready
        }

        info == null -> {
            ModelStatus.NotDownloaded
        }

        else -> {
            when (info.state) {
                WorkInfo.State.RUNNING -> {
                    ModelStatus.Downloading(
                        info.progress.getLong(ModelDownloadWorker.KEY_BYTES, 0),
                        info.progress.getLong(ModelDownloadWorker.KEY_TOTAL, 0),
                    )
                }

                WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> {
                    ModelStatus.Waiting
                }

                WorkInfo.State.FAILED -> {
                    ModelStatus.Failed
                }

                WorkInfo.State.SUCCEEDED, WorkInfo.State.CANCELLED -> {
                    ModelStatus.NotDownloaded
                }
            }
        }
    }
