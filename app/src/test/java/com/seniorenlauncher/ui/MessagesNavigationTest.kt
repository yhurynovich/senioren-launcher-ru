package com.seniorenlauncher.ui

import android.Manifest
import androidx.compose.ui.test.onNodeWithText
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

class MessagesNavigationTest : UiTest() {
    @Test fun backFromAChatGoesToTheListThenHome() {
        shadowOf(LauncherApp.instance).grantPermissions(
            Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS)
        launcher(sms = "0612345678")
        rule.onNodeWithText("0612345678").assertExists()
        assertEquals(1, backCount())
        shot("chat")
        systemBack()
        rule.onNodeWithText(i18n(R.string.berichten)).assertExists()
        assertEquals(0, backCount())
        shot("messages")
        systemBack()
        assertTrue(onHome())
    }
}
