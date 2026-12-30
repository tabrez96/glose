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
    private var endJob: Job? = null
    private var consentReminder = false
    private var waitingStarts = 0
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
                    notificationManager.notify(
                        RECORDING_NOTIFICATION_ID,
                        buildRecordingNotification(this@RecordingService, state, elapsed, consentReminder),
                    )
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
                val fromShortcut = intent.getBooleanExtra(EXTRA_FROM_SHORTCUT, false)
                val ending = endJob
                if (ending?.isActive == true) {
                    // A stop or discard is still finishing: begin once it is done instead of dropping this start.
                    waitingStarts++
                    scope.launch {
                        try {
                            ending.join()
                        } finally {
                            waitingStarts--
                        }
                        begin(fromShortcut, startId)
                    }
                } else {
                    begin(fromShortcut, startId)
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
                endJob =
                    scope.launch {
                        startJob?.join()
                        session.stop()
                        stopSelfAndRemove(startId)
                    }
            }

            ACTION_DISCARD -> {
                endJob =
                    scope.launch {
                        startJob?.join()
                        session.discard(intent.getLongExtra(EXTRA_RECORDING_ID, -1L))
                        // A stale request leaves the current recording running, so its service stays up.
                        if (session.state.value is RecordingState.Idle) stopSelfAndRemove(startId)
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

    private fun begin(
        fromShortcut: Boolean,
        startId: Int,
    ) {
        // A duplicate start must not replace the notification or stop the running recording.
        if (session.state.value is RecordingState.Active || startJob?.isActive == true) return
        consentReminder = false
        try {
            val placeholder = RecordingState.Active(0, "", 0, SystemClock.elapsedRealtime())
            goForeground(buildRecordingNotification(this, placeholder, 0))
        } catch (e: Exception) {
            // SecurityException without RECORD_AUDIO (Android 14+), or a foreground start that isn't allowed.
            stopSelf(startId)
            return
        }
        startJob =
            scope.launch {
                try {
                    val mode = modes.getDefault()
                    val current = settings.settings.first()
                    consentReminder = fromShortcut && current.consentReminder
                    if (!session.start(mode.id, mode.name, current.globalVocabulary)) stopSelfAndRemove(startId)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Loading the mode or settings failed: nothing is recording, so don't crash the app.
                    stopSelfAndRemove(startId)
                }
            }
    }

    /**
     * While a start is queued behind a stop, only the latest command may stop the service, so the queued start isn't cancelled
     * with it. Otherwise stop outright: an ignored command must not keep an idle service alive.
     */
    private fun stopSelfAndRemove(startId: Int) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (waitingStarts > 0) stopSelf(startId) else stopSelf()
    }

    companion object {
        const val ACTION_START = "app.glose.recording.START"
        const val ACTION_PAUSE = "app.glose.recording.PAUSE"
        const val ACTION_RESUME = "app.glose.recording.RESUME"
        const val ACTION_STOP = "app.glose.recording.STOP"
        const val ACTION_DISCARD = "app.glose.recording.DISCARD"
        const val EXTRA_FROM_SHORTCUT = "app.glose.recording.FROM_SHORTCUT"
        const val EXTRA_RECORDING_ID = "app.glose.recording.RECORDING_ID"

        fun intent(
            context: Context,
            action: String,
        ): Intent = Intent(context, RecordingService::class.java).setAction(action)

        /** Starts recording; returns false without starting when the microphone permission is missing. */
        fun start(
            context: Context,
            fromShortcut: Boolean = false,
        ): Boolean {
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return false
            context.startForegroundService(intent(context, ACTION_START).putExtra(EXTRA_FROM_SHORTCUT, fromShortcut))
            return true
        }
    }
}
