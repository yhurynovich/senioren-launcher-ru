package com.seniorenlauncher.ui

import android.Manifest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.home.FallDetectionDialog
import com.seniorenlauncher.ui.screens.home.SOSCountdownDialog
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** The seconds before the alarm, after pressing SOS or a fall. All permissions are refused here. */
class SosCountdownTest : UiTest() {
    private var sent by mutableIntStateOf(0)
    private var cancelled by mutableIntStateOf(0)

    private fun countdown(fall: Boolean = false) {
        lang("en")
        // Refused on purpose: the alarm must not wait for a permission.
        shadowOf(LauncherApp.instance).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.SEND_SMS, Manifest.permission.CALL_PHONE)
        rule.mainClock.autoAdvance = false
        rule.setContent { SeniorenLauncherTheme { if (sent + cancelled == 0) {
            if (fall) FallDetectionDialog(seconds = 30, onConfirm = { sent++ }, onCancel = { cancelled++ })
            else SOSCountdownDialog(onDismiss = { cancelled++ }, onConfirm = { sent++ })
        } } }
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

    /** Someone who fell may not be able to tap anything. */
    @Test fun afterAFallTheAlarmGoesOutByItself() {
        countdown(fall = true)
        rule.mainClock.advanceTimeBy(25_000)
        assertEquals("still time to cancel", 0, sent)
        rule.mainClock.advanceTimeBy(10_000)
        assertEquals(1, sent)
    }

    @Test fun afterAFallItCanBeCancelled() {
        countdown(fall = true)
        rule.mainClock.advanceTimeBy(5000)
        rule.onNodeWithText(i18n(R.string.stop_annuleer)).performClick()
        rule.mainClock.advanceTimeBy(60_000)
        assertEquals(1, cancelled)
        assertEquals(0, sent)
    }
}
