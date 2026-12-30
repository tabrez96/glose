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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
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

        fun hasWidgets(): Boolean = WidgetSize.entries.any { ids(it.provider).isNotEmpty() } || nothingIds().isNotEmpty()

        /** Starts pushing changes to the widgets; calling it again does nothing. */
        @Synchronized
        fun start(scope: CoroutineScope = appScope) {
            if (job?.isActive == true) return
            job =
                scope.launch {
                    models().collectLatest { model ->
                        push(model)
                        if (model is WidgetModel.Recording) {
                            // Cancelled by collectLatest when the next model (paused, idle) arrives.
                            while (true) {
                                val elapsed = elapsedClock.nowMs() - model.chronometerBaseMs
                                delay(1_000 - elapsed.mod(1_000L))
                                pushNothing(model)
                            }
                        }
                    }
                }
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
                val ids = ids(size.provider)
                if (ids.isNotEmpty()) manager.updateAppWidget(ids, widgetViews(context, model, size))
            }
            pushNothing(model)
            shownState.value = model
        }

        private fun pushNothing(model: WidgetModel) {
            val ids = nothingIds()
            if (ids.isEmpty()) return
            AppWidgetManager.getInstance(context).updateAppWidget(ids, nothingWidgetViews(context, model, elapsedClock.nowMs()))
        }

        private fun nothingIds(): IntArray = ids(NothingWidget::class.java)

        private fun ids(provider: Class<*>): IntArray =
            AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, provider))
    }
