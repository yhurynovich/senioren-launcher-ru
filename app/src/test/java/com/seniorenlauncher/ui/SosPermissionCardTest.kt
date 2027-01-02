package com.seniorenlauncher.ui

import android.Manifest
import android.telephony.TelephonyManager
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.home.SosPermissionCard
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.PermissionUtils
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Home warns while an SOS may not use everything it could. */
class SosPermissionCardTest : UiTest() {
    private val location = Manifest.permission.ACCESS_FINE_LOCATION
    private val sms = Manifest.permission.SEND_SMS
    private val call = Manifest.permission.CALL_PHONE

    private fun allow(vararg p: String) = shadowOf(LauncherApp.instance).run { denyPermissions(location, sms, call); grantPermissions(*p) }
    private fun missing(sim: Boolean) = PermissionUtils.missingForSos(LauncherApp.instance, sim)

    @Test fun whatIsMissing() {
        allow()
        assertEquals(listOf(location, sms, call), missing(sim = true))
        assertEquals("without a SIM card SMS and calls don't matter", listOf(location), missing(sim = false))
        allow(location)
        assertEquals(listOf(sms, call), missing(sim = true))
        assertEquals(emptyList<String>(), missing(sim = false))
        allow(location, sms, call)
        assertEquals(emptyList<String>(), missing(sim = true))
    }

    private fun home(sim: Boolean) {
        shadowOf(LauncherApp.instance.getSystemService(TelephonyManager::class.java))
            .setSimState(if (sim) TelephonyManager.SIM_STATE_READY else TelephonyManager.SIM_STATE_ABSENT)
        launcher()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("CALL").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun homeSaysWhatIsMissing() {
        allow(location)
        home(sim = true)
        rule.onNodeWithText(i18n(R.string.sos_perm_title)).assertExists()
        rule.onNodeWithText(i18n(R.string.sos_perm_text, "SMS, calling")).assertExists()
        shot("home-sos-permission")
    }

    @Test fun nothingOnHomeWhenAllIsWell() {
        allow(location, sms, call)
        home(sim = true)
        rule.onNodeWithText(i18n(R.string.sos_perm_title)).assertDoesNotExist()
    }

    @Test fun nothingOnHomeAboutSmsWithoutASimCard() {
        allow(location)
        home(sim = false)
        rule.onNodeWithText(i18n(R.string.sos_perm_title)).assertDoesNotExist()
    }

    @Test @Config(qualifiers = "w320dp-h480dp-xhdpi") fun readableOnASmallPhoneWithLargeText() = readable(24, details = false)
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun readableWithTheLargestText() = readable(36, details = false)
    @Test @Config(qualifiers = "w411dp-h900dp-xhdpi") fun readableWithTheDetails() = readable(18, details = true)

    /** Without much room only the title is shown: the tiles need the rest. */
    private fun readable(size: Int, details: Boolean) {
        allow()
        val language = mutableStateOf("en")
        lang("en")
        rule.setContent { SeniorenLauncherTheme(fontSize = size) { key(language.value) { SosPermissionCard() } } }
        for (code in LocaleHelper.SUPPORTED.keys) {
            lang(code)
            rule.runOnUiThread { language.value = code }
            rule.waitForIdle()
            assertWordsWhole(rule.onNodeWithText(i18n(R.string.sos_perm_title), useUnmergedTree = true).assertExists(code))
            val names = listOf(R.string.sos_perm_location, R.string.sos_perm_sms, R.string.sos_perm_call).joinToString(", ") { i18n(it) }
            val text = rule.onNodeWithText(i18n(R.string.sos_perm_text, names), useUnmergedTree = true)
            if (details) assertWordsWhole(text.assertExists(code)) else text.assertDoesNotExist()
        }
        assertTrue(LocaleHelper.SUPPORTED.size >= 9)
    }
}
