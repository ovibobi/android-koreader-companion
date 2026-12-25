package io.github.woxakv.koreadercompanion.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log

private const val TAG = "WidgetRefreshAlarms"
private const val ALARM_REQUEST_CODE = 4251

/**
 * Schedules the process-independent, screen-interactive widget refresh
 * chain (the practical replacement for Quoo-style in-process resyncs that
 * only work while the owning process is alive).
 *
 * Each alarm is a single-shot non-wakeup [AlarmManager.ELAPSED_REALTIME]
 * alarm pointing at an explicit in-app manifest receiver
 * ([WidgetLiveRefreshAlarmReceiver]) with no exact-alarm permission required.
 * Why this shape:
 * - Explicit alarms can start the app process even after Android froze or
 *   killed it while KOReader was in the foreground, so returning home still
 *   refreshes within [LIVE_REFRESH_INTERVAL_MS] without a persistent
 *   foreground service or notification.
 * - `ELAPSED_REALTIME` (not `_WAKEUP`) never wakes a sleeping device: while
 *   the screen is off the alarm simply stays pending (or is re-armed without
 *   waking), and once the device wakes its overdue alarm fires immediately.
 * - The receiver re-arms the next single-shot alarm after each tick, so the
 *   chain only runs while a widget is bound and our app is backgrounded.
 */
object WidgetRefreshAlarms {

    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtElapsedMs = SystemClock.elapsedRealtime() + LIVE_REFRESH_INTERVAL_MS
        runCatching {
            alarmManager.set(
                AlarmManager.ELAPSED_REALTIME,
                triggerAtElapsedMs,
                pendingIntent(appContext),
            )
        }.onFailure { error ->
            Log.w(TAG, "Unable to schedule widget refresh alarm", error)
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(pendingIntent(appContext)) }
            .onFailure { error -> Log.w(TAG, "Unable to cancel widget refresh alarm", error) }
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            Intent(context, WidgetLiveRefreshAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
