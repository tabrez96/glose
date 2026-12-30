package app.glose.tile

import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.SystemClock
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.glose.R
import app.glose.domain.recording.RecordingState
import app.glose.domain.recording.TileModel
import app.glose.domain.recording.tileModel
import app.glose.recording.RecordLauncherActivity
import app.glose.recording.RecordingService
import app.glose.recording.RecordingSession
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class GloseTileService : TileService() {
    @Inject lateinit var session: RecordingSession

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var listenJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        listenJob?.cancel()
        listenJob =
            scope.launch {
                session.state.collectLatest { state ->
                    while (true) {
                        show(tileModel(state, SystemClock.elapsedRealtime()))
                        if (state !is RecordingState.Active || state.paused) break
                        delay(1_000)
                    }
                }
            }
    }

    override fun onStopListening() {
        listenJob?.cancel()
        listenJob = null
        super.onStopListening()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        if (session.state.value is RecordingState.Active) {
            startService(RecordingService.intent(this, RecordingService.ACTION_STOP))
        } else if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(RecordLauncherActivity.pendingIntent(this))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(Intent(this, RecordLauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun show(model: TileModel) {
        val tile = qsTile ?: return
        tile.label = getString(R.string.app_name)
        tile.state = if (model.active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(this, if (model.active) R.drawable.ic_tile_stop else R.drawable.ic_tile_record)
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = model.subtitle
        tile.updateTile()
    }
}
