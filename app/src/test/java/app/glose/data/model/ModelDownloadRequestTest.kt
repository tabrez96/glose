package app.glose.data.model

import androidx.work.NetworkType
import app.glose.domain.model.SpeechModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ModelDownloadRequestTest {
    @Test
    fun requiresUnmeteredNetworkByDefault() {
        val request = ModelDownloadWorker.request(SpeechModel.BASE)
        assertEquals(NetworkType.UNMETERED, request.workSpec.constraints.requiredNetworkType)
    }

    @Test
    fun allowsAnyNetworkWhenNotWifiOnly() {
        val request = ModelDownloadWorker.request(SpeechModel.BASE, wifiOnly = false)
        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
    }

    @Test
    fun carriesModelName() {
        val request = ModelDownloadWorker.request(SpeechModel.SMALL)
        assertEquals("SMALL", request.workSpec.input.getString(ModelDownloadWorker.KEY_MODEL))
    }
}
