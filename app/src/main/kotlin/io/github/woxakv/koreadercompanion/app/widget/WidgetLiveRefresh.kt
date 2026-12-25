package io.github.woxakv.koreadercompanion.app.widget

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "WidgetLiveRefresh"

/**
 * Best-effort, lightweight event-driven widget refresh adapted from Quoo's
 * media-widget resync approach, bounded by modern Android background limits:
 *
 * 1. Dynamic (context-registered) receiver in the Application process for
 *    screen-on, unlock (`ACTION_USER_PRESENT`), home key
 *    (`ACTION_CLOSE_SYSTEM_DIALOGS`, best-effort) and screen-off. On
 *    screen-on/unlock/home-return it calls [WidgetRefresher] directly (no
 *    WorkManager scheduling latency) with a 2 s burst-coalescing window. These
 *    broadcasts are not delivered to manifest receivers on API 26+, so this
 *    only works while the app process happens to be alive; otherwise the
 *    15-minute WorkManager job and app-open refresh remain the fallback.
 * 2. A 60 s in-process ticker while the screen is interactive, at least one
 *    widget is bound, and this app is not in the foreground (covers gesture
 *    home returns that send no home-key broadcast, and launches that do not
 *    emit screen events). It stops on screen-off, when no widget exists, or
 *    when the process is killed - zero background wakeups.
 * 3. Lifecycle hook: refresh when the user leaves this app (returns to the
 *    home screen), and pause/start the ticker with foreground changes.
 *
 * All work is serialized with WorkManager refreshes through
 * [WidgetRefresher]'s mutex; all controller state is touched on the main
 * thread.
 */
@Singleton
class WidgetLiveRefresh @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgetRefresher: Lazy<WidgetRefresher>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var started = false
    private var tickerJob: Job? = null
    private var refreshJob: Job? = null
    private var lastEventRefreshAtMs = 0L
    private var appInForeground = false
    private var startedActivities = 0
    private var screenInteractive = true

    private val resyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (liveRefreshActionFor(intent?.action)) {
                LiveRefreshAction.REFRESH -> {
                    screenInteractive = true
                    updateTicker()
                    requestEventRefresh()
                }

                LiveRefreshAction.SCREEN_OFF -> {
                    screenInteractive = false
                    tickerJob?.cancel()
                    tickerJob = null
                }

                null -> Unit
            }
        }
    }

    private val activityLifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) {
            startedActivities++
            if (startedActivities == 1) {
                appInForeground = true
                updateTicker()
            }
        }

        override fun onActivityStopped(activity: Activity) {
            startedActivities = (startedActivities - 1).coerceAtLeast(0)
            if (startedActivities == 0) {
                appInForeground = false
                updateTicker()
                // Leaving the companion app usually lands on the home screen
                // where the widget is visible - refresh it right away.
                requestEventRefresh()
            }
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    fun start(application: Application) {
        if (started) return
        started = true
        screenInteractive = isScreenInteractive()
        application.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)

        val filter = IntentFilter().apply {
            addAction(ACTION_SCREEN_ON)
            addAction(ACTION_SCREEN_OFF)
            addAction(ACTION_USER_PRESENT)
            addAction(ACTION_HOME_PRESSED)
        }
        // Only protected system broadcasts are in this filter, so an exported
        // runtime receiver is safe (and matches Quoo's working setup).
        ContextCompat.registerReceiver(
            application,
            resyncReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        updateTicker()
    }

    private fun updateTicker() {
        val shouldTick = shouldRunLiveTicker(
            screenInteractive = screenInteractive,
            hasWidgets = WidgetRefresher.hasAnyWidget(context),
            appInForeground = appInForeground,
        )
        if (!shouldTick) {
            tickerJob?.cancel()
            tickerJob = null
            return
        }
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                delay(LIVE_TICKER_INTERVAL_MS)
                if (appInForeground) break
                if (!isScreenInteractive()) {
                    screenInteractive = false
                    break
                }
                if (!WidgetRefresher.hasAnyWidget(context)) break
                runRefresh()
            }
        }
    }

    private fun requestEventRefresh() {
        if (!WidgetRefresher.hasAnyWidget(context)) return
        if (refreshJob?.isActive == true) return
        val now = SystemClock.elapsedRealtime()
        if (!shouldTriggerEventRefresh(now, lastEventRefreshAtMs)) return
        lastEventRefreshAtMs = now
        refreshJob = scope.launch {
            runRefresh()
            updateTicker()
        }
    }

    private suspend fun runRefresh() {
        runCatching {
            withContext(Dispatchers.IO) { widgetRefresher.get().refreshAllWidgets() }
        }.onFailure { error ->
            Log.w(TAG, "Live widget refresh failed", error)
        }
    }

    private fun isScreenInteractive(): Boolean =
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: true
}
