package com.seniorenlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.seniorenlauncher.ui.components.LocalGoHome
import com.seniorenlauncher.ui.components.ScreenHeader
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Test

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

    @Test fun eachButtonDoesItsOwnJob() {
        lang("en")
        var home = 0
        var back = 0
        rule.setContent {
            CompositionLocalProvider(LocalGoHome provides { home++ }) { ScreenHeader("Chat", { back++ }, inner = true) }
        }
        homeButton().performClick()
        assertEquals(1 to 0, home to back)
        backButtons().onFirst().performClick()
        assertEquals(1 to 1, home to back)
    }
}
