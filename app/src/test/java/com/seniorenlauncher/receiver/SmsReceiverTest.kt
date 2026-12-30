package com.seniorenlauncher.receiver

import android.app.Notification
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import com.seniorenlauncher.R
import com.seniorenlauncher.util.CaregiverAlarm
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.Robolectric
import java.io.ByteArrayOutputStream

/** An SMS that comes in: shown and kept, or a command, or another phone's SOS. */
class SmsReceiverTest : ReceiverTest() {
    /** What the launcher puts in the phone's list of messages. */
    class Inbox : ContentProvider() {
        override fun onCreate() = true
        override fun insert(uri: Uri, values: ContentValues?): Uri { values?.let { kept += it.getAsString(Telephony.Sms.ADDRESS) to it.getAsString(Telephony.Sms.BODY) }; return uri }
        override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?): Cursor? = null
        override fun getType(uri: Uri): String? = null
        override fun delete(u: Uri, s: String?, a: Array<String>?) = 0
        override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
        companion object { val kept = mutableListOf<Pair<String, String>>() }
    }

    @Before fun inbox() { Inbox.kept.clear(); Robolectric.setupContentProvider(Inbox::class.java, "sms") }
    @After fun quiet() = CaregiverAlarm.stop(app)

    /** An SMS as the network delivers it (GSM 03.40, text in UCS-2). */
    private fun pdu(from: String, text: String) = ByteArrayOutputStream().apply {
        val digits = from.filter { it.isDigit() }
        write(0); write(0x04); write(digits.length); write(0x91)
        (if (digits.length % 2 == 0) digits else digits + "F").chunked(2).forEach { write((it[1].digitToInt(16) shl 4) or it[0].digitToInt(16)) }
        write(0); write(0x08)
        write(byteArrayOf(0x62, 0x21, 0x92.toByte(), 0x71, 0x00, 0x00, 0x00))
        val body = text.toByteArray(Charsets.UTF_16BE); write(body.size); write(body)
    }.toByteArray()

    private fun receive(from: String, text: String, action: String = Telephony.Sms.Intents.SMS_DELIVER_ACTION, until: () -> Boolean = { false }) =
        deliver(SmsReceiver::class.java, Intent(action).putExtra("pdus", arrayOf<Any>(pdu(from, text))).putExtra("format", "3gpp"), until)

    private val family = "+31612345678"
    private val stranger = "+31687654321"

    @Test fun aMessageIsShownAndKept() {
        receive(family, "Dag mama 👋") { notifications().isNotEmpty() }
        val n = notifications().single()
        assertEquals("Dag mama 👋", n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(listOf(family to "Dag mama 👋"), Inbox.kept)
        assertTrue("no answer", sent.isEmpty())
    }

    @Test fun aCommandFromAnSosContactIsAnswered() {
        sosContact(family)
        receive(family, "#STATUS") { sent.isNotEmpty() }
        assertEquals(family, sent.single().first)
        assertTrue(sent.single().second.startsWith("Sionro Remote:"))
        assertTrue(sent.single().second.contains("🔋"))
        assertTrue("not shown to the senior as a message", notifications().none { it.extras.getCharSequence(Notification.EXTRA_TEXT)?.contains("#STATUS") == true })
    }

    /** Nanny shows the info lines only as long as they start with one of these three emoji. */
    @Test fun infoTellsWhichLauncherIsInstalled() {
        sosContact(family)
        receive(family, "#INFO_PLUS") { sent.isNotEmpty() }
        val lines = sent.single().second.lines().dropWhile { !it.startsWith("ℹ️") }.drop(1)
        assertTrue("$lines", lines.all { it.startsWith("🔋") || it.startsWith("💾") || it.startsWith("📱") })
        assertTrue("$lines", lines.last().endsWith(" " + com.seniorenlauncher.BuildConfig.VERSION_NAME))
    }

    /** The permission alone is not enough: "SMS: OK" on a phone without a SIM card is wrong. */
    @Test fun thePrivacyReportTellsWhatReallyWorks() {
        sosContact(family)
        shadowOf(app).grantPermissions(android.Manifest.permission.RECEIVE_SMS, android.Manifest.permission.CALL_PHONE)
        fun report(): List<String> {
            sent.clear()
            receive(family, "#PRIVACY") { sent.isNotEmpty() }
            return sent.single().second.lines().dropWhile { !it.startsWith("🛡️") }.drop(1)
        }
        val withSim = report()
        assertTrue("$withSim", "📩 SMS: OK" in withSim && "📞 Calls: OK" in withSim)
        assertTrue("not signed in: $withSim", "📩 Telegram: NO" in withSim)
        assertTrue("$withSim", withSim.all { it.startsWith("📍") || it.startsWith("📩") || it.startsWith("📞") })

        shadowOf(app.getSystemService(android.telephony.TelephonyManager::class.java)).setSimState(android.telephony.TelephonyManager.SIM_STATE_ABSENT)
        val without = report()
        assertTrue("$without", "📩 SMS: no SIM card" in without && "📞 Calls: no SIM card" in without)
    }

    @Test fun aCommandFromAStrangerGetsNoAnswer() {
        sosContact(family)
        receive(stranger, "#WAAR")
        assertTrue(sent.isEmpty())
    }

    @Test fun thePinIsNeverKeptReadable() {
        runBlocking { app.settingsRepository.setPinCode("4826") }
        sosContact(family)
        receive(family, "#4826 #SLOT ON") { sent.isNotEmpty() }
        assertEquals(listOf(family to "#**** #SLOT ON"), Inbox.kept)
        assertTrue(runBlocking { app.settingsRepository.pinMatches("4826") })
    }

    @Test fun aWrongPinChangesNothing() {
        runBlocking { app.settingsRepository.setPinCode("4826") }
        sosContact(family)
        receive(family, "#1111 #SOS_BALK OFF") { sent.isNotEmpty() }
        assertTrue(sent.single().second.contains(i18n(R.string.rc_pin_wrong)))
    }

    // ---- a caregiver's phone: the senior's SOS

    @Test fun anSosFromAKnownNumberSoundsTheAlarm() {
        sosContact(family)
        receive(family, "🆘 HELP https://www.google.com/maps?q=52.1,4.3", Telephony.Sms.Intents.SMS_RECEIVED_ACTION) { CaregiverAlarm.alert.value != null }
        val alert = CaregiverAlarm.alert.value
        assertNotNull(alert)
        assertEquals(family, alert!!.number)
        assertEquals("https://www.google.com/maps?q=52.1,4.3", alert.mapUrl)
        CaregiverAlarm.stop(app)
        assertNull(CaregiverAlarm.alert.value)
    }

    @Test fun anSosFromAStrangerDoesNot() {
        sosContact(family)
        receive(stranger, "🆘 HELP", Telephony.Sms.Intents.SMS_RECEIVED_ACTION)
        assertNull(CaregiverAlarm.alert.value)
    }

    @Test fun anOrdinaryMessageIsNoAlarmAndIsHandledOnce() {
        sosContact(family)
        receive(family, "Hello", Telephony.Sms.Intents.SMS_RECEIVED_ACTION)
        assertNull(CaregiverAlarm.alert.value)
        assertTrue("only SMS_DELIVER shows it", notifications().isEmpty())
        assertFalse(Inbox.kept.any())
    }
}
