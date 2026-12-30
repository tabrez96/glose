package app.glose.transcription

import androidx.work.WorkInfo
import androidx.work.WorkManager
import app.glose.speakers.DiarizeWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TranscriptionSchedulerTest {
    @Test
    fun enqueuesUniqueWorkPerRecording() {
        val workManager = WorkManager.getInstance(RuntimeEnvironment.getApplication())
        val scheduler = WorkManagerTranscriptionScheduler(workManager)
        scheduler.enqueue(5)
        scheduler.enqueue(5)
        val infos = workManager.getWorkInfosForUniqueWork("transcribe-5").get()
        assertEquals(2, infos.size)
        assertTrue(infos.any { TranscribeWorker::class.java.name in it.tags })
    }

    @Test
    fun diarizationIsChainedAfterTranscription() {
        val workManager = WorkManager.getInstance(RuntimeEnvironment.getApplication())
        val scheduler = WorkManagerTranscriptionScheduler(workManager)
        scheduler.enqueue(1)
        assertChained(workManager.getWorkInfosForUniqueWork("transcribe-1").get())
        scheduler.retry(1)
        assertChained(workManager.getWorkInfosForUniqueWork("transcribe-1").get())
    }

    private fun assertChained(infos: List<WorkInfo>) {
        assertEquals(2, infos.size)
        val diarize = infos.single { DiarizeWorker::class.java.name in it.tags }
        assertEquals(WorkInfo.State.BLOCKED, diarize.state)
        assertTrue(infos.any { TranscribeWorker::class.java.name in it.tags })
    }

    @Test
    fun requestCarriesRecordingId() {
        assertEquals(
            5L,
            TranscribeWorker
                .request(5)
                .workSpec.input
                .getLong(TranscribeWorker.KEY_RECORDING_ID, -1),
        )
    }
}
