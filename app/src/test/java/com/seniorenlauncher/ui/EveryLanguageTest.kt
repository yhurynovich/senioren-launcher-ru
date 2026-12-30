package com.seniorenlauncher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.FlowSelectionScreen
import com.seniorenlauncher.ui.screens.SettingsScreenPreview
import com.seniorenlauncher.ui.screens.setup.SeniorWelcomeStep
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** Screens that must work in every language of the app. */
class EveryLanguageTest : UiTest() {
    private fun inEveryLanguage(screen: @Composable () -> Unit, check: (String) -> Unit) {
        val language = mutableStateOf("en")
        lang("en")
        rule.setContent { SeniorenLauncherTheme { key(language.value) { screen() } } }
        for (code in LocaleHelper.SUPPORTED.keys) {
            lang(code)
            rule.runOnUiThread { language.value = code }
            rule.waitForIdle()
            check(code)
        }
    }

    /** All lines are there: a card that is too low cuts off the last ones. */
    private fun assertWhole(node: SemanticsNodeInteraction, code: String) {
        val results = mutableListOf<TextLayoutResult>()
        val shown = node.fetchSemanticsNode()
        shown.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        val layout = results.first()
        assertTrue("$code: \"${layout.layoutInput.text}\" is cut off", layout.multiParagraph.height <= shown.size.height + 1)
    }

    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi") fun settingsOffersEveryLanguageOfTheSetup() {
        lang("en")
        rule.setContent { SettingsScreenPreview() }
        rule.waitForIdle()
        for (name in LocaleHelper.SUPPORTED.values) {
            val button = rule.onNodeWithText(name).assertExists()
            assertInWidth(button)
        }
        shot("settings-languages")
    }

    /** "Классическая" used to break in the middle of the word, also on a phone of normal width. */
    @Test @Config(qualifiers = "w320dp-h2600dp-xhdpi") fun themeAndLayoutNamesStayOneWord() =
        inEveryLanguage({ SettingsScreenPreview() }) { code ->
            for (text in listOf(R.string.klassiek, R.string.contrast, R.string.licht, R.string.groot, R.string.compact, R.string.enorm))
                assertWordsWhole(rule.onNodeWithText(i18n(text), useUnmergedTree = true).assertExists(code))
            if (code == "ru") shot("settings-ru")
        }

    @Test @Config(qualifiers = "w320dp-h480dp-xhdpi") fun bothChoicesOfTheSetupCanBeReachedOnASmallPhone() =
        inEveryLanguage({ FlowSelectionScreen {} }) { code ->
            for (text in listOf(R.string.ik_ben_de_mantelzorger, R.string.ik_stel_dit_toestel_technisch, R.string.ik_ben_de_gebruiker, R.string.ik_ga_deze_telefoon_direct))
                assertWhole(rule.onNodeWithText(i18n(text), ignoreCase = true, useUnmergedTree = true).performScrollTo().assertIsDisplayed(), code)
            shot("setup-choice-$code")
        }

    @Test @Config(qualifiers = "w320dp-h480dp-xhdpi") fun theSeniorsWelcomeCanBeLeftOnASmallPhone() =
        inEveryLanguage({ SeniorWelcomeStep {} }) {
            rule.onNodeWithText(i18n(R.string.beginnen)).performScrollTo().assertIsDisplayed()
        }
}
