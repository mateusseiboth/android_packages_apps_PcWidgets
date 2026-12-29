package org.lineageos.pcwidgets.weather

import org.lineageos.pcwidgets.R

/** The sky, from the WMO weather code Open-Meteo reports, with its name and its day and night icons. */
enum class WeatherCondition(val label: Int, val dayIcon: Int, val nightIcon: Int = dayIcon) {
    CLEAR(R.string.weather_clear, R.drawable.ic_weather_clear_day, R.drawable.ic_weather_clear_night),
    MAINLY_CLEAR(R.string.weather_mainly_clear, R.drawable.ic_weather_partly_day, R.drawable.ic_weather_partly_night),
    PARTLY_CLOUDY(R.string.weather_partly_cloudy, R.drawable.ic_weather_partly_day, R.drawable.ic_weather_partly_night),
    OVERCAST(R.string.weather_overcast, R.drawable.ic_weather_cloudy),
    FOG(R.string.weather_fog, R.drawable.ic_weather_fog),
    DRIZZLE(R.string.weather_drizzle, R.drawable.ic_weather_rain),
    FREEZING_DRIZZLE(R.string.weather_freezing_drizzle, R.drawable.ic_weather_rain),
    RAIN(R.string.weather_rain, R.drawable.ic_weather_rain),
    FREEZING_RAIN(R.string.weather_freezing_rain, R.drawable.ic_weather_rain),
    SNOW(R.string.weather_snow, R.drawable.ic_weather_snow),
    SHOWERS(R.string.weather_showers, R.drawable.ic_weather_rain),
    SNOW_SHOWERS(R.string.weather_snow_showers, R.drawable.ic_weather_snow),
    THUNDERSTORM(R.string.weather_thunderstorm, R.drawable.ic_weather_storm),
    HAIL(R.string.weather_hail, R.drawable.ic_weather_storm);

    fun iconFor(isDay: Boolean): Int = nightIcon.takeUnless { isDay } ?: dayIcon

    companion object {
        // https://open-meteo.com/en/docs, "WMO Weather interpretation codes".
        private val BY_CODE: Map<Int, WeatherCondition> = mapOf(
            0 to CLEAR,
            1 to MAINLY_CLEAR,
            2 to PARTLY_CLOUDY,
            3 to OVERCAST,
            45 to FOG,
            48 to FOG,
            51 to DRIZZLE,
            53 to DRIZZLE,
            55 to DRIZZLE,
            56 to FREEZING_DRIZZLE,
            57 to FREEZING_DRIZZLE,
            61 to RAIN,
            63 to RAIN,
            65 to RAIN,
            66 to FREEZING_RAIN,
            67 to FREEZING_RAIN,
            71 to SNOW,
            73 to SNOW,
            75 to SNOW,
            77 to SNOW,
            80 to SHOWERS,
            81 to SHOWERS,
            82 to SHOWERS,
            85 to SNOW_SHOWERS,
            86 to SNOW_SHOWERS,
            95 to THUNDERSTORM,
            96 to HAIL,
            99 to HAIL,
        )

        fun fromCode(code: Int): WeatherCondition? = BY_CODE[code]
    }
}
