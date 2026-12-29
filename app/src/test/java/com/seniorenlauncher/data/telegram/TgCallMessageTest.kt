package com.seniorenlauncher.data.telegram

import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.util.Clock
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.Str
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Calls used to show as "[Photo or file]" in the chat. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TgCallMessageTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()
    private val phoneLanguage = Locale.getDefault()

    @After fun restore() = Locale.setDefault(phoneLanguage)

    private fun language(lang: String) {
        LocaleHelper.save(LauncherApp.instance, lang)
        Str.refresh(LauncherApp.instance)
    }

    private fun text(reason: String, outgoing: Boolean, seconds: Int = 0, video: Boolean = false) = TgCallMessage.text(
        JSONObject("""{"@type":"messageCall","is_video":$video,"discard_reason":{"@type":"callDiscardReason$reason"},"duration":$seconds}"""), outgoing)

    @Test fun whatBecameOfACall() {
        language("en")
        assertEquals("📞 Outgoing call, 0:07", text("HungUp", outgoing = true, seconds = 7))
        assertEquals("📞 Incoming call, 12:05", text("Disconnected", outgoing = false, seconds = 725))
        assertEquals("📹 Incoming call, 1:00", text("HungUp", outgoing = false, seconds = 60, video = true))
        assertEquals("📞 Missed call", text("Missed", outgoing = false))
        assertEquals("📞 No answer", text("Missed", outgoing = true))
        assertEquals("📞 Call declined", text("Declined", outgoing = false))
        assertEquals("📞 Busy", text("Declined", outgoing = true))
        language("ru")
        assertEquals("📞 Пропущенный звонок", text("Missed", outgoing = false))
    }

    /** Android puts the default language back to the phone's: times and dates must stay in the launcher's. */
    @Test fun timesStayInTheLaunchersLanguage() {
        language("ru")
        Locale.setDefault(Locale.UK)
        assertEquals("ru", Str.language().language)
        assertEquals("декабря", java.text.SimpleDateFormat("d MMMM", Str.language()).format(java.util.Date(126, 11, 29)).substringAfter(' '))
        language("en")
        Locale.setDefault(Locale.UK)
        if (!Clock.is24h()) assertEquals("2:05 PM", Clock.format(14, 5))
    }
}
