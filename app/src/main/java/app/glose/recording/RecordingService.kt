package app.glose.recording

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import app.glose.data.ModeRepository
import app.glose.data.SettingsRepository
import app.glose.domain.recording.PauseReason
import app.glose.domain.recording.RecordingState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RecordingService : Service() {
    @Inject lateinit var session: RecordingSession

    @Inject lateinit var modes: ModeRepository

    @Inject lateinit var settings: SettingsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var startJob: Job? = null
    private lateinit var callMonitor: CallMonitor
    private val notificationManager by lazy { getSystemService(NotificationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureRecordingChannel(this)
        callMonitor =
            CallMonitor(AudioManagerModes(this), Build.VERSION.SDK_INT, scope) {
                scope.launch { session.pause(PauseReason.CALL) }
            }
        scope.launch {
            session.state
                .map { it is RecordingState.Active }
                .distinctUntilChanged()
                .collect { active -> if (active) callMonitor.start() else callMonitor.stop() }
        }
        scope.launch {
            session.state.collectLatest { state ->
                if (state !is RecordingState.Active) return@collectLatest
                while (true) {
                    val elapsed = state.elapsedMs(SystemClock.elapsedRealtime())
                    notificationManager.notify(RECORDING_NOTIFICATION_ID, buildRecordingNotification(this@RecordingService, state, elapsed))
                    if (state.paused) break
                    delay(1_000)
                }
            }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_START -> {
                // A duplicate start must not replace the notification or stop the running recording.
                if (session.state.value is RecordingState.Active || startJob?.isActive == true) return START_NOT_STICKY
                try {
                    val placeholder = RecordingState.Active(0, "", 0, SystemClock.elapsedRealtime())
                    goForeground(buildRecordingNotification(this, placeholder, 0))
                } catch (e: Exception) {
                    // SecurityException without RECORD_AUDIO (Android 14+), or a foreground start that isn't allowed.
                    stopSelf()
                    return START_NOT_STICKY
                }
                startJob =
                    scope.launch {
                        try {
                            val mode = modes.getDefault()
                            val vocabulary = settings.settings.first().globalVocabulary
                            if (!session.start(mode.id, mode.name, vocabulary)) stopSelfAndRemove()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // Loading the mode or settings failed: nothing is recording, so don't crash the app.
                            stopSelfAndRemove()
                        }
                    }
            }

            ACTION_PAUSE -> {
                scope.launch {
                    startJob?.join()
                    session.pause()
                }
            }

            ACTION_RESUME -> {
                scope.launch { session.resume() }
            }

            ACTION_STOP -> {
                scope.launch {
                    startJob?.join()
                    session.stop()
                    stopSelfAndRemove()
                }
            }

            else -> {
                if (session.state.value is RecordingState.Idle) stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        callMonitor.stop()
        scope.cancel()
        super.onDestroy()
    }

    private fun goForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(RECORDING_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(RECORDING_NOTIFICATION_ID, notification)
        }
    }

    private fun stopSelfAndRemove() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ACTION_START = "app.glose.recording.START"
        const val ACTION_PAUSE = "app.glose.recording.PAUSE"
        const val ACTION_RESUME = "app.glose.recording.RESUME"
        const val ACTION_STOP = "app.glose.recording.STOP"

        fun intent(
            context: Context,
            action: String,
        ): Intent = Intent(context, RecordingService::class.java).setAction(action)

        /** Starts recording; returns false without starting when the microphone permission is missing. */
        fun start(context: Context): Boolean {
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return false
            context.startForegroundService(intent(context, ACTION_START))
            return true
        }
    }
}
