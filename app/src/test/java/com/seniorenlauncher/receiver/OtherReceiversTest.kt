package com.seniorenlauncher.receiver

import android.content.Intent
import android.os.BatteryManager
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.AlarmEntry
import com.seniorenlauncher.data.model.Medication
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** The evening charging reminder, a restart of the phone, and calendar reminders. */
class OtherReceiversTest : ReceiverTest() {
    private fun battery(level: Int, plugged: Int = 0) = app.sendStickyBroadcast(Intent(Intent.ACTION_BATTERY_CHANGED)
        .putExtra(BatteryManager.EXTRA_LEVEL, level).putExtra(BatteryManager.EXTRA_SCALE, 100).putExtra(BatteryManager.EXTRA_PLUGGED, plugged))

    private val chargeTitle get() = i18n(R.string.bat_charge_title)

    @Test fun theChargingReminderComesAndIsSetForTomorrow() {
        sosContact()
        battery(30)
        deliver(BatteryReceiver::class.java, Intent()) { chargeTitle in titles() }
        assertTrue(chargeTitle in titles())
        assertEquals(22, scheduled(BatteryReceiver::class.java).single().first.get(Calendar.HOUR_OF_DAY))
    }

    @Test fun noReminderOnTheChargerOrWhenSwitchedOff() {
        sosContact()
        battery(30, BatteryManager.BATTERY_PLUGGED_AC)
        deliver(BatteryReceiver::class.java, Intent())
        assertTrue(chargeTitle !in titles())
        battery(30)
        runBlocking { app.settingsRepository.setChargingReminder(false) }
        deliver(BatteryReceiver::class.java, Intent())
        assertTrue(chargeTitle !in titles())
        assertEquals("but it stays set", 1, scheduled(BatteryReceiver::class.java).size)
    }

    @Test fun afterARestartEverythingIsSetAgain() = setAgainAfter(Intent.ACTION_BOOT_COMPLETED)

    @Test fun afterAnUpdateToo() = setAgainAfter(Intent.ACTION_MY_PACKAGE_REPLACED)

    private fun setAgainAfter(action: String) {
        val asked = app.packageManager.queryBroadcastReceivers(Intent(action).setPackage(app.packageName), 0).map { it.activityInfo.name }
        assertTrue("$action: Android starts $asked", BootReceiver::class.java.name in asked)
        runBlocking {
            db.alarmDao().insert(AlarmEntry(hour = 7, minute = 30, label = "on", daysOfWeek = "1,2,3,4,5,6,7"))
            db.alarmDao().insert(AlarmEntry(hour = 9, minute = 0, label = "off", daysOfWeek = "1,2,3,4,5,6,7", enabled = false))
            db.medicationDao().insert(Medication(name = "taken twice", dose = "1", times = "08:00,20:00"))
            db.medicationDao().insert(Medication(name = "stopped", dose = "1", times = "12:00", active = false))
        }
        deliver(BootReceiver::class.java, Intent(action)) {
            scheduled(AlarmReceiver::class.java).size == 1 && scheduled(MedicationAlarmReceiver::class.java).size == 2
        }
        assertEquals(listOf("on"), scheduled(AlarmReceiver::class.java).map { it.second.getStringExtra("ALARM_LABEL") })
        assertEquals(setOf(8, 20), scheduled(MedicationAlarmReceiver::class.java).map { it.first.get(Calendar.HOUR_OF_DAY) }.toSet())
    }

    @Test fun aFakeCalendarReminderShowsNothing() {
        deliver(CalendarReminderReceiver::class.java, Intent("android.intent.action.EVENT_REMINDER"))
        deliver(CalendarReminderReceiver::class.java, Intent("something.else"))
        assertTrue(notifications().isEmpty())
    }
}
