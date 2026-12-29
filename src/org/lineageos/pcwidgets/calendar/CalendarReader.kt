package org.lineageos.pcwidgets.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.CalendarContract.Instances
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** One occurrence of an event, with all-day events moved to the PC's own midnight. */
data class AgendaEvent(
    val id: Long,
    val eventId: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val isAllDay: Boolean,
    val color: Int,
)

/** The events of the visible calendars that have not ended yet, over the next seven days. */
object CalendarReader {
    private const val DAYS = 7L
    private const val DAY_MILLIS = 24 * 60 * 60_000L
    private const val MAX_EVENTS = 30
    /** 0xFF000000: some calendars store their color without alpha. */
    private const val OPAQUE = -0x1000000

    private val PROJECTION = arrayOf(
        Instances._ID,
        Instances.EVENT_ID,
        Instances.TITLE,
        Instances.BEGIN,
        Instances.END,
        Instances.ALL_DAY,
        Instances.DISPLAY_COLOR,
    )

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun readNext(context: Context, nowMillis: Long): List<AgendaEvent> {
        val uri = Instances.CONTENT_URI.buildUpon().also {
            // A day back: all-day events are stored at midnight UTC, which can be the evening before here.
            ContentUris.appendId(it, nowMillis - DAY_MILLIS)
            ContentUris.appendId(it, nowMillis + DAYS * DAY_MILLIS)
        }.build()
        val cursor = runCatching {
            context.contentResolver.query(uri, PROJECTION, "${Instances.VISIBLE} = 1", null, "${Instances.BEGIN} ASC")
        }.getOrNull() ?: return emptyList()
        val zone = ZoneId.systemDefault()
        return cursor.use { rows ->
            generateSequence { rows.takeIf { it.moveToNext() } }
                .map { readEvent(it, zone) }
                .filter { it.end > nowMillis }
                .toList()
        }
            .sortedWith(compareBy<AgendaEvent> { it.begin }.thenBy { !it.isAllDay })
            .take(MAX_EVENTS)
    }

    private fun readEvent(row: Cursor, zone: ZoneId): AgendaEvent {
        val isAllDay = row.getInt(5) != 0
        val toLocal: (Long) -> Long = { millis -> millis.takeUnless { isAllDay } ?: moveToLocalMidnight(millis, zone) }
        return AgendaEvent(
            id = row.getLong(0),
            eventId = row.getLong(1),
            title = row.getString(2).orEmpty(),
            begin = toLocal(row.getLong(3)),
            end = toLocal(row.getLong(4)),
            isAllDay = isAllDay,
            color = row.getInt(6) or OPAQUE,
        )
    }

    /** An all-day event's UTC midnight as the same date's midnight in the PC's time zone. */
    private fun moveToLocalMidnight(millis: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
}
