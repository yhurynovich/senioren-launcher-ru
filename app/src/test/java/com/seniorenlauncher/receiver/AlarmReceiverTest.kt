package com.seniorenlauncher.receiver

import android.content.Intent
import com.seniorenlauncher.data.model.AlarmEntry
import com.seniorenlauncher.util.AlarmScheduler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** The alarm clock. A daily alarm used to ring only once: nothing set it again after it went off. */
class AlarmReceiverTest : ReceiverTest() {
    private val now = Calendar.getInstance()

    /** An alarm for the minute that has just begun, as if it goes off now. */
    private fun alarm(days: String, enabled: Boolean = true): AlarmEntry {
        val a = AlarmEntry(hour = now.get(Calendar.HOUR_OF_DAY), minute = now.get(Calendar.MINUTE), label = "TEST", daysOfWeek = days, enabled = enabled)
        return a.copy(id = runBlocking { db.alarmDao().insert(a) })
    }

    private fun ring(a: AlarmEntry) = deliver(AlarmReceiver::class.java, Intent().putExtra("ALARM_ID", a.id).putExtra("ALARM_LABEL", a.label)
        .putExtra("ALARM_HOUR", a.hour).putExtra("ALARM_MINUTE", a.minute))

    private fun daysAhead(c: Calendar): Long {
        fun midnight(x: Calendar) = (x.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        return Math.round((midnight(c) - midnight(now)) / 86_400_000.0)
    }

    @Test fun aDailyAlarmRingsAgainTomorrow() {
        val a = alarm("1,2,3,4,5,6,7")
        ring(a)
        assertEquals(1, notifications().size)
        val next = scheduled(AlarmReceiver::class.java)
        assertEquals("set again", 1, next.size)
        val (at, intent) = next.single()
        assertEquals("tomorrow", 1L, daysAhead(at))
        assertEquals(listOf(a.hour, a.minute), listOf(at.get(Calendar.HOUR_OF_DAY), at.get(Calendar.MINUTE)))
        assertEquals(a.id, intent.getLongExtra("ALARM_ID", -1))
        assertEquals("TEST", intent.getStringExtra("ALARM_LABEL"))
    }

    @Test fun anAlarmForOneWeekdayRingsAgainNextWeek() {
        ring(alarm("${now.get(Calendar.DAY_OF_WEEK)}"))
        assertEquals(7L, daysAhead(scheduled(AlarmReceiver::class.java).single().first))
    }

    @Test fun anAlarmWithoutDaysRingsOnceAndIsThenOff() {
        val a = alarm("")
        ring(a)
        assertEquals("it does ring", 1, notifications().size)
        assertTrue("not again", scheduled(AlarmReceiver::class.java).isEmpty())
        assertFalse("and it shows as off", runBlocking { db.alarmDao().getAllSync() }.single { it.id == a.id }.enabled)
    }

    @Test fun anAlarmThatWasSwitchedOffIsNotSetAgain() {
        ring(alarm("1,2,3,4,5,6,7", enabled = false))
        assertTrue(scheduled(AlarmReceiver::class.java).isEmpty())
    }

    @Test fun withoutAnAlarmNumberNothingHappens() {
        deliver(AlarmReceiver::class.java, Intent())
        assertTrue(notifications().isEmpty())
    }

    @Test fun switchingAnAlarmOffCancelsIt() {
        val a = alarm("1,2,3,4,5,6,7")
        AlarmScheduler.scheduleAlarm(app, a)
        assertEquals(1, scheduled(AlarmReceiver::class.java).size)
        AlarmScheduler.cancelAlarm(app, a)
        assertTrue(scheduled(AlarmReceiver::class.java).isEmpty())
    }
}
