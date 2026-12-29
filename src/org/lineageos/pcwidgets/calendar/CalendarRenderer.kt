package org.lineageos.pcwidgets.calendar

import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import org.lineageos.pcwidgets.R

/**
 * The agenda in two sizes: from [FULL_HEIGHT_DP] up the list of the week's events, each day named above its first event;
 * below it only the next event. Without the calendar permission it asks for it on a click.
 */
object CalendarRenderer {
    private const val MIN_DP = 40f
    private const val FULL_HEIGHT_DP = 100f
    private const val DATE_FLAGS = DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_YEAR
    private const val REQUEST_ACCESS = 0
    private const val REQUEST_EVENT = 1
    private const val REQUEST_CALENDAR_APP = 2

    /** Days from today that have a name of their own. */
    private val NAMED_DAYS = mapOf(0L to R.string.calendar_today, 1L to R.string.calendar_tomorrow)

    fun render(context: Context): RemoteViews {
        val now = System.currentTimeMillis()
        if (!CalendarReader.hasPermission(context)) return buildWithoutAccess(context, now)
        val events = CalendarReader.readNext(context, now)
        val full = buildBase(context, now, buildCalendarAppIntent(context))
        full.fillList(context, now, events)
        val compact = buildBase(context, now, buildCalendarAppIntent(context))
        compact.fillNext(context, events)
        return RemoteViews(mapOf(SizeF(MIN_DP, MIN_DP) to compact, SizeF(MIN_DP, FULL_HEIGHT_DP) to full))
    }

    private fun buildBase(context: Context, now: Long, onClick: PendingIntent) =
        RemoteViews(context.packageName, R.layout.widget_calendar).apply {
            setTextViewText(R.id.title, DateUtils.formatDateTime(context, now, DATE_FLAGS))
            setOnClickPendingIntent(android.R.id.background, onClick)
        }

    private fun buildWithoutAccess(context: Context, now: Long): RemoteViews {
        val access = PendingIntent.getActivity(
            context,
            REQUEST_ACCESS,
            Intent(context, CalendarAccessActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return buildBase(context, now, access).apply {
            setTextViewText(R.id.detail, context.getString(R.string.calendar_tap_to_allow))
            setViewVisibility(R.id.events, View.GONE)
        }
    }

    private fun RemoteViews.fillList(context: Context, now: Long, events: List<AgendaEvent>) {
        setViewVisibility(R.id.detail, View.GONE)
        setPendingIntentTemplate(R.id.events, buildEventTemplate(context))
        setEmptyView(R.id.events, R.id.empty)
        setRemoteAdapter(R.id.events, buildItems(context, now, events))
    }

    private fun RemoteViews.fillNext(context: Context, events: List<AgendaEvent>) {
        setViewVisibility(R.id.events, View.GONE)
        val next = events.firstOrNull()?.let { context.getString(R.string.calendar_next, formatTime(context, it), formatTitle(context, it)) }
        setTextViewText(R.id.detail, next ?: context.getString(R.string.calendar_empty))
    }

    private fun buildItems(context: Context, now: Long, events: List<AgendaEvent>): RemoteViews.RemoteCollectionItems {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        // An event that began before now (yesterday, or earlier today) is listed under today.
        val days = events.map { Instant.ofEpochMilli(maxOf(it.begin, now)).atZone(zone).toLocalDate() }
        val builder = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
        events.forEachIndexed { index, event ->
            val isFirstOfDay = days.getOrNull(index - 1) != days[index]
            val dayName = formatDay(context, days[index], today, zone).takeIf { isFirstOfDay }
            builder.addItem(event.id, buildRow(context, event, dayName))
        }
        return builder.build()
    }

    private fun buildRow(context: Context, event: AgendaEvent, dayName: String?) =
        RemoteViews(context.packageName, R.layout.widget_event).apply {
            dayName?.let {
                setTextViewText(R.id.event_day, it)
                setViewVisibility(R.id.event_day, View.VISIBLE)
            }
            setInt(R.id.event_color, "setColorFilter", event.color)
            setTextViewText(R.id.event_time, formatTime(context, event))
            setTextViewText(R.id.event_title, formatTitle(context, event))
            setOnClickFillInIntent(
                R.id.event,
                Intent()
                    .setData(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.eventId))
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end),
            )
        }

    private fun formatDay(context: Context, day: LocalDate, today: LocalDate, zone: ZoneId): String =
        NAMED_DAYS[ChronoUnit.DAYS.between(today, day)]?.let { context.getString(it) }
            ?: DateUtils.formatDateTime(context, day.atStartOfDay(zone).toInstant().toEpochMilli(), DATE_FLAGS)

    private fun formatTime(context: Context, event: AgendaEvent): String {
        if (event.isAllDay) return context.getString(R.string.calendar_all_day)
        return DateFormat.getTimeFormat(context).format(Date(event.begin))
    }

    private fun formatTitle(context: Context, event: AgendaEvent): String =
        event.title.ifBlank { context.getString(R.string.calendar_no_title) }

    /** The rows fill in the event; [EventOpenActivity] opens it. Mutable so the row's event can be added. */
    private fun buildEventTemplate(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_EVENT,
        Intent(context, EventOpenActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun buildCalendarAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_CALENDAR_APP,
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
