package app.glose.recording

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The phone's audio mode, behind an interface so tests can fake it. */
interface AudioModes {
    val mode: Int

    /** API 31+ only. */
    fun addListener(listener: (Int) -> Unit)

    fun removeListener(listener: (Int) -> Unit)
}

class AudioManagerModes(
    private val context: Context,
) : AudioModes {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val registered = mutableMapOf<(Int) -> Unit, AudioManager.OnModeChangedListener>()

    override val mode: Int get() = audioManager.mode

    @RequiresApi(31)
    override fun addListener(listener: (Int) -> Unit) {
        val platform = AudioManager.OnModeChangedListener { listener(it) }
        registered[listener] = platform
        audioManager.addOnModeChangedListener(context.mainExecutor, platform)
    }

    @RequiresApi(31)
    override fun removeListener(listener: (Int) -> Unit) {
        registered.remove(listener)?.let { audioManager.removeOnModeChangedListener(it) }
    }
}

/** Calls [onCallStarted] when the audio mode switches into a call. No phone permission needed. */
class CallMonitor(
    private val modes: AudioModes,
    private val sdkInt: Int,
    private val scope: CoroutineScope,
    private val onCallStarted: () -> Unit,
) {
    private var inCall = false
    private var pollJob: Job? = null
    private val listener: (Int) -> Unit = { onMode(it) }
    private var running = false

    @SuppressLint("NewApi")
    fun start() {
        if (running) return
        running = true
        inCall = isCallMode(modes.mode)
        if (sdkInt >= 31) {
            modes.addListener(listener)
        } else {
            pollJob =
                scope.launch {
                    while (true) {
                        delay(POLL_MS)
                        onMode(modes.mode)
                    }
                }
        }
    }

    @SuppressLint("NewApi")
    fun stop() {
        if (!running) return
        running = false
        if (sdkInt >= 31) modes.removeListener(listener)
        pollJob?.cancel()
        pollJob = null
    }

    private fun onMode(mode: Int) {
        val nowInCall = isCallMode(mode)
        if (nowInCall && !inCall) onCallStarted()
        inCall = nowInCall
    }

    companion object {
        const val POLL_MS = 1_000L

        fun isCallMode(mode: Int) = mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }
}
