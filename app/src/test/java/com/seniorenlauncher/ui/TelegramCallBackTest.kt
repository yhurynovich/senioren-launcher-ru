package com.seniorenlauncher.ui

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onNodeWithText
import com.seniorenlauncher.R
import com.seniorenlauncher.data.telegram.TgCall
import com.seniorenlauncher.data.telegram.TgCallEnd
import com.seniorenlauncher.data.telegram.TgCallPhase
import com.seniorenlauncher.ui.telegram.CallScreen
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Back on the Telegram call screen: closing it would leave the call running without a button to hang up.
 * The screen alone, without its activity: that needs NTgCalls, whose classes are too new for Robolectric.
 */
class TelegramCallBackTest : UiTest() {
    private fun call(phase: TgCallPhase, video: Boolean = false) =
        TgCall(id = 1, userId = 7, name = "Anna", outgoing = false, video = video, phase = phase)

    @Test fun backKeepsTheScreenDuringACallAndClosesItAfterwards() {
        lang("en")
        val active = TgCallPhase.Active(System.currentTimeMillis())
        val during = listOf(
            call(TgCallPhase.Incoming) to R.string.weigeren,
            call(TgCallPhase.Outgoing(ringing = true)) to R.string.ophangen,
            call(TgCallPhase.Connecting) to R.string.ophangen,
            call(active) to R.string.ophangen,
            call(active, video = true) to R.string.ophangen,
        )
        val shown = mutableStateOf(during.first().first)
        rule.setContent { SeniorenLauncherTheme { CallScreen(shown.value, null, onAnswer = {}, onToggleCamera = {}) } }
        for ((call, button) in during) {
            show(shown, call)
            assertFalse("Back closed the screen: $call", back())
            rule.onNodeWithText(i18n(button)).assertExists()
        }
        show(shown, call(TgCallPhase.Ended(TgCallEnd.HungUp)))
        assertTrue("Back works again after the call", back())
    }

    private fun show(shown: MutableState<TgCall>, call: TgCall) {
        rule.runOnUiThread { shown.value = call }
        rule.waitForIdle()
    }

    private fun back(): Boolean = rule.runOnUiThread {
        rule.activity.onBackPressedDispatcher.onBackPressed()
        rule.activity.isFinishing
    }
}
