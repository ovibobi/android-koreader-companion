package io.github.woxakv.koreadercompanion.app.widget

import android.app.AlarmManager
import android.content.Context
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class WidgetRefreshAlarmsTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val shadowAlarmManager = shadowOf(alarmManager)

    @Test
    fun `scheduleNext arms a single non-wakeup elapsed alarm for the refresh receiver`() {
        WidgetRefreshAlarms.cancel(context)
        val before = SystemClock.elapsedRealtime()

        WidgetRefreshAlarms.scheduleNext(context)

        val alarm = shadowAlarmManager.peekNextScheduledAlarm()
        assertNotNull(alarm)
        val scheduled = alarm!!
        assertEquals(AlarmManager.ELAPSED_REALTIME, scheduled.type)
        assertTrue(scheduled.triggerAtTime >= before + LIVE_REFRESH_INTERVAL_MS)
        val savedIntent = shadowOf(scheduled.operation).savedIntent
        assertEquals(WidgetLiveRefreshAlarmReceiver::class.java.name, savedIntent.component?.className)
    }

    @Test
    fun `cancel removes the pending refresh alarm`() {
        WidgetRefreshAlarms.scheduleNext(context)
        assertNotNull(shadowAlarmManager.peekNextScheduledAlarm())

        WidgetRefreshAlarms.cancel(context)

        assertNull(shadowAlarmManager.peekNextScheduledAlarm())
    }
}
