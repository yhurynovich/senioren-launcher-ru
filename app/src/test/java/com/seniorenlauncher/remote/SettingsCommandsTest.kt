package com.seniorenlauncher.remote

import com.seniorenlauncher.R
import com.seniorenlauncher.mayChangeSettings
import com.seniorenlauncher.receiver.ReceiverTest
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Fall detection, the battery SMS and the Home lock switched from the Nanny, and what #STATUS says about them. */
class SettingsCommandsTest : ReceiverTest() {
    private val settings get() = runBlocking { app.settingsRepository.settingsFlow.first() }

    @Before fun aPhoneWithAPin() {
        app.getSharedPreferences(SecureChannel.PREFS, 0).edit().clear().commit()
        app.getSharedPreferences("remote_commands", 0).edit().clear().commit()
        runBlocking { app.settingsRepository.setPinCode("4826") }
        sosContact("+31612345678")
    }

    private fun reply(text: String): String {
        sent.clear()
        runBlocking { RemoteCommands.handle(app, text, CommandSource.Sms("+31612345678")) }
        repeat(5) { waitUntil { true } }
        return sent.last().second
    }
    private fun line(reply: String, emoji: String) = reply.lines().single { emoji in it }.trim()

    @Test fun fallDetectionAndItsSeconds() {
        val on = line(reply("#4826 #VAL ON 60"), "🩹")
        assertTrue(settings.fallDetectionEnabled)
        assertEquals(60, settings.fallSeconds)
        assertTrue("on, but not allowed on this phone: $on", on.startsWith("🩹 Fall detection: ⚠️ ") && "60 s" in on && i18n(R.string.rc_fall_no_permission) in on)

        assertTrue("60 s" in line(reply("#4826 #FALL OFF"), "🩹"))
        assertFalse(settings.fallDetectionEnabled)
        reply("#4826 #VAL 20")
        assertEquals("only the seconds", false to 20, settings.fallDetectionEnabled to settings.fallSeconds)
    }

    @Test fun secondsStayWithinTheRange() {
        for ((asked, kept) in listOf(5 to 10, 500 to 120, 45 to 45)) {
            assertTrue("$kept s" in line(reply("#4826 #VAL $asked"), "🩹"))
            assertEquals(kept, settings.fallSeconds)
        }
        reply("#4826 #VAL maybe")
        assertEquals("only what is asked for", false to 45, settings.fallDetectionEnabled to settings.fallSeconds)
    }

    @Test fun batterySmsAndHomeLock() {
        val before = settings.batteryAlertEnabled
        assertTrue("📨 Battery SMS: 🚫" in reply("#4826 #ACCU OFF"))
        assertFalse(settings.batteryAlertEnabled)
        assertTrue("📨 Battery SMS: ✅" in reply("#4826 #battery_sms on"))
        assertTrue(settings.batteryAlertEnabled && before)
        assertTrue("🏠 Home locked: ✅" in reply("#4826 #LOCK_HOME ON"))
        assertTrue(settings.homeLocked)
        assertTrue("🏠 Home locked: 🚫" in reply("#4826 #HOME_SLOT OFF"))
        assertFalse(settings.homeLocked)
    }

    @Test fun stoppingAnSos() {
        assertTrue(i18n(R.string.rc_sos_none) in reply("#4826 #SOS_STOP"))
        com.seniorenlauncher.service.SOSService.start(app)
        try {
            assertTrue("PIN" in reply("#SOS_STOP"))
            assertTrue("without the PIN it goes on", com.seniorenlauncher.service.SOSService.isActive())
            for (name in listOf("#SOS_STOP", "#stop_sos", "#arrêter_sos", "#parar_sos")) {
                com.seniorenlauncher.service.SOSService.start(app)
                assertTrue(name, i18n(R.string.rc_sos_stopped) in reply("#4826 $name"))
                assertTrue(com.seniorenlauncher.service.SOSService.status.value is com.seniorenlauncher.service.SosStatus.Stopped)
            }
        } finally { com.seniorenlauncher.service.SOSService.clearStatus() }
    }

