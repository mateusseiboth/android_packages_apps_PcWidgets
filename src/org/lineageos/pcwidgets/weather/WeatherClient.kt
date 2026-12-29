package org.lineageos.pcwidgets.weather

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class DayForecast(val date: LocalDate, val code: Int, val max: Double, val min: Double)

/** The weather now and by day, today first, in the unit the request asked for. */
data class WeatherReport(val temperature: Double, val code: Int, val isDay: Boolean, val days: List<DayForecast>)

/**
 * Open-Meteo (https://open-meteo.com): free, with no account or key. Only the place's coordinates, rounded to about a
 * kilometer, and the city typed in the search leave the PC.
 */
object WeatherClient {
    private const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
    private const val SEARCH_URL = "https://geocoding-api.open-meteo.com/v1/search"
    private const val TIMEOUT_MILLIS = 10_000
    private const val SEARCH_RESULTS = 8
    private const val FORECAST_DAYS = 4
    private const val USER_AGENT = "LineageOS-PC-Widgets"

    /** Where people read temperatures in Fahrenheit. */
    private val FAHRENHEIT_COUNTRIES = setOf("US", "LR", "MM", "BS", "BZ", "KY", "PW")
    private val UNIT_BY_FAHRENHEIT = mapOf(true to "fahrenheit", false to "celsius")

    /** The forecast as Open-Meteo sent it, or null when it could not be downloaded. */
    fun fetchForecast(place: Place, locale: Locale): String? {
        val unit = UNIT_BY_FAHRENHEIT.getValue(locale.country in FAHRENHEIT_COUNTRIES)
        val url = FORECAST_URL +
            "?latitude=${formatCoordinate(place.latitude)}&longitude=${formatCoordinate(place.longitude)}" +
            "&current=temperature_2m,weather_code,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=$FORECAST_DAYS&temperature_unit=$unit"
        return download(url)?.takeIf { parseForecast(it) != null }
    }

    fun parseForecast(json: String): WeatherReport? = runCatching {
        val root = JSONObject(json)
        val current = root.getJSONObject("current")
        val daily = root.getJSONObject("daily")
        WeatherReport(
            current.getDouble("temperature_2m"),
            current.getInt("weather_code"),
            current.optInt("is_day", 1) == 1,
            parseDays(daily),
        )
    }.getOrNull()

    /** Cities matching [query] in the person's language; empty when none matches, null when offline. */
    fun searchCities(query: String, locale: Locale): List<Place>? {
        val url = "$SEARCH_URL?name=${URLEncoder.encode(query, "UTF-8")}&count=$SEARCH_RESULTS" +
            "&language=${locale.language}&format=json"
        val json = download(url) ?: return null
        return runCatching { parsePlaces(json) }.getOrNull()
    }

    private fun parseDays(daily: JSONObject): List<DayForecast> {
        val dates = daily.getJSONArray("time")
        val codes = daily.getJSONArray("weather_code")
        val highs = daily.getJSONArray("temperature_2m_max")
        val lows = daily.getJSONArray("temperature_2m_min")
        return (0 until dates.length()).map {
            DayForecast(LocalDate.parse(dates.getString(it)), codes.getInt(it), highs.getDouble(it), lows.getDouble(it))
        }
    }

    private fun parsePlaces(json: String): List<Place> {
        val results: JSONArray = JSONObject(json).optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).map { results.getJSONObject(it) }.map { city ->
            Place(
                name = city.getString("name"),
                latitude = city.getDouble("latitude"),
                longitude = city.getDouble("longitude"),
                isHere = false,
                region = listOf(city.optString("admin1"), city.optString("country")).filter { it.isNotBlank() }.joinToString(", "),
            )
        }
    }

    /** Two decimals: about a kilometer, enough for the weather. */
    private fun formatCoordinate(value: Double): String = String.format(Locale.ROOT, "%.2f", value)

    private fun download(url: String): String? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.inputStream.bufferedReader().use { it.readText() }.takeIf { connection.responseCode == HttpURLConnection.HTTP_OK }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}
