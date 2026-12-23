package app.glose.ui.transcript

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle

const val COPIED_MESSAGE = "Copied. Paste it into your AI app."

/** Puts [text] on the clipboard; on API 33+ marked sensitive so the system hides it in its preview. */
fun copyRequest(
    context: Context,
    text: String,
) {
    val clip = ClipData.newPlainText("Request for AI", text)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

fun shareRequestIntent(text: String): Intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
