package org.lineageos.pcwidgets.weather

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import java.time.format.TextStyle
import kotlin.math.roundToInt
import org.lineageos.pcwidgets.R

/**
 * The weather widget in two sizes: from [FULL_HEIGHT_DP] up with today's range and the next three days, below it only
 * the place, the temperature and the sky. Without a place it asks for one; a click always opens the place picker.
 */
object WeatherRenderer {
    private const val MIN_DP = 40f
    private const val FULL_HEIGHT_DP = 100f
    private val DAY_IDS = intArrayOf(R.id.day_0, R.id.day_1, R.id.day_2)
    private val DAY_ICON_IDS = intArrayOf(R.id.day_icon_0, R.id.day_icon_1, R.id.day_icon_2)
    private val DAY_RANGE_IDS = intArrayOf(R.id.day_range_0, R.id.day_range_1, R.id.day_range_2)

    fun render(context: Context, widgetId: Int, place: Place?, report: WeatherReport?): RemoteViews {
        val full = buildViews(context, widgetId, place, report)
        val compact = buildViews(context, widgetId, place, report)
        compact.setViewVisibility(R.id.forecast, View.GONE)
        compact.setViewVisibility(R.id.detail_extra, View.GONE)
        return RemoteViews(mapOf(SizeF(MIN_DP, MIN_DP) to compact, SizeF(MIN_DP, FULL_HEIGHT_DP) to full))
    }

    private fun buildViews(context: Context, widgetId: Int, place: Place?, report: WeatherReport?) =
        RemoteViews(context.packageName, R.layout.widget_weather).apply {
            setOnClickPendingIntent(android.R.id.background, buildSetupIntent(context, widgetId))
            fill(context, place, report)
        }

    /** The layout already says "Tap to choose a place" for a widget with no place yet. */
    private fun RemoteViews.fill(context: Context, place: Place?, report: WeatherReport?) {
        place ?: return
        setTextViewText(R.id.title, place.name.ifBlank { context.getString(R.string.weather_your_location) })
        report ?: return setTextViewText(R.id.detail, context.getString(R.string.weather_unavailable))
        fillReport(context, report)
    }

    private fun RemoteViews.fillReport(context: Context, report: WeatherReport) {
        setTextViewText(R.id.value, formatDegrees(context, report.temperature))
        val condition = WeatherCondition.fromCode(report.code)
        setTextViewText(R.id.detail, condition?.let { context.getString(it.label) }.orEmpty())
        condition?.let {
            setImageViewResource(R.id.icon, it.iconFor(report.isDay))
            setViewVisibility(R.id.icon, View.VISIBLE)
        }
        report.days.firstOrNull()?.let {
            setTextViewText(R.id.detail_extra, context.getString(R.string.weather_range, formatDegrees(context, it.max), formatDegrees(context, it.min)))
            setViewVisibility(R.id.detail_extra, View.VISIBLE)
        }
        fillNextDays(context, report.days.drop(1).take(DAY_IDS.size))
    }

    private fun RemoteViews.fillNextDays(context: Context, days: List<DayForecast>) {
        if (days.isEmpty()) return
        val locale = context.resources.configuration.locales[0]
        setViewVisibility(R.id.forecast, View.VISIBLE)
        days.forEachIndexed { index, day ->
            setTextViewText(DAY_IDS[index], day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale))
            setImageViewResource(DAY_ICON_IDS[index], (WeatherCondition.fromCode(day.code) ?: WeatherCondition.OVERCAST).dayIcon)
            setTextViewText(
                DAY_RANGE_IDS[index],
                context.getString(R.string.weather_day_range, formatDegrees(context, day.max), formatDegrees(context, day.min)),
            )
        }
    }

    private fun formatDegrees(context: Context, value: Double) = context.getString(R.string.weather_degrees, value.roundToInt())

    /** One PendingIntent per widget: the request code keeps them apart, as extras do not. */
    private fun buildSetupIntent(context: Context, widgetId: Int): PendingIntent = PendingIntent.getActivity(
        context,
        widgetId,
        Intent(context, WeatherSetupActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
