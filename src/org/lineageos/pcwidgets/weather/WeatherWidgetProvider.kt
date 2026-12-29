package org.lineageos.pcwidgets.weather

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import org.lineageos.pcwidgets.WidgetsUpdater

/** The weather widget. Nothing goes online until the person picks a place in [WeatherSetupActivity]. */
class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetsUpdater.refreshAsync(context, goAsync())
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WidgetsUpdater.refreshAsync(context, goAsync())
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val store = PlaceStore(context)
        appWidgetIds.forEach(store::delete)
    }

    override fun onDisabled(context: Context) {
        WidgetsUpdater.refreshAsync(context, goAsync())
    }
}
