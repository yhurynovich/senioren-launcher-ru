package com.seniorenlauncher.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.LockedSettingsScreen
import com.seniorenlauncher.data.model.AppSettings
import com.seniorenlauncher.data.repository.SettingsRepository
import com.seniorenlauncher.ui.screens.PinEntryScreen
import com.seniorenlauncher.ui.screens.SettingsScreenContent
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Test

/** The PIN pad and the locked Settings screen: every button can be reached, whole, at any text size. */
class PinScreensTest : UiTest() {
    private fun show(textSize: Int, name: String, content: @Composable () -> Unit) {
        rule.setContent { SeniorenLauncherTheme(fontSize = textSize) { content() } }
        shot(name)
    }

    /** At text size 24 the right column (3, 6, 9, delete) was once cut to slivers. */
    private fun assertKeysWhole() {
        val sizes = "1234567890⌫".map {
            val key = rule.onNodeWithText(it.toString()).performScrollTo().assertIsDisplayed()
            assertInWidth(key)
            key.fetchSemanticsNode().size
        }
        assertEquals("all keys one size", 1, sizes.toSet().size)
        assertEquals("round", sizes[0].width, sizes[0].height)
    }

    @Test fun pinPadNormalText() {
        lang("it")
        show(18, "pin_18") { PinEntryScreen("12", {}, {}) }
        assertKeysWhole()
    }

    @Test fun pinPadLargeText() {
        lang("it")
        var cancelled = 0
        show(24, "pin_24") { PinEntryScreen("12", {}, { cancelled++ }) }
        assertKeysWhole()
        rule.onNodeWithText(i18n(R.string.annuleren)).performScrollTo().assertIsDisplayed().tap()
        assertEquals(1, cancelled)
    }

    @Test fun pinPadLargestText() {
        lang("ru")
        show(36, "pin_36") { PinEntryScreen("12", {}, {}, message = "x") }
        assertKeysWhole()
    }

    /** Everyone knows the factory PIN: with it you can only choose your own. */
    @Test fun theFactoryPinIsReplacedFirst() {
        lang("en")
        var chosen: String? = null
        var unlocked = 0
        val settings = androidx.compose.runtime.mutableStateOf(AppSettings(settingsLocked = true, pinIsSet = false))
        var left = 0
        show(18, "pin_factory") {
            SettingsScreenContent(settings = settings.value, onNavigate = {}, onBack = { left++ }, onVerifyPin = { if (it == "1234") SettingsRepository.PinCheck.Ok else SettingsRepository.PinCheck.Wrong },
                onUnlockSettings = { unlocked++; settings.value = settings.value.copy(settingsLocked = false) }, onUpdateTheme = {}, onUpdateLayout = {}, onUpdateFontSize = {}, onToggleNightMode = {}, onUpdateLanguage = {},
                onToggleAppVisibility = {}, onToggleScamProtection = {}, onToggleFallDetection = {}, onToggleBatteryAlert = {}, onToggleChargingReminder = {},
                onLockSettings = {}, onSetPin = { chosen = it; settings.value = settings.value.copy(pinIsSet = true) })
        }
        fun type(pin: String) { aMoment(); pin.forEach { rule.onNodeWithText(it.toString()).performScrollTo().tap() }; rule.waitForIdle() }
        rule.onNodeWithText(i18n(R.string.pincode_invoeren)).performScrollTo().tap()
        type("1234")
        rule.onNodeWithText(i18n(R.string.pin_new)).assertExists()
        rule.onNodeWithText(i18n(R.string.pin_choose_own)).assertExists()
        rule.onNodeWithText(i18n(R.string.annuleren)).performScrollTo().tap()
        assertEquals("cancelled: out of Settings", 1, left)
        type("0000")
        rule.onNodeWithText(i18n(R.string.pin_weak)).assertExists()
        type("7391"); assertEquals(null, chosen); type("7391")
        assertEquals("7391" to 1, chosen to unlocked)
        rule.onNodeWithText(i18n(R.string.pin_choose_own)).assertDoesNotExist()
        rule.onNodeWithText(i18n(R.string.begrepen)).tap()
        rule.onNodeWithText(i18n(R.string.beheer_instellingen)).assertExists()
    }

    @Test fun lockedSettings() {
        lang("ru")
        var unlock = 0
        show(24, "locked_24") { LockedSettingsScreen({}, { unlock++ }) }
        rule.onNodeWithText(i18n(R.string.pincode_invoeren)).performScrollTo().assertIsDisplayed().tap()
        assertEquals(1, unlock)
        rule.onNodeWithText(i18n(R.string.terug_naar_start)).performScrollTo().assertIsDisplayed()
    }
}
