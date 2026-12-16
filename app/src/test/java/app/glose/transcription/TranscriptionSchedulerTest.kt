package app.glose.transcription

import androidx.work.WorkManager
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
        assertEquals(1, infos.size)
        assertTrue(TranscribeWorker::class.java.name in infos.single().tags)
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
