package com.seniorenlauncher.ui

import android.telecom.Call
import android.telephony.TelephonyManager
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.AppSettings
import com.seniorenlauncher.data.model.BlockedNumber
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.service.FakeTelecom
import com.seniorenlauncher.service.SeniorInCallService
import com.seniorenlauncher.ui.screens.IncomingCallScreen
import com.seniorenlauncher.ui.screens.RadioViewModel
import com.seniorenlauncher.ui.screens.SettingsViewModel
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController

/** Phone calls from Telecom to the call screen: the filter, a second caller, and Back. */
class PhoneCallTest : UiTest() {
    private lateinit var service: ServiceController<SeniorInCallService>
    private lateinit var telecom: FakeTelecom
    private val current get() = SeniorInCallService.currentCall.value

    @Before fun start() {
        lang("en")
        noServices()
        runBlocking { LauncherApp.instance.settingsRepository.updateSettings { AppSettings() } } // they outlive a test
        shadowOf(LauncherApp.instance.getSystemService(TelephonyManager::class.java)).setSimCountryIso("us")
        service = Robolectric.buildService(SeniorInCallService::class.java).create()
        telecom = FakeTelecom(service.get())
    }

    @After fun stop() { service.destroy() }

    private fun settle(what: String, done: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!done()) {
            assertTrue("no $what: asked=${telecom.asked}", System.currentTimeMillis() < end)
            rule.waitForIdle()
            Thread.sleep(10)
        }
        rule.waitForIdle()
    }

    private fun filterOn() = runBlocking {
        val app = LauncherApp.instance
        app.settingsRepository.updateSettings { it.copy(scamProtectionEnabled = true) }
        app.database.contactDao().insert(QuickContact(name = "Anna", phoneNumber = "(202) 555-0143", isSosContact = true))
    }

    @Test fun familyGetsThroughTheFilterAndAStrangerDoesNot() {
        filterOn()
        val anna = telecom.add("anna", "+12025550143", Call.STATE_RINGING)
        settle("Anna on screen") { current == anna }

        telecom.add("spam", "+12025550199", Call.STATE_RINGING)
        settle("rejected stranger") { "rejectCall spam" in telecom.asked }
        telecom.end("spam")
        rule.waitForIdle()
        assertEquals("the stranger didn't disturb Anna's call", anna, current)
        assertFalse("rejectCall anna" in telecom.asked)
    }

    @Test fun aNumberTheSeniorDialsIsNotFiltered() {
        filterOn()
        val call = telecom.add("911", "911", Call.STATE_DIALING)
        assertEquals("the call screen is there at once", call, current)
        assertTrue(telecom.asked.isEmpty())
    }

    @Test fun aBlockedNumberIsRejectedAndAHiddenOneRings() {
        runBlocking { LauncherApp.instance.database.blockedDao().insert(BlockedNumber(phoneNumber = "2025550143")) }
        telecom.add("blocked", "+12025550143", Call.STATE_RINGING)
        settle("rejected call") { "rejectCall blocked" in telecom.asked }
        telecom.end("blocked")
        val hidden = telecom.add("hidden", null, Call.STATE_RINGING)
        settle("hidden number on screen") { current == hidden }
    }

    @Test fun aSecondCallerDoesNotLoseTheFirstCall() {
        val anna = telecom.add("anna", "+12025550143", Call.STATE_RINGING)
        settle("Anna on screen") { current == anna }
        telecom.change("anna", Call.STATE_ACTIVE)
        var closed = false
        rule.setContent { SeniorenLauncherTheme { IncomingCallScreen(onEnd = { closed = true }) } }
        rule.onNodeWithText(i18n(R.string.ophangen)).assertExists()

        val bob = telecom.add("bob", "+12025550177", Call.STATE_RINGING)
        settle("Bob on screen") { current == bob }
        rule.onNodeWithText(i18n(R.string.opnemen)).assertExists()
        shot("call-second")
        telecom.change("anna", Call.STATE_HOLDING)
        telecom.change("bob", Call.STATE_ACTIVE)
        telecom.end("bob")
        rule.waitForIdle()
        assertEquals(anna, current)
        assertTrue("Anna is taken off hold: ${telecom.asked}", "unholdCall anna" in telecom.asked)
        telecom.change("anna", Call.STATE_ACTIVE)
        assertFalse(closed)

        rule.onNodeWithText(i18n(R.string.ophangen)).performClick()
        assertTrue("Hang up is for Anna", "disconnectCall anna" in telecom.asked)
        telecom.end("anna")
        rule.waitForIdle()
        assertNull(current)
        assertTrue("no call left: the screen closes", closed)
        assertEquals(true, SeniorInCallService.lastCallEnd.value?.answered)
    }

    @Test fun backDoesNotCloseTheCallScreen() {
        val models = ViewModelProvider(rule.activity)
        val settings = models[SettingsViewModel::class.java]
        val radio = models[RadioViewModel::class.java]
        telecom.add("anna", "+12025550143", Call.STATE_DIALING)
        telecom.change("anna", Call.STATE_ACTIVE)
        rule.setContent { SeniorenLauncherTheme { AppNavigation(settings, radio, initialIncomingCall = true) } }
        rule.waitForIdle()
        rule.onNodeWithText(i18n(R.string.ophangen)).assertExists()

        systemBack()
        rule.onNodeWithText(i18n(R.string.ophangen)).assertExists()
        assertFalse(rule.activity.isFinishing)

        telecom.end("anna")
        rule.waitForIdle()
        assertTrue("home after the call", onHome())
    }
}
