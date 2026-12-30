package com.seniorenlauncher.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.ViewModelProvider
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.SettingsViewModel
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings (behind the PIN) and a page opened from it. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsNavigationTest : UiTest(StandardTestDispatcher()) {
    private fun inSettings() = rule.onAllNodesWithText(i18n(R.string.beheer_instellingen)).fetchSemanticsNodes().isNotEmpty()

    private fun openSettings() {
        kotlinx.coroutines.runBlocking { com.seniorenlauncher.LauncherApp.instance.settingsRepository.setPinCode("4826") }
        ViewModelProvider(rule.activity)[SettingsViewModel::class.java].updateVisibleApps(emptySet()) // one page of tiles
        rule.waitUntil(15_000) { rule.onAllNodesWithText("SETTINGS").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("SETTINGS").tap()
        rule.waitForIdle()
        for (key in listOf("4", "8", "2", "6", "OK")) rule.onNodeWithText(key).performScrollTo().performClick() // at once: the PIN pad never waits
        rule.waitUntil(15_000) { inSettings() }
        rule.waitForIdle()
    }

    private fun openSosContacts() {
        val label = hasText(i18n(R.string.sos_contacten_instellen), substring = true)
        // The click action itself: performScrollTo() never ends on this long page.
        rule.onNode(hasClickAction() and (label or hasAnyDescendant(label))).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntil(5_000) { backCount() == 1 }
        settle()
    }

    private fun settle() {
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
    }

    /** Two taps before the first one has had any effect. */
    private fun quickly(taps: () -> Unit) {
        rule.mainClock.autoAdvance = false
        taps()
        rule.mainClock.autoAdvance = true
        settle()
    }

    @Test fun aPageOpenedFromSettingsHasBackAndHome() {
        launcher()
        shot("home")
        openSettings()
        shot("settings")
        assertEquals("one level below Home: only Home", 0, backCount())

        openSosContacts()
        shot("sos_contacts")
        quickly { backButtons().onFirst().let { it.performClick(); it.performClick() } }
        assertTrue("a double tap on Back goes one level back", inSettings())
        assertEquals(0, backCount())

        openSosContacts()
        quickly { homeButton().let { it.performClick(); it.performClick() } }
        assertTrue(onHome())
    }
}
