package app.glose.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class RecordWidget4x1 : AppWidgetProvider() {
    @Inject lateinit var updater: WidgetUpdater

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updater.start()
        updater.refresh()
    }
}

@AndroidEntryPoint
class RecordWidget2x2 : AppWidgetProvider() {
    @Inject lateinit var updater: WidgetUpdater

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updater.start()
        updater.refresh()
    }
}

@AndroidEntryPoint
class NothingWidget : AppWidgetProvider() {
    @Inject lateinit var updater: WidgetUpdater

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updater.start()
        updater.refresh()
    }
}
