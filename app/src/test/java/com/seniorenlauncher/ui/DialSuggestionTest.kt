package com.seniorenlauncher.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.seniorenlauncher.ui.screens.DialerContent
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.DialLookup
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

/** The name on the number pad: a tap on it fills in the rest of the number, and never calls. */
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class DialSuggestionTest : UiTest() {
    @Test fun aTapFillsInTheNumber() {
        lang("en")
        val lookup = DialLookup(listOf("Anna" to "+16135550199"), "CA")
        var typed by mutableStateOf("6135")
        var calls = 0
        rule.setContent { SeniorenLauncherTheme { DialerContent(typed, lookup.find(typed), { typed = it }, { calls++ }, {}) } }
        rule.onNodeWithText("Anna", substring = true).performClick()
        rule.waitForIdle()
        assertEquals("+16135550199", typed)
        assertEquals(0, calls)
    }
}
