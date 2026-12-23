package app.glose.ui.transcript

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class RequestSharingTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val text = "Line one\n{{context}} line two"
    private val clipboard get() = context.getSystemService(ClipboardManager::class.java)

    @Test
    fun copyPutsExactTextOnClipboard() {
        copyRequest(context, text)
        val clip = clipboard.primaryClip!!.getItemAt(0)
        assertEquals(text, clip.text.toString())
    }

    @Test
    @Config(sdk = [33])
    fun copyMarksSensitiveOnApi33() {
        copyRequest(context, text)
        assertTrue(clipboard.primaryClipDescription!!.extras!!.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE))
    }

    @Test
    @Config(sdk = [32])
    fun copyWorksBelowApi33() {
        copyRequest(context, text)
        val clip = clipboard.primaryClip!!.getItemAt(0)
        assertEquals(text, clip.text.toString())
        assertFalse(clipboard.primaryClipDescription!!.extras?.containsKey(ClipDescription.EXTRA_IS_SENSITIVE) ?: false)
    }

    @Test
    fun shareIntentCarriesExactText() {
        val intent = shareRequestIntent(text)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals(text, intent.getStringExtra(Intent.EXTRA_TEXT))
    }
}
