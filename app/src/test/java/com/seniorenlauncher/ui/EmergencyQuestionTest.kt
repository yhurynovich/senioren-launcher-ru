package com.seniorenlauncher.ui

import android.content.Intent
import android.telephony.TelephonyManager
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.DialerContent
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The emergency button on the phone screen asks about the number that it then calls. */
class EmergencyQuestionTest : UiTest() {
    private fun check(country: String, number: String) {
        lang("en")
        noServices()
        // EmergencyAudio needs WorkManager; on a phone it starts by itself. A new one for every test, without
        // background threads: the previous one would go on with a database that is no longer there.
        WorkManagerTestInitHelper.initializeTestWorkManager(LauncherApp.instance)
        shadowOf(LauncherApp.instance.getSystemService(TelephonyManager::class.java)).apply {
            setNetworkCountryIso(country)
            setSimCountryIso(country)
        }
        rule.setContent { SeniorenLauncherTheme { DialerContent("", null, emptyList(), emptyList(), {}, {}, {}) } }
        rule.waitForIdle()
        rule.onNodeWithText(number).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Are you sure you want to call $number?").assertExists()

        // Without the permission to call, the app opens Android's dialler with the number.
        rule.onNodeWithText(i18n(R.string.ja_bel_nu)).performClick()
        rule.waitForIdle()
        val call = generateSequence { shadowOf(rule.activity).nextStartedActivity }.first { it.action == Intent.ACTION_DIAL }
        assertEquals("tel:$number", call.dataString)
    }

    @Test fun canada() = check("ca", "911")
    @Test fun unitedStates() = check("us", "911")
    @Test fun netherlands() = check("nl", "112")
    @Test fun spain() = check("es", "112")
    @Test fun argentina() = check("ar", "911")
    @Test fun colombia() = check("co", "123")
    @Test fun chile() = check("cl", "133")
    @Test fun peru() = check("pe", "112")

    // No SIM and no network: the region set on the phone.
    @Test @Config(qualifiers = "en-rCA-w360dp-h720dp-xhdpi") fun canadaWithoutSim() = check("", "911")
    @Test @Config(qualifiers = "nl-rNL-w360dp-h720dp-xhdpi") fun netherlandsWithoutSim() = check("", "112")

    // A Dutch SIM or network counts for more than a phone set to English (United States).
    @Test @Config(qualifiers = "en-rUS-w360dp-h720dp-xhdpi") fun americanPhoneInTheNetherlands() = check("nl", "112")
}
