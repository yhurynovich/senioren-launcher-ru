package com.seniorenlauncher.service

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.os.Looper
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.model.QuickContact
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The alarm itself, with and without a SIM card and permissions. There is no Telegram here: only its absence is tested. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SosServiceTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()
    private val app get() = LauncherApp.instance

    @Before fun start() {
        shadowOf(app).declareComponentUnbindable(ComponentName(app, "androidx.room.MultiInstanceInvalidationService"))
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        shadowOf(app).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.SEND_SMS, Manifest.permission.CALL_PHONE)
        runBlocking { app.database.contactDao().insert(QuickContact(name = "TEST", phoneNumber = "+15550100", isSosContact = true)) }
    }

    @After fun stop() { SOSService.stopCalling(); SOSService.clearStatus() }

    private fun sim(ready: Boolean) = shadowOf(app.getSystemService(TelephonyManager::class.java))
        .setSimState(if (ready) TelephonyManager.SIM_STATE_READY else TelephonyManager.SIM_STATE_ABSENT)

    /** Runs the alarm until it has a result; the radio takes every SMS. */
    private fun alarm(): SosStatus {
        val sms = shadowOf(app.getSystemService(SmsManager::class.java))
        val service = Robolectric.buildService(SOSService::class.java).create().startCommand(0, 1)
        var confirmed: Any? = null
        repeat(400) {
            shadowOf(Looper.getMainLooper()).idle()
            sms.lastSentTextMessageParams?.let { m ->
                if (m !== confirmed) { confirmed = m; m.sentIntent.send(app, Activity.RESULT_OK, null) }
            }
            sms.lastSentMultipartTextMessageParams?.let { m ->
                if (m !== confirmed) { confirmed = m; m.sentIntents.forEach { it.send(app, Activity.RESULT_OK, null) } }
            }
            val s = SOSService.status.value
            if (s is SosStatus.Sent || s is SosStatus.Failed) return s
            Thread.sleep(50)
        }
        service.get()
        return SOSService.status.value
    }

    private fun sentText(): String? = shadowOf(app.getSystemService(SmsManager::class.java)).let {
        it.lastSentTextMessageParams?.text ?: it.lastSentMultipartTextMessageParams?.parts?.joinToString("")
    }

    @Test fun whatAnAlarmMayUse() {
        assertEquals(SosRoutes(sms = true, phone = true), SosRoutes.of(hasSim = true, maySms = true, mayCall = true))
        assertEquals(SosRoutes(sms = false, phone = true), SosRoutes.of(hasSim = true, maySms = false, mayCall = true))
        assertEquals(SosRoutes(sms = true, phone = false), SosRoutes.of(hasSim = true, maySms = true, mayCall = false))
        assertEquals(SosRoutes(sms = false, phone = false), SosRoutes.of(hasSim = false, maySms = true, mayCall = true))
    }

    @Test fun onlySmsAllowedTheMessageGoesOut() {
        sim(true)
        shadowOf(app).grantPermissions(Manifest.permission.SEND_SMS)
        assertEquals(SosStatus.Sent(sms = 1, telegram = 0, called = false), alarm())
        assertTrue(sentText().orEmpty().startsWith(SOSService.SOS_MARKER))
    }

    private fun sms() = shadowOf(app.getSystemService(SmsManager::class.java))
    private fun waitFor(what: String, test: () -> Boolean) {
        repeat(200) { shadowOf(Looper.getMainLooper()).idle(); if (test()) return; Thread.sleep(25) }
        throw AssertionError(what)
    }

    @Test fun stoppedFromADistance() {
        sim(true)
        shadowOf(app).grantPermissions(Manifest.permission.SEND_SMS)
        assertTrue("nothing to stop yet", !SOSService.stopRemotely(app, "Anna"))
        alarm()
        val alarmText = sentText()
        assertTrue(SOSService.stopRemotely(app, "Anna"))
        assertEquals(SosStatus.Stopped("Anna"), SOSService.status.value)
        waitFor("nobody is told") { sentText() != alarmText }
        assertEquals(com.seniorenlauncher.util.i18n(com.seniorenlauncher.R.string.sos_stopped_msg, "Anna"), sentText())
        assertEquals("+15550100", sms().lastSentTextMessageParams.destinationAddress)
        assertTrue("it is no alarm", !sentText()!!.contains(SOSService.SOS_MARKER.trim()))
        assertTrue("stopped once", !SOSService.stopRemotely(app, "Anna"))
    }

    /** While the radio hasn't confirmed the message yet: it may have arrived, so that person is told too, and nobody is called. */
    @Test fun stoppedWhileStillSending() {
        for (stop in listOf<() -> Unit>({ SOSService.imSafe(app) }, { assertTrue(SOSService.stopRemotely(app, "Anna")) })) {
            sim(true)
            shadowOf(app).grantPermissions(Manifest.permission.SEND_SMS, Manifest.permission.CALL_PHONE)
            val before = sentText()
            Robolectric.buildService(SOSService::class.java).create().startCommand(0, 1)
            waitFor("no alarm sent") { sentText() != before && sentText().orEmpty().startsWith(SOSService.SOS_MARKER) }
            val confirm = sms().lastSentTextMessageParams?.sentIntent ?: sms().lastSentMultipartTextMessageParams.sentIntents.last()
            assertEquals(SosStatus.Sending, SOSService.status.value)
            stop()
            val after = SOSService.status.value
            waitFor("nobody is told") { !sentText().orEmpty().startsWith(SOSService.SOS_MARKER) }
            try { confirm.send(app, Activity.RESULT_OK, null) } catch (_: android.app.PendingIntent.CanceledException) {}
            repeat(20) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(25) }
            assertEquals("the alarm goes on", after, SOSService.status.value)
            assertTrue("a call was made", generateSequence { shadowOf(app).nextStartedActivity }.none { it.action == android.content.Intent.ACTION_CALL })
            SOSService.clearStatus()
        }
    }

    /** "I'm safe" right after the countdown, before Android has started the service. */
    @Test fun stoppedBeforeItBegan() {
        sim(true)
        shadowOf(app).grantPermissions(Manifest.permission.SEND_SMS)
        SOSService.start(app)
        SOSService.imSafe(app)
        Robolectric.buildService(SOSService::class.java, shadowOf(app).nextStartedService).create().startCommand(0, 1)
        repeat(20) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(25) }
        assertEquals(null, sentText())
        assertEquals(SosStatus.Idle, SOSService.status.value)
        // The next one works again.
        SOSService.start(app)
        Robolectric.buildService(SOSService::class.java, shadowOf(app).nextStartedService).create().startCommand(0, 2)
        waitFor("no alarm sent") { sentText().orEmpty().startsWith(SOSService.SOS_MARKER) }
    }

    @Test fun nothingAllowedAndNoTelegramSaysThatHelpIsNotComing() {
        sim(true)
        assertEquals(SosStatus.Failed(SosFailure.SendFailed), alarm())
        assertEquals(null, sentText())
    }

    @Test fun noSimAndNoTelegramSaysThatHelpIsNotComing() {
        sim(false)
        assertEquals(SosStatus.Failed(SosFailure.NoSimNoTelegram), alarm())
    }
}
