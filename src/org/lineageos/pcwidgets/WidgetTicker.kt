package org.lineageos.pcwidgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Brings the widgets back every 15 minutes: the agenda moves on, and the weather is downloaded again once it is an hour
 * old. The alarm is inexact and does not wake the PC; one missed during sleep fires right after the PC wakes up.
 */
object WidgetTicker {
    private const val INTERVAL_MILLIS = 15 * 60_000L

    fun scheduleNext(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        alarms.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + INTERVAL_MILLIS, buildTick(context))
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(buildTick(context))
    }

    private fun buildTick(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, WidgetTickReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

/** The alarm of [WidgetTicker]. */
class WidgetTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WidgetsUpdater.refreshAsync(context, goAsync())
    }
}
