package app.glose.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import app.glose.data.RecordingRepository
import app.glose.domain.recording.WidgetModel
import app.glose.domain.recording.widgetModel
import app.glose.recording.ElapsedClock
import app.glose.recording.RecordingSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Pushes the recording state and the last recording to every placed widget. */
@Singleton
class WidgetUpdater
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val session: RecordingSession,
        private val recordings: RecordingRepository,
        private val elapsedClock: ElapsedClock,
    ) {
        private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private var job: Job? = null
        private val shownState = MutableStateFlow<WidgetModel?>(null)

        /** The model last pushed to the widgets. */
        internal val shown: StateFlow<WidgetModel?> = shownState.asStateFlow()

        fun hasWidgets(): Boolean = WidgetSize.entries.any { ids(it).isNotEmpty() }

        /** Starts pushing changes to the widgets; calling it again does nothing. */
        @Synchronized
        fun start(scope: CoroutineScope = appScope) {
            if (job?.isActive == true) return
            job = scope.launch { models().collect { push(it) } }
        }

        /** Pushes the current model again, e.g. to a widget that was just placed. */
        fun refresh() {
            shown.value?.let { push(it) }
        }

        private fun models(): Flow<WidgetModel> =
            combine(session.state, recordings.observeRecordings().map { it.firstOrNull() }) { state, last ->
                widgetModel(state, last, elapsedClock.nowMs(), ZoneId.systemDefault(), Locale.getDefault())
            }.distinctUntilChanged()

        private fun push(model: WidgetModel) {
            val manager = AppWidgetManager.getInstance(context)
            for (size in WidgetSize.entries) {
                val ids = ids(size)
                if (ids.isNotEmpty()) manager.updateAppWidget(ids, widgetViews(context, model, size))
            }
            shownState.value = model
        }

        private fun ids(size: WidgetSize): IntArray =
            AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, size.provider))
    }
