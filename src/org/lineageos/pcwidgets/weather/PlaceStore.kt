package org.lineageos.pcwidgets.weather

import android.content.Context

/** Where a weather widget looks. [isHere] follows the PC's location; otherwise it is a city the person picked. */
data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val isHere: Boolean,
    val region: String = "",
)

/** The last forecast downloaded for a widget, as Open-Meteo sent it, and when. */
data class CachedForecast(val json: String, val timeMillis: Long)

/** Each weather widget's place and last forecast, by widget id. */
class PlaceStore(context: Context) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun read(widgetId: Int): Place? {
        val latitude = prefs.getString(key(LATITUDE, widgetId), null)?.toDoubleOrNull() ?: return null
        val longitude = prefs.getString(key(LONGITUDE, widgetId), null)?.toDoubleOrNull() ?: return null
        return Place(
            prefs.getString(key(NAME, widgetId), null).orEmpty(),
            latitude,
            longitude,
            prefs.getBoolean(key(HERE, widgetId), false),
        )
    }

    fun save(widgetId: Int, place: Place) {
        prefs.edit()
            .putString(key(NAME, widgetId), place.name)
            .putString(key(LATITUDE, widgetId), place.latitude.toString())
            .putString(key(LONGITUDE, widgetId), place.longitude.toString())
            .putBoolean(key(HERE, widgetId), place.isHere)
            .apply()
    }

    fun readForecast(widgetId: Int): CachedForecast? {
        val json = prefs.getString(key(FORECAST, widgetId), null) ?: return null
        return CachedForecast(json, prefs.getLong(key(FORECAST_TIME, widgetId), 0L))
    }

    fun saveForecast(widgetId: Int, json: String, timeMillis: Long) {
        prefs.edit().putString(key(FORECAST, widgetId), json).putLong(key(FORECAST_TIME, widgetId), timeMillis).apply()
    }

    fun deleteForecast(widgetId: Int) {
        prefs.edit().remove(key(FORECAST, widgetId)).remove(key(FORECAST_TIME, widgetId)).apply()
    }

    fun delete(widgetId: Int) {
        val editor = prefs.edit()
        ALL_KEYS.forEach { editor.remove(key(it, widgetId)) }
        editor.apply()
    }

    private fun key(name: String, widgetId: Int) = "${name}_$widgetId"

    private companion object {
        const val FILE = "weather"
        const val NAME = "name"
        const val LATITUDE = "latitude"
        const val LONGITUDE = "longitude"
        const val HERE = "here"
        const val FORECAST = "forecast"
        const val FORECAST_TIME = "forecast_time"
        val ALL_KEYS = listOf(NAME, LATITUDE, LONGITUDE, HERE, FORECAST, FORECAST_TIME)
    }
}
