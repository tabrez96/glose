package app.glose.domain.settings

import app.glose.domain.model.BuiltInMode
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsRowsTest {
    private val mib = 1024L * 1024L

    @Test
    fun modeSubtitles() {
        assertEquals("Key terms, simple explanations, what to learn next", modeSubtitle(BuiltInMode.LEARN))
        assertEquals("Decisions, actions, owners, open questions", modeSubtitle(BuiltInMode.MEETING))
        assertEquals("Your own mode", modeSubtitle(null))
    }

    @Test
    fun vocabularySubtitleEmpty() {
        assertEquals("Used for every recording. None yet", vocabularySubtitle(" , \n"))
    }

    @Test
    fun vocabularySubtitleListsTerms() {
        assertEquals(
            "Used for every recording: LTV, Kubernetes, physio",
            vocabularySubtitle("LTV, Kubernetes,\nphysio"),
        )
    }

    @Test
    fun readyHasNoBar() {
        val row = speechModelRow(SpeechModel.BASE, ModelStatus.Ready, null, null)
        assertEquals("Base · 142 MB · downloaded", row.subtitle)
        assertNull(row.fraction)
    }

    @Test
    fun pendingDownloadingShowsBoth() {
        val row =
            speechModelRow(
                SpeechModel.BASE,
                ModelStatus.Ready,
                SpeechModel.SMALL,
                ModelStatus.Downloading(61 * mib, 466 * mib),
            )
        assertEquals("Base in use · downloading Small, 61 of 466 MB", row.subtitle)
        assertEquals(0.13f, row.fraction!!, 0.01f)
    }

    @Test
    fun pendingWithoutTotalUsesNominalSize() {
        val row = speechModelRow(SpeechModel.BASE, ModelStatus.Ready, SpeechModel.SMALL, ModelStatus.Downloading(0, 0))
        assertEquals("Base in use · downloading Small, 0 of 466 MB", row.subtitle)
    }

    @Test
    fun pendingWaitingFailedReady() {
        val waits = speechModelRow(SpeechModel.BASE, ModelStatus.Ready, SpeechModel.SMALL, null)
        assertEquals("Base in use · Small waits for Wi-Fi", waits.subtitle)
        assertEquals(0f, waits.fraction)
        val failed = speechModelRow(SpeechModel.BASE, ModelStatus.Ready, SpeechModel.SMALL, ModelStatus.Failed)
        assertEquals("Base in use · Small download stopped", failed.subtitle)
        assertNull(failed.fraction)
        val ready = speechModelRow(SpeechModel.BASE, ModelStatus.Ready, SpeechModel.SMALL, ModelStatus.Ready)
        assertEquals("Small · 466 MB · downloaded", ready.subtitle)
    }

    @Test
    fun noPendingOtherStatuses() {
        val none = speechModelRow(SpeechModel.BASE, ModelStatus.NotDownloaded, null, null)
        assertEquals("Base · not downloaded", none.subtitle)
        assertNull(none.fraction)
        val downloading = speechModelRow(SpeechModel.SMALL, ModelStatus.Downloading(233 * mib, 466 * mib), null, null)
        assertEquals("Small · downloading, 233 of 466 MB", downloading.subtitle)
        assertEquals(0.5f, downloading.fraction)
        assertEquals("Small · waits for Wi-Fi", speechModelRow(SpeechModel.SMALL, ModelStatus.Waiting, null, null).subtitle)
        assertEquals("Small · download stopped", speechModelRow(SpeechModel.SMALL, ModelStatus.Failed, null, null).subtitle)
    }
}
