package io.github.woxakv.koreadercompanion.app.widget

/**
 * Protected broadcast sent by the system when the Home key is pressed.
 * `Intent.ACTION_CLOSE_SYSTEM_DIALOGS` is deprecated for apps to send, but
 * dynamically registered receivers still get the system broadcast on many
 * Android builds/OEM launchers (same technique Quoo's media widget uses).
 * Gesture-navigation home returns and some OEM launchers do not send it, so
 * the in-process ticker + WorkManager fallback cover those cases.
 */
internal const val ACTION_HOME_PRESSED = "android.intent.action.CLOSE_SYSTEM_DIALOGS"

// Mirror of Intent.ACTION_SCREEN_ON/OFF and Intent.ACTION_USER_PRESENT as
// string constants so the policy mapping stays pure-JVM unit-testable.
internal const val ACTION_SCREEN_ON = "android.intent.action.SCREEN_ON"
internal const val ACTION_SCREEN_OFF = "android.intent.action.SCREEN_OFF"
internal const val ACTION_USER_PRESENT = "android.intent.action.USER_PRESENT"

/**
 * Screen-interactive refresh cadence. A short chain of non-wakeup
 * AlarmManager alarms is the process-independent replacement for the old
 * 60 s in-process coroutine ticker: returning home from KOReader refreshes
 * the widget within at most this interval, even if the app process was
 * frozen or killed in the meantime. 8 s measured as exact 8 s ticks on the
 * Android 16 emulator; Android 16 applies a 75% heuristic window to
 * `AlarmManager.set` delays of 10 s or more (a 10 s request fired every
 * ~17.5 s), hence staying below that threshold.
 */
internal const val LIVE_REFRESH_INTERVAL_MS = 8_000L

/**
 * Coalesces bursts of wake/unlock/home broadcasts (e.g. SCREEN_ON immediately
 * followed by USER_PRESENT) into one refresh.
 */
internal const val EVENT_REFRESH_MIN_INTERVAL_MS = 2_000L

internal enum class LiveRefreshAction {
    /** Refresh bound widgets from the latest sidecar/statistics data. */
    REFRESH,

    /** Screen went off: no widget refresh is needed while the display is off. */
    SCREEN_OFF,
}

/**
 * Maps a screen/wake/home broadcast action to the live-refresh action, or
 * null when the action is unrelated. Screen-off stops the ticker instead of
 * refreshing (nothing visible changed, and it avoids wakeup work).
 */
internal fun liveRefreshActionFor(action: String?): LiveRefreshAction? = when (action) {
    ACTION_SCREEN_ON,
    ACTION_USER_PRESENT,
    ACTION_HOME_PRESSED,
    -> LiveRefreshAction.REFRESH

    ACTION_SCREEN_OFF -> LiveRefreshAction.SCREEN_OFF
    else -> null
}

/** Whether an event-triggered refresh is outside the burst-coalescing window. */
internal fun shouldTriggerEventRefresh(
    nowMs: Long,
    lastEventRefreshMs: Long,
    minIntervalMs: Long = EVENT_REFRESH_MIN_INTERVAL_MS,
): Boolean = lastEventRefreshMs <= 0L || nowMs - lastEventRefreshMs >= minIntervalMs

/**
 * Whether the chain of non-wakeup refresh alarms should stay scheduled:
 * only when at least one widget is bound and our own UI is not in the
 * foreground. While the app is foreground the widget cannot be visible, so
 * cancelling the chain there saves refresh work; leaving the app (the usual
 * path back to the home screen) immediately reschedules it.
 */
internal fun shouldScheduleRefreshAlarm(
    hasWidgets: Boolean,
    appInForeground: Boolean,
): Boolean = hasWidgets && !appInForeground

/**
 * Alarm receipt gate: refresh only while the screen is interactive and a
 * widget exists. The alarm itself is a non-wakeup ELAPSED_REALTIME alarm, so
 * when the screen is off it does not wake the device; once the device wakes
 * (e.g. screen on) the overdue alarm fires and refreshes.
 */
internal fun shouldRefreshOnAlarm(
    screenInteractive: Boolean,
    hasWidgets: Boolean,
): Boolean = screenInteractive && hasWidgets
