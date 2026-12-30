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
    fun speakerModelRequestUsesTheSameConstraints() {
        val speech = ModelDownloadWorker.request(SpeechModel.BASE)
        val speaker = ModelDownloadWorker.speakerModelRequest()
        assertEquals("SPEAKER", speaker.workSpec.input.getString(ModelDownloadWorker.KEY_MODEL))
        assertEquals(speech.workSpec.constraints, speaker.workSpec.constraints)
        val anyNetwork = ModelDownloadWorker.speakerModelRequest(wifiOnly = false)
        assertEquals(NetworkType.CONNECTED, anyNetwork.workSpec.constraints.requiredNetworkType)
    }

    @Test
    fun carriesModelName() {
        val request = ModelDownloadWorker.request(SpeechModel.SMALL)
        assertEquals("SMALL", request.workSpec.input.getString(ModelDownloadWorker.KEY_MODEL))
    }
}
