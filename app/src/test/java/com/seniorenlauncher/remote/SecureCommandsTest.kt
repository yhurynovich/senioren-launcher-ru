package com.seniorenlauncher.remote

import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.receiver.ReceiverTest
import com.seniorenlauncher.util.RemoteCommandGuard
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Encrypted commands, commands typed by hand, and what someone who fakes SMS senders can and can't do. */
class SecureCommandsTest : ReceiverTest() {
    private val family = "+31612345678"
    private val sister = "+31687654321"

    @Before fun aPhoneWithAPin() {
        app.getSharedPreferences(SecureChannel.PREFS, 0).edit().clear().commit()
        app.getSharedPreferences("remote_commands", 0).edit().clear().commit()
        runBlocking { app.settingsRepository.setPinCode("4826") }
        sosContact(family); sosContact(sister)
    }

    /** Sends [text] as an SMS; the reply, or null. */
    private fun sms(text: String, from: String = family): String? {
        sent.clear()
        runBlocking { RemoteCommands.handle(app, text, CommandSource.Sms(from)) }
        repeat(5) { waitUntil { true } }
        return sent.lastOrNull()?.also { assertEquals(from, it.first) }?.second
    }
    private fun payload(reply: String?) = reply!!.removePrefix("Sionro Remote:").trim()
    private val scamFilter get() = runBlocking { app.settingsRepository.settingsFlow.first().scamProtectionEnabled }

    /** The Nanny's side. */
    private inner class Nanny(val from: String = family, pin: String = "4826") {
        val own = PairCrypto.newKeyPair()
        val launcher = PairCrypto.keyPayload(payload(sms("#KEY", from)))!!
        val keys = PairCrypto.agree(own.privateKey, launcher, own.publicKey, launcher)!!
        val request = PairCrypto.keyMessage(own.publicKey + PairCrypto.seal(keys.toLauncher, keys.id, 1, pin))
        val answer = sms(request, from)
        var number = 1000L
        fun seal(text: String) = PairCrypto.sealedMessage(PairCrypto.seal(keys.toLauncher, keys.id, ++number, text))
        fun open(reply: String?) = PairCrypto.open(keys.toNanny, PairCrypto.sealedPayload(payload(reply))!!)?.text
        fun command(text: String) = open(sms(seal(text), from))
    }

    @Test fun connectingAndCommands() {
        val nanny = Nanny()
        assertEquals("#KEY OK", nanny.open(nanny.answer))
        val c = SecureChannel.connections(app).single()
        assertEquals(family, c.number)
        assertEquals("the same code on both phones", nanny.keys.code, c.code)

        assertTrue(nanny.command("#STATUS")!!.startsWith("Sionro Remote:\n"))
        nanny.command("#4826 #VEILIG ON")
        assertTrue(scamFilter)
        val raw = sms(nanny.seal("#WEKKERS_LIJST"))!!
        assertTrue(raw, RemoteCommands.isSecretReply(raw) && "⏰" !in raw)
        assertTrue("the PIN is still needed", nanny.command("#VEILIG OFF")!!.contains("🔒"))
        assertTrue("and must be right", nanny.command("#1111 #VEILIG OFF")!!.contains(i18n(R.string.rc_pin_wrong)))
        assertTrue(scamFilter)
    }

    @Test fun commandsTypedByHandKeepWorking() {
        Nanny()
        assertTrue(sms("#STATUS")!!.contains("🔋"))
        sms("#4826 #VEILIG ON")
        assertTrue(scamFilter)
    }

    @Test fun aMessageCountsOnce() {
        val nanny = Nanny()
        val on = nanny.seal("#4826 #VEILIG ON")
        assertNotNull(sms(on))
        nanny.command("#4826 #VEILIG OFF")
        assertNull("sent again by someone else", sms(on))
        assertFalse(scamFilter)
        assertEquals("the same request again: its answer was lost", "#KEY OK", nanny.open(sms(nanny.request)))
        assertNull("and that opens no door for old messages", sms(on))
    }

    @Test fun withoutThePinThereIsNoConnection() {
        assertTrue(Nanny(pin = "1111").answer!!.contains(i18n(R.string.rc_pin_wrong)))
        assertTrue(SecureChannel.connections(app).isEmpty())
        runBlocking { RemoteCommands.handle(app, "#KEY", CommandSource.Sms("+31600000000")) }
        waitUntil { true }
        assertTrue("strangers get no answer", sent.none { it.first == "+31600000000" })
    }

