package io.github.woxakv.koreadercompanion.app.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLiveRefreshPolicyTest {

    @Test
    fun `screen-on unlock and home-press trigger a live refresh`() {
        assertTrue(liveRefreshActionFor(ACTION_SCREEN_ON) == LiveRefreshAction.REFRESH)
        assertTrue(liveRefreshActionFor(ACTION_USER_PRESENT) == LiveRefreshAction.REFRESH)
        assertTrue(liveRefreshActionFor(ACTION_HOME_PRESSED) == LiveRefreshAction.REFRESH)
    }

    @Test
    fun `screen-off only stops the ticker while unrelated actions are ignored`() {
        assertTrue(liveRefreshActionFor(ACTION_SCREEN_OFF) == LiveRefreshAction.SCREEN_OFF)
        assertNull(liveRefreshActionFor("android.intent.action.SOMETHING_ELSE"))
        assertNull(liveRefreshActionFor(null))
    }

    @Test
    fun `event refresh coalesces bursts within the minimum interval`() {
        assertTrue(shouldTriggerEventRefresh(nowMs = 10_000L, lastEventRefreshMs = 0L))
        assertFalse(shouldTriggerEventRefresh(nowMs = 11_000L, lastEventRefreshMs = 10_000L))
        assertFalse(shouldTriggerEventRefresh(nowMs = 11_999L, lastEventRefreshMs = 10_000L))
        assertTrue(shouldTriggerEventRefresh(nowMs = 12_000L, lastEventRefreshMs = 10_000L))
        assertTrue(shouldTriggerEventRefresh(nowMs = 20_000L, lastEventRefreshMs = 10_000L, minIntervalMs = 5_000L))
    }

    @Test
    fun `ticker requires interactive screen widgets present and app in background`() {
        assertTrue(shouldRunLiveTicker(screenInteractive = true, hasWidgets = true, appInForeground = false))
        assertFalse(shouldRunLiveTicker(screenInteractive = false, hasWidgets = true, appInForeground = false))
        assertFalse(shouldRunLiveTicker(screenInteractive = true, hasWidgets = false, appInForeground = false))
        assertFalse(shouldRunLiveTicker(screenInteractive = true, hasWidgets = true, appInForeground = true))
    }
}
