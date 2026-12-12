package app.glose.data.model

import androidx.work.Data
import androidx.work.WorkInfo
import androidx.work.workDataOf
import app.glose.domain.model.ModelStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class ModelStatusMappingTest {
    private fun info(
        state: WorkInfo.State,
        progress: Data = Data.EMPTY,
    ) = WorkInfo(UUID.randomUUID(), state, emptySet(), progress = progress)

    @Test
    fun downloadedFileIsReady() {
        assertEquals(ModelStatus.Ready, modelStatus(info(WorkInfo.State.FAILED), downloaded = true))
    }

    @Test
    fun noWorkIsNotDownloaded() {
        assertEquals(ModelStatus.NotDownloaded, modelStatus(null, downloaded = false))
    }

    @Test
    fun runningReportsProgress() {
        val progress = workDataOf(ModelDownloadWorker.KEY_BYTES to 40L, ModelDownloadWorker.KEY_TOTAL to 100L)
        assertEquals(
            ModelStatus.Downloading(40, 100),
            modelStatus(info(WorkInfo.State.RUNNING, progress), downloaded = false),
        )
    }

    @Test
    fun enqueuedIsWaiting() {
        assertEquals(ModelStatus.Waiting, modelStatus(info(WorkInfo.State.ENQUEUED), downloaded = false))
    }

    @Test
    fun failedIsFailed() {
        assertEquals(ModelStatus.Failed, modelStatus(info(WorkInfo.State.FAILED), downloaded = false))
    }

    @Test
    fun cancelledIsNotDownloaded() {
        assertEquals(ModelStatus.NotDownloaded, modelStatus(info(WorkInfo.State.CANCELLED), downloaded = false))
    }
}
