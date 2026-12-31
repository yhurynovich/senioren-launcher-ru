package com.seniorenlauncher.remote

import android.graphics.Bitmap
import android.net.Uri
import android.telephony.TelephonyManager
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.AlarmEntry
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.receiver.ReceiverTest
import com.seniorenlauncher.util.ContactTile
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Contacts, alarms and blocked numbers from a distance. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListCommandsTest : ReceiverTest() {
    private val helper = "+31612345678"
    private val contacts get() = runBlocking { db.contactDao().getAllSync() }
    private fun contact(name: String) = contacts.single { it.name == name }

    @Before fun aPhoneWithAPin() {
        app.getSharedPreferences(SecureChannel.PREFS, 0).edit().clear().commit()
        app.getSharedPreferences("remote_commands", 0).edit().clear().commit()
        runBlocking { app.settingsRepository.setPinCode("4826") }
        sosContact(helper)
        shadowOf(app.getSystemService(TelephonyManager::class.java)).setSimCountryIso("nl")
    }

    private fun insert(name: String, number: String, sos: Boolean = false, order: Int = 0) =
        runBlocking { db.contactDao().insert(QuickContact(name = name, phoneNumber = number, isSosContact = sos, sortOrder = order)) }

    /** The answer to a plain SMS. */
    private fun reply(text: String): String {
        app.getSharedPreferences("remote_commands", 0).edit().clear().commit()
        sent.clear()
        runBlocking { RemoteCommands.handle(app, text, CommandSource.Sms(helper)) }
        waitUntil { sent.isNotEmpty() }
        return sent.last().second.removePrefix("Sionro Remote:\n")
    }
    /** As it goes over a safe way: encrypted or Telegram. */
    private fun safely(cmd: String, photo: (suspend () -> String?)? = null) =
        runBlocking { ListCommands.run(app, cmd, CommandSource.Telegram(1, 1, "31612345678", photo = photo))!!.last() }

    @Test fun theList() {
        val anna = insert("Anna Maria", "+31687654321", order = 2)
        val me = contact("TEST").id
        assertEquals("👥 Contacts: 2\n👤 $me 🆘 TEST: $helper\n👤 $anna Anna Maria: +31687654321", reply("#4826 #CONTACTS"))
        assertEquals("without the PIN: nothing", i18n(R.string.rc_pin_needed, "#CONTACTS"), reply("#CONTACTS"))
        assertTrue("only asking is no change on the phone", titles().none { it == i18n(R.string.remote_cmd_title) })
    }

    @Test fun aLongListTakesSeveralMessages() {
        for (i in 1..14) insert("P$i", "+3168000%04d".format(i), order = i)
        val pages = runBlocking { ListCommands.run(app, "#CONTACTEN", CommandSource.Sms(helper))!! }
        assertEquals(listOf("👥 Contacts: 15 (1/2)", "👥 Contacts: 15 (2/2)"), pages.map { it.lines()[0] })
        assertTrue("the last one with the other answers", "(2/2)" in reply("#4826 #CONTACTEN #GEBLOKKEERD") && "🚫" in sent.last().second)
        assertEquals(15, pages.sumOf { p -> p.lines().count { it.startsWith("👤") } })
    }

    @Test fun addingWithASpaceInTheName() {
        val answer = reply("#4826 #CONTACT Anna Maria +31687654321")
        val anna = contact("Anna Maria")
        assertEquals("✅ Contact added\n👤 ${anna.id} Anna Maria: +31687654321", answer)
        assertFalse(anna.isSosContact)
        assertTrue("at the end", anna.sortOrder > contact("TEST").sortOrder)
        assertTrue("the same number again", reply("#4826 #CONTACT Ann 06 87654321 ").startsWith("❌"))
        assertEquals(2, contacts.size)
        assertTrue(titles().any { it == i18n(R.string.remote_cmd_title) })
    }

    @Test fun nameAndNumber() {
        for ((text, expected) in listOf(
            "John 0611223344" to ("John" to "0611223344"), "Anna Maria +31 6 1234 5678" to ("Anna Maria" to "+31612345678"), "Room 12 +16135550199" to ("Room 12" to "+16135550199"),
            "Dr. Who (613) 555-0199" to ("Dr. Who" to "6135550199"), "Anna 613 555-0199" to ("Anna" to "6135550199"), "Room 12 0612345678" to ("Room 12" to "0612345678"), "Taxi 555" to ("Taxi" to "555"), "Anna" to null, "+31612345678" to null, "" to null, "Anna 12" to null
        )) assertEquals(text, expected, ListCommands.nameAndNumber(text))
    }

    @Test fun changingAndItsTileOnHome() {
        val id = insert("Anna", "+31687654321")
        runBlocking { app.settingsRepository.setAppMappings(mapOf("contact_1" to ContactTile("Anna", "0687654321").encode(), "mapped_1" to "org.example")) }
        assertEquals("✅ Contact changed\n👤 $id Anne: +31687654322", reply("#4826 #CONTACT_WIJZIG $id Anne +31687654322"))
        assertEquals(id, contact("Anne").id)
        val tiles = runBlocking { app.settingsRepository.settingsFlow.first() }.appMappings
        assertEquals(mapOf("contact_1" to ContactTile("Anne", "+31687654322").encode(), "mapped_1" to "org.example"), tiles)
        assertTrue(reply("#4826 #CONTACT_WIJZIG 999 Anne +31687654322").startsWith("❌"))
        assertTrue("somebody else's number", reply("#4826 #CONTACT_WIJZIG $id Anne $helper").startsWith("❌"))
    }

    @Test fun whoGetsTheSosOnlyOverASafeWay() {
        val id = insert("Anna", "+31687654321")
        val refused = i18n(R.string.rl_needs_safe_way)
        assertEquals(refused, reply("#4826 #CONTACT_SOS $id ON"))
        assertFalse(contact("Anna").isSosContact)
        assertEquals("✅ Contact changed\n👤 $id 🆘 Anna: +31687654321", safely("#CONTACT_SOS $id ON"))
        assertTrue(contact("Anna").isSosContact)

        assertEquals("another number would get the SOS", refused, reply("#4826 #CONTACT_WIJZIG $id Anna +31600000000"))
        assertTrue("another name is fine", reply("#4826 #CONTACT_WIJZIG $id Anne +31687654321").startsWith("✅"))
        safely("#CONTACT_SOS $id OFF")
        assertFalse(contact("Anne").isSosContact)
        assertTrue(safely("#CONTACT_SOS $id").startsWith("❌"))
    }

    @Test fun oneSosContactAlwaysStays() {
        val me = contact("TEST").id
        val last = i18n(R.string.rl_last_sos)
        assertEquals(last, safely("#CONTACT_SOS $me OFF"))
        assertEquals(last, reply("#4826 #CONTACT_WEG $me"))
        assertEquals(last, reply("#4826 #VERWIJDER_CONTACT TEST"))
        assertTrue(contact("TEST").isSosContact)
        insert("Anna", "+31687654321", sos = true)
        assertEquals("🗑️ 👤 $me: TEST", safely("#CONTACT_WEG $me"))
    }

    @Test fun removingAndMoving() {
        val a = insert("A", "+31680000001"); val b = insert("B", "+31680000002"); val me = contact("TEST").id
        assertEquals("↕️ $b: 1", reply("#4826 #CONTACT_PLAATS $b 1"))
        assertEquals(listOf(b, me, a), contacts.map { it.id })
        assertEquals("↕️ $b: 3", reply("#4826 #CONTACT_PLAATS $b 99"))
        assertEquals("🗑️ 👤 $a: A", reply("#4826 #CONTACT_WEG $a"))
        assertEquals(listOf(me, b), contacts.map { it.id })
    }

    @Test fun aPhotoOverTelegram() {
        val id = insert("Anna", "+31687654321")
        val picture = File(app.cacheDir, "photo.jpg")
        picture.outputStream().use { Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it) }
        assertEquals("✅ Contact changed\n👤 $id 📷 Anna: +31687654321", safely("#CONTACT_FOTO $id") { picture.path })
        val first = File(Uri.parse(contact("Anna").photoUri).path!!)
        assertTrue(first.exists() && first.length() < 200_000)
        Thread.sleep(5)
        safely("#CONTACT_FOTO $id") { picture.path }
        assertFalse("the old one is gone", first.exists())
        assertNotNull(contact("Anna").photoUri)
        assertTrue("not a picture", safely("#CONTACT_FOTO $id") { "/nothing.jpg" }.startsWith("❌"))
        assertTrue("by SMS there is none", reply("#4826 #CONTACT_PHOTO $id").startsWith("❌"))
        assertNotNull(contact("Anna").photoUri)
        reply("#4826 #CONTACT_FOTO $id OFF")
        assertNull(contact("Anna").photoUri)
        assertEquals(0, File(app.filesDir, "contact_photos").list()!!.size)
    }

    @Test fun listingAndRemovingAlarms() {
        assertTrue(Regex("✅ Alarm at 8:30 \\(Pills\\) \\[\\d+]").matches(reply("#4826 #WEKKER 08:30 Pills")))
        val alarm = runBlocking { db.alarmDao().insert(AlarmEntry(hour = 7, minute = 5, label = "Up\n(early)", daysOfWeek = "1")) }
        val list = reply("#ALARMS").lines()
        assertEquals("⏰ Alarms:", list[0])
        assertEquals("7:05 (Up (early)) [$alarm]", list[1])
        assertEquals("🗑️ ⏰ $alarm: 7:05", reply("#4826 #WEKKER_WEG $alarm"))
        assertEquals(i18n(R.string.rl_no_alarm), reply("#4826 #REMOVE_ALARM $alarm"))
        assertEquals(1, runBlocking { db.alarmDao().getAllSync() }.size)
    }

    @Test fun blockedNumbers() {
        assertEquals("✅ Number +31612340000 blocked\n⛔ +31612340000", reply("#4826 #BLOCK +31 612340000"))
        assertEquals("🚫 Blocked numbers: 1\n⛔ +31612340000", reply("#4826 #BLOCKED"))
        assertEquals("🗑️ ⛔ +31612340000", reply("#4826 #UNBLOCK 0612340000"))
        assertEquals("🚫 Blocked numbers: 0", reply("#4826 #GEBLOKKEERD"))
        assertEquals(i18n(R.string.rl_not_blocked), reply("#4826 #DEBLOKKEER 0612340000"))
    }
}
