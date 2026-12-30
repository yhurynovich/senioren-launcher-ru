package com.seniorenlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.components.LocalGoHome
import com.seniorenlauncher.ui.components.ScreenHeader
import com.seniorenlauncher.ui.screens.TEXT_ZOOM_WIDTH
import com.seniorenlauncher.ui.screens.TextZoomControl
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** The Home and Back buttons and the title at the top of every screen. */
class ScreenHeaderTest : UiTest() {
    private fun header(textSize: Int, language: String, title: String, inner: Boolean) {
        lang(language)
        rule.setContent {
            SeniorenLauncherTheme(fontSize = textSize) {
                Box(Modifier.fillMaxSize().background(Color(0xFF0F172A)).padding(horizontal = 20.dp)) {
                    ScreenHeader(title, onBack = {}, inner = inner)
                }
            }
        }
        shot("header_${textSize}_$language")
        assertInWidth(homeButton())
        assertEquals(if (inner) 1 else 0, backCount())
        if (inner) assertInWidth(backButtons().onFirst())
        assertInWidth(rule.onNodeWithText(title))
        assertWordsWhole(rule.onNodeWithText(title))
    }

    @Test fun normalText() = header(18, "de", "Nachrichten & Erinnerungen", inner = true)
    @Test fun largeText() = header(24, "ru", "Сообщения и напоминания", inner = true)
    @Test fun largestText() = header(36, "nl", "Berichten", inner = true)
    @Test fun noBackOneLevelBelowHome() = header(18, "nl", "Beheer & Instellingen", inner = false)

    /** Messages: the text size buttons stand next to Home and Back, not on a row of their own. */
    private fun textSizeButtons(textSize: Int, language: String, title: String, inner: Boolean) {
        lang(language)
        rule.setContent {
            SeniorenLauncherTheme(fontSize = textSize) {
                Box(Modifier.fillMaxSize().background(Color(0xFF0F172A)).padding(horizontal = 20.dp)) {
                    ScreenHeader(title, onBack = {}, inner = inner, extraWidth = TEXT_ZOOM_WIDTH) { TextZoomControl({}, {}, Modifier.width(TEXT_ZOOM_WIDTH)) }
                }
            }
        }
        shot("header_zoom_${rule.activity.resources.configuration.screenWidthDp}_${textSize}_${language}_${inner}_${title.length}")
        val smaller = rule.onNodeWithContentDescription(i18n(R.string.kleiner))
        val larger = rule.onNodeWithContentDescription(i18n(R.string.groter))
        listOf(smaller, larger, homeButton()).forEach { assertInWidth(it) }
        assertInWidth(rule.onNodeWithText(title)); assertWordsWhole(rule.onNodeWithText(title))
        fun box(n: androidx.compose.ui.test.SemanticsNodeInteraction) = n.fetchSemanticsNode().boundsInRoot
        val besides = if (inner) box(backButtons().onFirst()) else box(homeButton())
        if (textSize <= 24) assertTrue("next to the buttons", box(smaller).center.y in besides.top..besides.bottom && box(smaller).left >= besides.right)
        assertFalse("over the title", box(rule.onNodeWithText(title)).overlaps(box(smaller)))
    }

    @Test fun textSizeInTheList() = textSizeButtons(18, "en", "Messages", inner = false)
    @Test @Config(qualifiers = "w393dp-h851dp-xhdpi") fun textSizeInTheListOnAWiderPhone() = textSizeButtons(18, "ru", "Сообщения", inner = false)
    @Test @Config(qualifiers = "w393dp-h851dp-xhdpi") fun textSizeInAChat() = textSizeButtons(18, "en", "Maria Magdalena Johnson", inner = true)
    @Test @Config(qualifiers = "w393dp-h851dp-xhdpi") fun aShortNameStaysInTheRow() {
        textSizeButtons(18, "en", "Dad", inner = true)
        val name = rule.onNodeWithText("Dad").fetchSemanticsNode().boundsInRoot
        assertTrue("$name", name.center.y in homeButton().fetchSemanticsNode().boundsInRoot.let { it.top..it.bottom })
    }
    @Test fun textSizeWithLargeText() = textSizeButtons(24, "de", "Nachrichten", inner = false)
    @Test fun textSizeWithTheLargestText() = textSizeButtons(36, "fr", "Messages", inner = true)

    @Test fun eachButtonDoesItsOwnJob() {
        lang("en")
        var home = 0
        var back = 0
        rule.setContent {
            CompositionLocalProvider(LocalGoHome provides { home++ }) { ScreenHeader("Chat", { back++ }, inner = true) }
        }
        homeButton().tap()
        assertEquals(1 to 0, home to back)
        backButtons().onFirst().tap()
        assertEquals(1 to 1, home to back)
    }
}
