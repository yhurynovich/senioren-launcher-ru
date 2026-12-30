package com.seniorenlauncher.util

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.os.BatteryManager
import android.os.Looper
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.MainActivity
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.AppSettings
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.util.BatteryCare.Battery
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSmsManager
import java.util.Calendar

/** "Battery SMS" to the SOS contacts, and the charging reminder at 22:00. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BatteryCareTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()

    private val app get() = LauncherApp.instance
    private val sms: ShadowSmsManager get() = shadowOf(app.getSystemService(SmsManager::class.java))
    private val notifications get() = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications

    @Before fun setUp() {
        LocaleHelper.save(app, "en")
        Str.refresh(app)
        shadowOf(app).declareComponentUnbindable(ComponentName(app, "androidx.room.MultiInstanceInvalidationService"))
        shadowOf(app).grantPermissions(Manifest.permission.SEND_SMS)
        shadowOf(app.getSystemService(TelephonyManager::class.java)).setSimState(TelephonyManager.SIM_STATE_READY)
        // Forget the previous test.
        runBlocking { app.settingsRepository.updateSettings { AppSettings() } }
        BatteryCare.onBattery(app, Battery(100, true))
    }

    private fun addSosContact() = runBlocking {
        app.database.contactDao().insert(QuickContact(name = "Anna", phoneNumber = "+12025550143", isSosContact = true))
    }

    /** Runs what the battery change started; the network then says how the SMS went. */
    private fun battery(level: Int, charging: Boolean = false, result: Int = android.app.Activity.RESULT_OK): String? {
        val before = sms.lastSentTextMessageParams
        BatteryCare.onBattery(app, Battery(level, charging))
        var text: String? = null
        val end = System.currentTimeMillis() + 1_500
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            val sent = sms.lastSentTextMessageParams
            if (sent != null && sent !== before && text == null) { text = sent.text; sent.sentIntent.send(app, result, null) }
            Thread.sleep(10)
        }
        return text
    }

    @Test fun theContactsAreToldOncePerDischarge() {
        addSosContact()
        assertNull("not low yet", battery(15))
        val text = battery(14)!!
        // The Nanny app reads the level from this start.
        assertEquals("🔋 14% " + i18n(R.string.bat_low_message), text)
        assertFalse("must not sound the caregiver alarm", CaregiverAlarm.isSosMessage(text))
        assertNull("told already", battery(13))
        assertNull("charging", battery(13, charging = true))
        assertNull("charged for a minute only", battery(14))
        battery(60, charging = true)
        assertTrue("low again after a real charge", battery(14)!!.startsWith("🔋 14%"))
    }

    @Test fun aFailedMessageIsTriedAgain() {
        addSosContact()
        assertTrue(battery(14, result = SmsManager.RESULT_ERROR_NO_SERVICE) != null)
        assertNull("the same level again", battery(14))
        assertTrue(battery(13) != null)
        assertNull(battery(12))
    }

    @Test fun nobodyIsToldWhenSwitchedOffOrWithoutSosContacts() {
        assertNull("no SOS contacts", battery(14))
        addSosContact()
        runBlocking { app.settingsRepository.updateSettings { it.copy(batteryAlertEnabled = false) } }
        assertNull("switched off", battery(13))
    }

    private fun charger(level: Int, plugged: Int) = app.sendStickyBroadcast(Intent(Intent.ACTION_BATTERY_CHANGED)
        .putExtra(BatteryManager.EXTRA_LEVEL, level).putExtra(BatteryManager.EXTRA_SCALE, 100).putExtra(BatteryManager.EXTRA_PLUGGED, plugged))

    private fun reminded(): Boolean {
        app.getSystemService(NotificationManager::class.java).cancelAll()
        runBlocking { BatteryCare.remindIfNeeded(app) }
        return notifications.any { it.extras.getString(Notification.EXTRA_TITLE) == i18n(R.string.bat_charge_title) }
    }

    @Test fun theReminder() {
        charger(50, 0)
        assertTrue("the launcher is the home screen", reminded())
        shadowOf(app.packageManager).removeActivity(ComponentName(app, MainActivity::class.java))
        assertFalse("a caregiver's own phone", reminded())
        addSosContact()
        assertTrue(reminded())
        assertEquals("Battery: 50%. Then it is full tomorrow.", notifications.last().extras.getString(Notification.EXTRA_TEXT))
        BatteryCare.onBattery(app, Battery(50, true))
        assertTrue("gone once it charges", notifications.isEmpty())
        charger(50, BatteryManager.BATTERY_PLUGGED_AC)
        assertFalse("already charging", reminded())
        charger(80, 0)
        assertFalse("lasts the night", reminded())
        charger(50, 0)
        runBlocking { app.settingsRepository.updateSettings { it.copy(chargingReminderEnabled = false) } }
        assertFalse("switched off", reminded())
    }

    @Test fun theReminderIsSetForTenInTheEvening() {
        fun at(day: Int, hour: Int, minute: Int) = Calendar.getInstance().apply { clear(); set(2026, Calendar.MARCH, day, hour, minute) }.timeInMillis
        assertEquals(at(1, 22, 0), BatteryCare.nextReminder(at(1, 9, 30)))
        assertEquals(at(2, 22, 0), BatteryCare.nextReminder(at(1, 22, 0)))
        assertEquals(at(2, 22, 0), BatteryCare.nextReminder(at(1, 23, 15)))

        BatteryCare.scheduleReminder(app)
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
        assertTrue(alarms.any { shadowOf(it.operation!!).savedIntent.component?.className == "com.seniorenlauncher.receiver.BatteryReceiver" })
    }
}
