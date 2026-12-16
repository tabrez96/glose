package app.glose.domain.onboarding

import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelProgressTextTest {
    private val mib = 1024L * 1024L

    @Test
    fun downloadingShowsMibOfTotal() {
        val p = modelProgressText(SpeechModel.BASE, ModelStatus.Downloading(61 * mib, 142 * mib))
        assertEquals("Downloading Base…", p.title)
        assertEquals("61 of 142 MB", p.amount)
        assertEquals(0.43f, p.fraction!!, 0.01f)
        assertEquals(WIFI_DETAIL, p.detail)
        assertFalse(p.canRetry)
    }

    @Test
    fun unknownTotalFallsBackToModelSize() {
        val p = modelProgressText(SpeechModel.SMALL, ModelStatus.Downloading(10 * mib, 0))
        assertEquals("10 of 466 MB", p.amount)
    }

    @Test
    fun waitingAndNotDownloaded() {
        for (status in listOf(ModelStatus.Waiting, ModelStatus.NotDownloaded)) {
            val p = modelProgressText(SpeechModel.BASE, status)
            assertEquals("Waiting to download Base…", p.title)
            assertNull(p.amount)
            assertEquals(0f, p.fraction)
            assertFalse(p.canRetry)
        }
    }

    @Test
    fun failedOffersRetry() {
        val p = modelProgressText(SpeechModel.BASE, ModelStatus.Failed)
        assertEquals("Download stopped. Try again", p.title)
        assertTrue(p.canRetry)
        assertNull(p.fraction)
    }

    @Test
    fun ready() {
        val p = modelProgressText(SpeechModel.SMALL, ModelStatus.Ready)
        assertEquals("Small is ready", p.title)
        assertEquals("466 MB", p.amount)
        assertEquals(1f, p.fraction)
    }
}
