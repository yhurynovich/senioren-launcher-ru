package com.seniorenlauncher.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.SosStoppedScreen
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What the senior sees when somebody stopped the SOS from a distance. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp")
class SosStoppedScreenTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<ComponentActivity>()

    /** Also on a small phone with the largest text: everything can be read, and the button reached. */
    @Test fun saysWhoStoppedItAndCanBeClosed() {
        var closed = 0
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * 2f)) { SosStoppedScreen("Anna") { closed++ } }
        }
        rule.onNodeWithText(i18n(R.string.sos_stopped_title, "Anna")).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(i18n(R.string.sos_stopped_text)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(i18n(R.string.begrepen)).performScrollTo().performClick()
        assertEquals(1, closed)
    }
}
