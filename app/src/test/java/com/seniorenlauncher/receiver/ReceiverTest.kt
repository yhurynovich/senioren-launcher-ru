package com.seniorenlauncher.receiver

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.model.AppSettings
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.Str
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.util.Calendar

/** Base for the tests of what Android starts by itself: alarms, reminders, incoming SMS, a restart. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
abstract class ReceiverTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()
    protected val app get() = LauncherApp.instance
    protected val db get() = app.database

    @Before fun newPhone() {
        shadowOf(app).declareComponentUnbindable(ComponentName(app, "androidx.room.MultiInstanceInvalidationService"))
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        LocaleHelper.save(app, "en"); Str.refresh(app)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(app).grantPermissions(Manifest.permission.SEND_SMS, Manifest.permission.BROADCAST_SMS)
        shadowOf(app.getSystemService(TelephonyManager::class.java)).setSimState(TelephonyManager.SIM_STATE_READY)
        runBlocking { app.settingsRepository.updateSettings { AppSettings() } }
        alarms().scheduledAlarms.toList().forEach { it.operation?.let { o -> app.getSystemService(AlarmManager::class.java).cancel(o) } }
    }

    /** Sends [intent] to the app's own receiver, as Android would, and waits until [until] (or a second). */
    protected fun <T : BroadcastReceiver> deliver(receiver: Class<T>, intent: Intent, until: () -> Boolean = { false }) {
        app.sendBroadcast(intent.setClass(app, receiver))
        waitUntil(until)
    }

    protected fun waitUntil(done: () -> Boolean) {
        repeat(60) {
            shadowOf(Looper.getMainLooper()).idle()
            confirmSms()
            if (done()) return
            Thread.sleep(25)
        }
    }

    /** The network takes every SMS: the launcher waits for that before it says "sent". */
    private var confirmed = mutableSetOf<Any>()
    private fun confirmSms() {
        sms().lastSentTextMessageParams?.let { if (confirmed.add(it)) { sent += it.destinationAddress to it.text; it.sentIntent?.send(app, Activity.RESULT_OK, null) } }
        sms().lastSentMultipartTextMessageParams?.let { m ->
            if (confirmed.add(m)) { sent += m.destinationAddress to m.parts.joinToString(""); m.sentIntents?.forEach { it.send(app, Activity.RESULT_OK, null) } }
        }
    }
    /** Every SMS that went out: number and text. */
    protected val sent = mutableListOf<Pair<String, String>>()

    protected fun alarms(): ShadowAlarmManager = shadowOf(app.getSystemService(AlarmManager::class.java))

    /** When Android will start [receiver] again, soonest first, with the intent it will get. */
    protected fun scheduled(receiver: Class<*>): List<Pair<Calendar, Intent>> = alarms().scheduledAlarms
        .mapNotNull { a -> a.operation?.let { a.triggerAtMs to shadowOf(it).savedIntent } }
        .filter { it.second.component?.className == receiver.name }.sortedBy { it.first }
        .map { (at, i) -> Calendar.getInstance().apply { timeInMillis = at } to i }

    protected fun notifications(): List<Notification> = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications
    protected fun titles() = notifications().map { it.extras.getCharSequence(Notification.EXTRA_TITLE).toString() }

    protected fun sms() = shadowOf(app.getSystemService(SmsManager::class.java))
    protected fun sosContact(number: String = "+31612345678") =
        runBlocking { db.contactDao().insert(QuickContact(name = "TEST", phoneNumber = number, isSosContact = true)) }
}
