package org.lineageos.pcwidgets.calendar

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import org.lineageos.pcwidgets.WidgetsUpdater

/** The agenda widget. Also redrawn when an event changes, and when the clock, time zone or language change. */
class CalendarWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action.orEmpty() !in REFRESH_ACTIONS) return
        WidgetsUpdater.refreshAsync(context, goAsync())
    }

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

    override fun onDisabled(context: Context) {
        WidgetsUpdater.refreshAsync(context, goAsync())
    }

    private companion object {
        val REFRESH_ACTIONS = setOf(
            Intent.ACTION_PROVIDER_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
        )
    }
}
