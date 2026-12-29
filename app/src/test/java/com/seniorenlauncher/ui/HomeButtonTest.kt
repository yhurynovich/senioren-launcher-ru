package com.seniorenlauncher.ui

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.seniorenlauncher.util.HomeButton
import org.junit.Assert.assertEquals
import org.junit.Test

/** The phone's Home button always ends on the first page of Home, wherever it is pressed. */
class HomeButtonTest : UiTest() {
    private fun onScreen(text: String): Boolean {
        val width = rule.activity.window.decorView.width
        return rule.onAllNodesWithText(text).fetchSemanticsNodes().any { it.boundsInRoot.let { b -> b.width > 0 && b.left >= 0 && b.right <= width } }
    }

    /** The tiles come from the settings file, a moment after the screen. */
    private fun launcherWithTiles() {
        launcher()
        rule.waitUntil(10_000) { onScreen("CALL") }
    }

    private fun swipeTo(tile: String) {
        repeat(5) {
            if (onScreen(tile)) return
            rule.onNodeWithText("SOS HELP NEEDED").assertExists()
            rule.onAllNodes(hasScrollToIndexAction()).onFirst().performTouchInput { swipeLeft() }
            rule.waitForIdle()
        }
        assertEquals("$tile on screen", true, onScreen(tile))
    }

    private fun pressHome() {
        rule.runOnUiThread { HomeButton.pressed() }
        rule.waitForIdle()
    }

    @Test fun fromTheLastPage() {
        launcherWithTiles()
        swipeTo("SETTINGS")
        pressHome()
        assertEquals("first page", true, onScreen("CALL"))
    }

    @Test fun fromAScreenOpenedOnAnotherPage() {
        launcherWithTiles()
        swipeTo("REMOTE HELP")
        rule.onNodeWithText("REMOTE HELP").performClick()
        rule.waitForIdle()
        homeButton().assertExists()
        pressHome()
        assertEquals("on Home", true, onHome())
        assertEquals("first page", true, onScreen("CALL"))
        assertEquals("not the page it was opened from", false, onScreen("REMOTE HELP"))
    }
}
