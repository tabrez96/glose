package app.glose

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import app.glose.data.ai.AiAnswerRepository
import app.glose.widget.WidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class GloseApplication :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var widgetUpdater: WidgetUpdater

    @Inject lateinit var aiAnswers: AiAnswerRepository

    override fun onCreate() {
        super.onCreate()
        // Widgets placed before this process started need the current state; with none placed, nothing runs.
        if (widgetUpdater.hasWidgets()) widgetUpdater.start()
        CoroutineScope(Dispatchers.IO).launch { aiAnswers.failInterrupted() }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