    @Test fun aRemovedConnectionStaysRemoved() {
        val nanny = Nanny()
        SecureChannel.remove(app, nanny.keys.id)
        assertEquals(PairCrypto.UNKNOWN, payload(sms(nanny.seal("#STATUS"))))
        assertEquals(PairCrypto.UNKNOWN, payload(sms(nanny.request)))
        assertTrue(SecureChannel.connections(app).isEmpty())
        assertEquals("connecting anew works", "#KEY OK", Nanny().let { it.open(it.answer) })
    }

    @Test fun threePhonesPerContact() {
        val nannies = List(4) { Nanny().also { Thread.sleep(5) } }
        val other = Nanny(sister)
        assertEquals((nannies.drop(1) + other).map { it.keys.id }.toSet(), SecureChannel.connections(app).map { it.id }.toSet())
    }

    // ---- faked SMS

    @Test fun fakedWrongPinsStopOnlyPlainSms() {
        val nanny = Nanny()
        repeat(3) { sms("#1111 #SLOT ON") }
        assertTrue(sms("#4826 #VEILIG ON", sister)!!.contains(i18n(R.string.rc_pin_locked)))
        val telegram = CommandSource.Telegram(7, 7, "31612345678")
        assertFalse("Telegram", RemoteCommandGuard.isLockedOut(app, telegram))
        nanny.command("#4826 #VEILIG ON")
        assertTrue("encrypted commands go on", scamFilter)
        repeat(3) { RemoteCommandGuard.wrongPin(app, telegram) }
        assertTrue(RemoteCommandGuard.isLockedOut(app, telegram))
        assertFalse("another person on Telegram", RemoteCommandGuard.isLockedOut(app, CommandSource.Telegram(8, 8, "31687654321")))
    }

    @Test fun aFloodStopsOnlyThatSender() {
        val nanny = Nanny()
        repeat(25) { sms("#STAPPEN") }
        assertNull(sms("#STATUS"))
        assertNotNull(sms("#STATUS", sister))
        assertNotNull(nanny.command("#STATUS"))
        assertTrue(RemoteCommandGuard.allowMessage(app, CommandSource.Telegram(7, 7, "31612345678")))
    }

    // ---- the PIN and contacts

    @Test fun noPinStaysReadable() {
        for (name in listOf("#PIN", "#NIP", "#pin", "# PIN", "#PIN:", "#PIN  "))
            assertEquals("#**** $name ****", RemoteCommands.redactPin("#4826 $name 7391"))
        assertEquals("#****#PIN****", RemoteCommands.redactPin("#4826#PIN7391"))
        assertEquals("#**** #PINGUIN 7391", RemoteCommands.redactPin("#4826 #PINGUIN 7391"))
        assertEquals("#CONTACT Anna 0612345678", RemoteCommands.redactPin("#CONTACT Anna 0612345678"))
    }

    @Test fun aWeakPinIsRefusedFromADistanceToo() {
        for (weak in listOf("1234", "0000")) assertTrue(sms("#4826 #PIN $weak")!!.contains(i18n(R.string.pin_weak)))
        assertTrue(runBlocking { app.settingsRepository.pinMatches("4826") })
        assertTrue(sms("#4826 #PIN 7391")!!.contains("🔑"))
        assertTrue(runBlocking { app.settingsRepository.pinMatches("7391") })
    }

    @Test fun deletingAContactNeedsAName() {
        runBlocking { db.contactDao().insert(QuickContact(name = "Anna", phoneNumber = "+31611111111")) }
        val before = runBlocking { db.contactDao().getAllSync().size }
        for (c in listOf("#DELETE_CONTACT", "#VERWIJDER_CONTACT ", "#BORRAR_CONTACTO  "))
            assertTrue(sms("#4826 $c")!!.contains(i18n(R.string.rc_delete_contact_usage)))
        assertEquals(before, runBlocking { db.contactDao().getAllSync().size })
        assertTrue(sms("#4826 #DELETE_CONTACT ann")!!.contains(i18n(R.string.rc_contact_deleted, "Anna")))
        assertEquals(before - 1, runBlocking { db.contactDao().getAllSync().size })
    }
}
