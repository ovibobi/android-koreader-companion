package io.github.woxakv.koreadercompanion.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "WidgetLiveRefreshAlarm"

/**
 * Hilt entry point for the manifest-declared alarm receiver (constructed by
 * the framework, so dependencies are pulled from the singleton component
 * instead of constructor-injected).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetLiveRefreshEntryPoint {
    fun widgetRefresher(): WidgetRefresher
    fun widgetLiveRefresh(): WidgetLiveRefresh
}

/**
 * Receives the single-shot non-wakeup alarms scheduled by
 * [WidgetRefreshAlarms]. Runs the existing [WidgetRefresher] path directly
 * when the screen is interactive and a widget exists, then re-arms the next
 * alarm. Using [goAsync] keeps the process alive while the refresh finishes
 * even when the alarm started a previously dead/frozen process.
 */
class WidgetLiveRefreshAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    WidgetLiveRefreshEntryPoint::class.java,
                )
                // An alarm can race with the user opening our own UI; while
                // the app is foreground the widget is hidden, so cancel the
                // chain instead of refreshing in the background.
                if (entryPoint.widgetLiveRefresh().appInForeground) {
                    WidgetRefreshAlarms.cancel(appContext)
                    return@launch
                }
                val hasWidgets = WidgetRefresher.hasAnyWidget(appContext)
                if (!hasWidgets) {
                    WidgetRefreshAlarms.cancel(appContext)
                    return@launch
                }
                if (shouldRefreshOnAlarm(isScreenInteractive(appContext), hasWidgets)) {
                    runCatching {
                        entryPoint.widgetRefresher().refreshAllWidgets()
                    }.onFailure { error ->
                        Log.w(TAG, "Alarm-triggered widget refresh failed", error)
                    }
                }
                // Always keep one non-wakeup alarm pending while widgets
                // exist: it does not wake a sleeping device, and if the
                // screen turns on later the overdue alarm fires immediately.
                if (!entryPoint.widgetLiveRefresh().appInForeground) {
                    WidgetRefreshAlarms.scheduleNext(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun isScreenInteractive(context: Context): Boolean =
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: true
}
