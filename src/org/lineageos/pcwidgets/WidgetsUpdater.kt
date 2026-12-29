package org.lineageos.pcwidgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.os.PowerManager
import android.util.Log
import java.util.concurrent.Executors
import org.lineageos.pcwidgets.calendar.CalendarRenderer
import org.lineageos.pcwidgets.calendar.CalendarWidgetProvider
import org.lineageos.pcwidgets.weather.WeatherRefresher
import org.lineageos.pcwidgets.weather.WeatherWidgetProvider

/**
 * Redraws the weather and agenda widgets on one background thread. With no widget left it stops the timer; with the
 * screen off the weather is drawn from what was downloaded before, without going online.
 */
object WidgetsUpdater {
    private const val TAG = "PcWidgets"
    private val executor = Executors.newSingleThreadExecutor()

    /** [forcedWeatherId] downloads that weather widget's forecast now: its place was just picked. */
    fun refreshAsync(
        context: Context,
        pending: BroadcastReceiver.PendingResult?,
        forcedWeatherId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
    ) {
        val appContext = context.applicationContext
        executor.execute {
            try {
                refresh(appContext, forcedWeatherId)
            } catch (e: RuntimeException) {
                Log.w(TAG, "Could not update the widgets", e)
            } finally {
                pending?.finish()
            }
        }
    }

    private fun refresh(context: Context, forcedWeatherId: Int) {
        val manager = AppWidgetManager.getInstance(context)
        val weatherIds = manager.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
        val calendarIds = manager.getAppWidgetIds(ComponentName(context, CalendarWidgetProvider::class.java))
        if (weatherIds.isEmpty() && calendarIds.isEmpty()) {
            WidgetTicker.cancel(context)
            return
        }
        WidgetTicker.scheduleNext(context)
        val isScreenOn = context.getSystemService(PowerManager::class.java)?.isInteractive ?: true
        weatherIds.forEach { WeatherRefresher.refresh(context, manager, it, isScreenOn, it == forcedWeatherId) }
        if (calendarIds.isEmpty()) return
        val agenda = CalendarRenderer.render(context)
        calendarIds.forEach { manager.updateAppWidget(it, agenda) }
    }
}
