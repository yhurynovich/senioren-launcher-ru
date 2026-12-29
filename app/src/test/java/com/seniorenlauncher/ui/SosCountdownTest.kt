package com.seniorenlauncher.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.home.SOSCountdownDialog
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.PermissionUtils
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** The five seconds between pressing SOS and the alarm. */
class SosCountdownTest : UiTest() {
    private var sent by mutableIntStateOf(0)
    private var cancelled by mutableIntStateOf(0)

    private fun countdown() {
        lang("en")
        shadowOf(LauncherApp.instance).grantPermissions(*PermissionUtils.getRequiredSosPermissions().toTypedArray())
        rule.mainClock.autoAdvance = false
        rule.setContent { SeniorenLauncherTheme { if (sent + cancelled == 0) SOSCountdownDialog(onDismiss = { cancelled++ }, onConfirm = { sent++ }) } }
        rule.mainClock.advanceTimeByFrame()
    }

    @Test fun cancelledInTimeNothingIsSent() {
        countdown()
        rule.mainClock.advanceTimeBy(3000)
        assertEquals("not sent yet", 0, sent)
        rule.onNodeWithText(i18n(R.string.stop_annuleer)).performClick()
        rule.mainClock.advanceTimeBy(10_000)
        assertEquals(1, cancelled)
        assertEquals("nothing sent after cancelling", 0, sent)
    }

    @Test fun withoutCancellingTheAlarmGoesOutOnce() {
        countdown()
        rule.mainClock.advanceTimeBy(10_000)
        assertEquals(1, sent)
        assertEquals(0, cancelled)
    }
}
