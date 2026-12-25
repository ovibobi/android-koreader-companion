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

/** Slow in-process ticker while the screen is on and a widget exists. */
internal const val LIVE_TICKER_INTERVAL_MS = 60_000L

/**
 * Coalesces bursts of wake/unlock/home broadcasts (e.g. SCREEN_ON immediately
 * followed by USER_PRESENT) into one refresh.
 */
internal const val EVENT_REFRESH_MIN_INTERVAL_MS = 2_000L

internal enum class LiveRefreshAction {
    /** Refresh bound widgets from the latest sidecar/statistics data. */
    REFRESH,

    /** Screen went off: stop the ticker; no widget refresh is needed. */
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
 * Ticker gate: only while the process is alive (implicit - the coroutine
 * lives in this process), the screen is interactive, at least one widget is
 * placed, and our own UI is not in the foreground. Screen-off cancels it, so
 * it adds zero wakeups while the device is asleep.
 */
internal fun shouldRunLiveTicker(
    screenInteractive: Boolean,
    hasWidgets: Boolean,
    appInForeground: Boolean,
): Boolean = screenInteractive && hasWidgets && !appInForeground