    @Test fun nothingChangesWithoutThePin() {
        for (command in listOf("#VAL ON", "#ACCU OFF", "#HOME_SLOT ON", "#1111 #HOME_SLOT ON")) assertTrue(command, reply(command).contains(Regex("🔒|PIN")))
        assertFalse(settings.fallDetectionEnabled || settings.homeLocked)
        assertTrue(settings.batteryAlertEnabled)
    }

    @Test fun statusReportsTheSettingsTheNannyShows() {
        val status = reply("#STATUS")
        assertTrue(status, Regex("🎵 Media: \\d+/\\d+").matches(line(status, "🎵")))
        assertTrue(line(status, "🔆"), line(status, "🔆").startsWith("🔆 Brightness: "))
        assertEquals("🔠 Text size: 2/5", line(status, "🔠").replace("1/5", "2/5"))
        assertTrue(line(status, "🩹").startsWith("🩹 Fall detection: 🚫") && line(status, "🩹").endsWith("30 s"))
        assertTrue(line(status, "📨").startsWith("📨 Battery SMS: ✅"))
        assertTrue(line(status, "🏠").startsWith("🏠 Home locked: 🚫"))
    }

    @Test fun volumeBrightnessAndTextSizeAnswerWithTheSameLines() {
        assertTrue(Regex("✅ 🎵 Media: \\d+/\\d+").containsMatchIn(reply("#4826 #VOLUME_MEDIA 5")))
        assertTrue("✅ 🔠 Text size: 4/5" in reply("#4826 #LETTER 4"))
    }

    private fun brightness(value: Int? = null): Int {
        if (value != null) android.provider.Settings.System.putInt(app.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, value)
        return android.provider.Settings.System.getInt(app.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS)
    }

    @Test fun withoutThePermissionTheRealBrightnessIsReported() {
        mayChangeSettings(app, false)
        brightness(51)
        for (command in listOf("#4826 #HELDER 9", "#4826 #SCHERM_TIJD 5")) {
            val refused = reply(command)
            assertTrue(refused, "❌ Not allowed" in refused && "✅" !in refused)
            assertTrue(refused, line(refused, "⚙️").startsWith("⚙️ Brightness and screen timeout: 🚫"))
            assertEquals("🔆 Brightness: 2/10", line(refused, "🔆"))
        }
        assertEquals("not changed", 51, brightness())
        assertTrue("🚫" in line(reply("#STATUS"), "⚙️"))
    }

    @Test fun withThePermissionTheBrightnessChanges() {
        mayChangeSettings(app, true)
        brightness(51)
        val automatic = android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE
        android.provider.Settings.System.putInt(app.contentResolver, automatic, 1)
        assertTrue("✅ 🔆 Brightness: 9/10" in reply("#4826 #HELDER 9"))
        assertEquals(229, brightness())
        assertEquals("automatic brightness is left alone", 1, android.provider.Settings.System.getInt(app.contentResolver, automatic))
        reply("#4826 #SCHERM_TIJD 5")
        assertEquals(300_000, android.provider.Settings.System.getInt(app.contentResolver, android.provider.Settings.System.SCREEN_OFF_TIMEOUT))
        assertTrue(line(reply("#STATUS"), "⚙️").endsWith("✅"))
        mayChangeSettings(app, false)
    }

    @Test fun theNewCommandsInFrenchAndSpanish() {
        assertEquals("#VAL ON 30", CommandAliases.canonical("#chute ON 30"))
        assertEquals("#VAL ON", CommandAliases.canonical("#caída ON"))
        assertEquals("#ACCU OFF", CommandAliases.canonical("#sms_batería OFF"))
        assertEquals("#HOME_SLOT ON", CommandAliases.canonical("#verrou_accueil ON"))
        assertEquals("#HOME_SLOT ON", CommandAliases.canonical("#bloqueo_inicio ON"))
    }
}
