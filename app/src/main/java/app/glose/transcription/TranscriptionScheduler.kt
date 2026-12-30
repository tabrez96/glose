package app.glose.transcription

import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import app.glose.speakers.DiarizeWorker
import javax.inject.Inject

interface TranscriptionScheduler {
    fun enqueue(recordingId: Long)

    /** Try again: replaces work that has already failed but is still winding down. */
    fun retry(recordingId: Long)
}

class WorkManagerTranscriptionScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : TranscriptionScheduler {
        /** KEEP: a recording already queued or transcribing is never started twice. */
        override fun enqueue(recordingId: Long) {
            workManager
                .beginUniqueWork(
                    TranscribeWorker.uniqueName(recordingId),
                    ExistingWorkPolicy.KEEP,
                    TranscribeWorker.request(recordingId),
                ).then(DiarizeWorker.request(recordingId))
                .enqueue()
        }

        /** REPLACE: a worker that stored FAILED but has not returned yet must not swallow the retry. */
        override fun retry(recordingId: Long) {
            workManager
                .beginUniqueWork(
                    TranscribeWorker.uniqueName(recordingId),
                    ExistingWorkPolicy.REPLACE,
                    TranscribeWorker.request(recordingId),
                ).then(DiarizeWorker.request(recordingId))
                .enqueue()
        }
    }
