package com.seniorenlauncher.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.Setting
import com.seniorenlauncher.ui.screens.SettingsScreenPreview
import com.seniorenlauncher.ui.screens.SettingsSearch
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** The search field on top of Settings. */
class SettingsSearchTest : UiTest() {
    private fun find(query: String) = Setting.entries.filter { SettingsSearch.matches(it, query) }

    @Test fun everySettingIsFoundInEveryLanguage() {
        for (code in LocaleHelper.SUPPORTED.keys) {
            lang(code)
            for (s in Setting.entries) {
                val words = i18n(s.words).split(' ')
                assertTrue("$code $s: words", words.size >= 2)
                for (query in listOf(i18n(s.label), i18n(s.label).uppercase(), s.section.title()) + words) assertTrue("$code $s: \"$query\"", s in find(query))
            }
        }
    }

    @Test fun byWhatPeopleCallIt() {
        for ((code, query, setting) in listOf(
            Triple("en", "font", Setting.TEXT_SIZE), Triple("en", "letters", Setting.TEXT_SIZE), Triple("en", "spam", Setting.ANTI_SCAM), Triple("en", "ringtone", Setting.RING_VOLUME),
            Triple("fr", "SONNERIE", Setting.RING_VOLUME), Triple("fr", "medecin", Setting.MEDICAL), Triple("ru", "шрифт", Setting.TEXT_SIZE), Triple("ru", "спам", Setting.ANTI_SCAM),
            Triple("es", "medico", Setting.MEDICAL), Triple("de", "Schrift", Setting.TEXT_SIZE), Triple("tr", "yazi tipi", Setting.TEXT_SIZE), Triple("ar", "نغمه", Setting.RING_VOLUME)
        )) {
            lang(code)
            assertTrue("$code $query: ${find(query)}", setting in find(query))
        }
    }

    @Test fun onlyWhatFits() {
        lang("en")
        assertEquals(listOf(Setting.ANTI_SCAM), find("spam"))
        assertEquals("all words, in any order", listOf(Setting.TEXT_SIZE), find("text  font"))
        assertEquals(emptyList<Setting>(), find("submarine"))
        for (code in LocaleHelper.SUPPORTED.keys) {
            lang(code)
            for (own in LocaleHelper.SUPPORTED.values) assertTrue("$own in $code", Setting.LANGUAGE in find(own))
        }
    }

    @Test fun oneAppAmongTheVisibleApps() {
        lang("en")
        assertEquals(listOf("radio"), SettingsSearch.apps("radio").map { it.id })
        assertTrue(Setting.VISIBLE_APPS in find("radio"))
        assertTrue(SettingsSearch.apps("visible").size > 10)
        assertFalse(SettingsSearch.apps("").isEmpty())
    }

    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun searching() {
        lang("en")
        rule.setContent { SettingsScreenPreview() }
        rule.waitForIdle()
        val field = rule.onNode(hasSetTextAction())
        field.performTextReplacement("ringtone")
        rule.waitForIdle()
        rule.onNodeWithText(i18n(R.string.set_volume_guard)).assertIsDisplayed()
        rule.onNodeWithText(i18n(R.string.calls_title)).assertIsDisplayed()
        rule.onNodeWithText(i18n(R.string.kleurthema)).assertDoesNotExist()
        shot("settings-search")

        field.performTextReplacement("submarine")
        rule.waitForIdle()
        rule.onNodeWithText(i18n(R.string.find_nothing, "submarine")).assertIsDisplayed()
        shot("settings-search-nothing")
        rule.onNodeWithText(i18n(R.string.find_show_all)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(i18n(R.string.kleurthema)).assertExists()

        field.performTextReplacement("font")
        rule.waitForIdle()
        rule.onNodeWithContentDescription(i18n(R.string.find_clear)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(i18n(R.string.steun_het_project)).assertExists()
    }
}
