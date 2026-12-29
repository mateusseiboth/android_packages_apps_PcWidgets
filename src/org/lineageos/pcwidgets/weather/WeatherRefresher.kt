package org.lineageos.pcwidgets.weather

import android.appwidget.AppWidgetManager
import android.content.Context

/**
 * One weather widget: follows the PC's location when the place is "here", downloads the forecast again once it is about
 * an hour old (only with the screen on) and draws the last forecast it has.
 */
object WeatherRefresher {
    private const val MAX_AGE_MILLIS = 55 * 60_000L

    fun refresh(context: Context, manager: AppWidgetManager, widgetId: Int, canDownload: Boolean, isForced: Boolean) {
        val store = PlaceStore(context)
        val place = store.read(widgetId)?.let { followLocation(context, store, widgetId, it) }
        val cached = store.readForecast(widgetId)
        val isOld = cached == null || System.currentTimeMillis() - cached.timeMillis > MAX_AGE_MILLIS
        val locale = context.resources.configuration.locales[0]
        val fresh = place?.takeIf { canDownload && (isForced || isOld) }?.let { WeatherClient.fetchForecast(it, locale) }
        fresh?.let { store.saveForecast(widgetId, it, System.currentTimeMillis()) }
        val report = (fresh ?: cached?.json)?.let(WeatherClient::parseForecast)
        manager.updateAppWidget(widgetId, WeatherRenderer.render(context, widgetId, place, report))
    }

    private fun followLocation(context: Context, store: PlaceStore, widgetId: Int, place: Place): Place {
        if (!place.isHere) return place
        val location = SystemLocation.readLast(context) ?: return place
        val moved = place.copy(latitude = location.latitude, longitude = location.longitude)
        store.save(widgetId, moved)
        return moved
    }
}
