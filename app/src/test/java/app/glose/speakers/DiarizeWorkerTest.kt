package app.glose.speakers

import androidx.work.BackoffPolicy
import androidx.work.ListenableWorker
import org.junit.Assert.assertEquals
import org.junit.Test

class DiarizeWorkerTest {
    @Test
    fun outcomesMapToWorkResults() {
        assertEquals(ListenableWorker.Result.success(), DiarizeOutcome.DONE.toWorkResult())
        assertEquals(ListenableWorker.Result.retry(), DiarizeOutcome.WAIT_FOR_MODEL.toWorkResult())
        assertEquals(ListenableWorker.Result.failure(), DiarizeOutcome.FAILED.toWorkResult())
    }

    @Test
    fun requestCarriesRecordingIdAndBacksOffLinearly() {
        val spec = DiarizeWorker.request(7).workSpec
        assertEquals(7L, spec.input.getLong(DiarizeWorker.KEY_RECORDING_ID, -1))
        assertEquals(BackoffPolicy.LINEAR, spec.backoffPolicy)
    }
}
