package app.glose.data.model

import androidx.work.WorkManager
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ModelRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun repository() = ModelRepository(WorkManager.getInstance(RuntimeEnvironment.getApplication()), tmp.root)

    @Test
    fun modelFileIsUnderFilesModels() {
        assertEquals(File(tmp.root, "models/ggml-base.bin"), repository().modelFile(SpeechModel.BASE))
    }

    @Test
    fun isDownloadedOnlyForFinalFile() {
        val repository = repository()
        val file = repository.modelFile(SpeechModel.BASE)
        file.parentFile.mkdirs()
        File(file.path + ".part").writeBytes(ByteArray(3))
        assertFalse(repository.isDownloaded(SpeechModel.BASE))
        file.writeBytes(ByteArray(3))
        assertTrue(repository.isDownloaded(SpeechModel.BASE))
    }

    @Test
    fun deleteRemovesModelAndPart() {
        val repository = repository()
        val file = repository.modelFile(SpeechModel.BASE)
        val part = File(file.path + ".part")
        file.parentFile.mkdirs()
        file.writeBytes(ByteArray(3))
        part.writeBytes(ByteArray(3))
        repository.delete(SpeechModel.BASE)
        assertFalse(file.exists())
        assertFalse(part.exists())
    }

    @Test
    fun deleteNotifiesStatusCollectors() =
        runBlocking {
            val repository = repository()
            val file = repository.modelFile(SpeechModel.BASE)
            file.parentFile.mkdirs()
            file.writeBytes(ByteArray(3))
            val statuses = Channel<ModelStatus>(Channel.UNLIMITED)
            val job = launch(Dispatchers.Default) { repository.status(SpeechModel.BASE).collect { statuses.send(it) } }
            assertEquals(ModelStatus.Ready, withTimeout(5_000) { statuses.receive() })
            repository.delete(SpeechModel.BASE)
            assertEquals(ModelStatus.NotDownloaded, withTimeout(5_000) { statuses.receive() })
            job.cancel()
        }
}
