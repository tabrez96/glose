package app.glose.transcription

import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import javax.inject.Inject

interface TranscriptionScheduler {
    fun enqueue(recordingId: Long)
}

class WorkManagerTranscriptionScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : TranscriptionScheduler {
        /** KEEP: a recording already queued or transcribing is never started twice. */
        override fun enqueue(recordingId: Long) {
            workManager.enqueueUniqueWork(
                TranscribeWorker.uniqueName(recordingId),
                ExistingWorkPolicy.KEEP,
                TranscribeWorker.request(recordingId),
            )
        }
    }
