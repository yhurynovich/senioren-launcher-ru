package com.seniorenlauncher.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.seniorenlauncher.R
import com.seniorenlauncher.data.telegram.TgCall
import com.seniorenlauncher.data.telegram.TgCallPhase
import com.seniorenlauncher.ui.components.TAP_GUARD_MS
import com.seniorenlauncher.ui.components.tapGuard
import com.seniorenlauncher.ui.screens.home.SOSCountdownDialog
import com.seniorenlauncher.ui.telegram.CallScreen
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A second tap must not press what has just appeared under the finger. */
class TapGuardTest : UiTest() {
    private var taps = 0
    private val step = mutableIntStateOf(1)

    /** A finger on the button, not the click that TalkBack sends. */
    private fun tap(text: String) = rule.onNodeWithText(text).performTouchInput { click() }

    private fun later(ms: Long) = rule.mainClock.advanceTimeBy(ms)

    private fun screen() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Column(Modifier.tapGuard(key = step.intValue).fillMaxSize().verticalScroll(rememberScrollState())) {
                Button(onClick = { taps++ }) { Text("Press") }
                Text("", Modifier.height(2000.dp))
                Text("The end")
            }
        }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
    }

    @Test fun tapsCountOnlyAfterAMoment() {
        screen()
        tap("Press"); later(300)
        tap("Press"); later(200)
        assertEquals("too soon", 0, taps)
        later(TAP_GUARD_MS)
        tap("Press"); later(100)
        assertEquals(1, taps)
        tap("Press"); later(100)
        assertEquals("only at the start", 2, taps)
    }

    @Test fun theNextStepStartsAgain() {
        screen()
        later(TAP_GUARD_MS)
        rule.runOnUiThread { step.intValue = 2 }
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        tap("Press"); later(100)
        assertEquals("a new step", 0, taps)
        later(TAP_GUARD_MS)
        tap("Press"); later(100)
        assertEquals(1, taps)
    }

    @Test fun backInFrontStartsAgain() {
        screen()
        later(TAP_GUARD_MS)
        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        tap("Press"); later(100)
        assertEquals("just came back", 0, taps)
        later(TAP_GUARD_MS)
        tap("Press"); later(100)
        assertEquals(1, taps)
    }

    @Test fun talkBackAndScrollingWorkAtOnce() {
        screen()
        rule.onNodeWithText("Press").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, taps)
        repeat(6) { rule.onRoot().performTouchInput { swipeUp(durationMillis = 60) }; later(20) }
        later(1500)
        rule.onNodeWithText("The end").assertIsDisplayed()
    }

    /** The second tap of a double tap on SOS lands on "stop". */
    @Test fun aDoubleTapOnSosDoesNotCancelIt() {
        lang("en")
        var cancelled = 0
        rule.mainClock.autoAdvance = false
        rule.setContent { SeniorenLauncherTheme { SOSCountdownDialog(onDismiss = { cancelled++ }, onConfirm = {}) } }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        tap(i18n(R.string.stop_annuleer)); later(300)
        assertEquals("the SOS goes on", 0, cancelled)
        later(TAP_GUARD_MS)
        tap(i18n(R.string.stop_annuleer)); later(300)
        assertEquals("on purpose", 1, cancelled)
    }

    /** SOS on Home is never held back; the tiles next to it are. */
    @Test fun sosWorksTheMomentHomeAppears() {
        rule.mainClock.autoAdvance = false
        launcher()
        val tile = i18n(R.string.medicijnen_2).uppercase()
        val from = rule.mainClock.currentTime
        // The tiles come from the saved settings: a few frames, well within the 0.7 seconds.
        while (rule.onAllNodesWithText(tile).fetchSemanticsNodes().isEmpty() && rule.mainClock.currentTime - from < 300) {
            Thread.sleep(50)
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
        }
        tap(tile); later(100)
        assertTrue("a tile waits", onHome())
        tap("SOS HELP NEEDED")
        assertTrue("still within the 0.7 seconds", rule.mainClock.currentTime - from < TAP_GUARD_MS)
        repeat(5) { rule.waitForIdle(); rule.mainClock.advanceTimeByFrame() } // the countdown is a window of its own
        rule.onNodeWithText(i18n(R.string.sos_alarm_wordt_verstuurd_over)).assertExists()
    }

    @Test fun answerWorksAtOnceButHangingUpWaits() {
        lang("en")
        var answered = 0
        var camera = 0
        val call = mutableStateOf(TgCall(id = 1, userId = 7, name = "Anna", outgoing = false, video = false, phase = TgCallPhase.Incoming))
        rule.mainClock.autoAdvance = false
        rule.setContent {
            SeniorenLauncherTheme {
                CallScreen(call.value, null, onAnswer = { answered++; call.value = call.value.copy(phase = TgCallPhase.Connecting) }, onToggleCamera = { camera++ })
            }
        }
        rule.mainClock.advanceTimeByFrame()
        tap(i18n(R.string.opnemen)); later(50)
        assertEquals("answered at once", 1, answered)
        // The buttons of the call are there now, under the same finger. Video stands for them: hanging up needs a real call.
        tap(i18n(R.string.tgc_start_video)); later(50)
        assertEquals("the second tap presses nothing", 0, camera)
        call.value = call.value.copy(phase = TgCallPhase.Active(System.currentTimeMillis()))
        later(TAP_GUARD_MS)
        tap(i18n(R.string.tgc_start_video)); later(50)
        assertEquals("connecting doesn't start the wait again", 1, camera)
    }
}
