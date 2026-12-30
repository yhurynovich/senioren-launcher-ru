package com.seniorenlauncher.ui

import android.Manifest
import android.media.AudioManager
import android.os.Looper
import android.provider.CallLog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import com.seniorenlauncher.FakeCallLog
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.AppSettings
import com.seniorenlauncher.data.telegram.TgCall
import com.seniorenlauncher.data.telegram.TgCallPhase
import com.seniorenlauncher.ui.screens.HomeScreenContent
import com.seniorenlauncher.ui.screens.RecentsList
import com.seniorenlauncher.ui.screens.SettingsViewModel
import com.seniorenlauncher.ui.screens.home.HomeApp
import com.seniorenlauncher.ui.screens.home.HomeViewModel
import com.seniorenlauncher.ui.telegram.CallScreen
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.CallLogEntry
import com.seniorenlauncher.util.ContactTile
import com.seniorenlauncher.util.HomeEdit
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** People as tiles, the locked Home, the recent calls per person and "Louder" during a call. */
class HomeAndCallsTest : UiTest() {
    private val anna = ContactTile("Anna", "+12025550143")
    private val tile = HomeApp("contact_1", "Anna", null, null, null, Color.Blue, null, anna)

    private class Home { val called = mutableListOf<String>(); val options = mutableListOf<String>(); var arranged = false }
    private fun home(locked: Boolean, arranging: Boolean) = Home().also { h ->
        lang("en")
        rule.setContent { SeniorenLauncherTheme {
            HomeScreenContent(AppSettings(homeLocked = locked), listOf(tile), 0, emptyMap(), 0, {}, {}, { h.options += it }, {}, {}, {}, {},
                arranging = arranging, onArranged = { h.arranged = true }, onCallPerson = { h.called += it.number })
        } }
        rule.waitForIdle()
    }
    private fun adds() = rule.onAllNodesWithText(i18n(R.string.toevoegen), ignoreCase = true)

    @Test fun aTileOfAPersonCallsThemOnce() {
        val h = home(locked = false, arranging = false)
        rule.onNodeWithText("Anna").tap()
        rule.onNodeWithText("Anna").performClick() // an unsteady hand
        assertEquals(listOf(anna.number), h.called)
        adds().assertCountEquals(1)
    }

    @Test fun aLockedHomeCannotBeChangedButStillCalls() {
        val h = home(locked = true, arranging = false)
        adds().assertCountEquals(0)
        rule.onNodeWithText("Anna").tap()
        assertEquals(1, h.called.size)
    }

    @Test fun whileArrangingATapOpensTheOptionsAndCallsNobody() {
        val h = home(locked = true, arranging = true)
        adds().assertCountEquals(1)
        rule.onNodeWithText("Anna").tap()
        assertEquals(listOf("contact_1") to emptyList<String>(), h.options to h.called)
        rule.onNodeWithText(i18n(R.string.tile_done) + " ✓").tap()
        assertTrue(h.arranged)
    }

    @Test fun arrangingEndsByItself() {
        val main = shadowOf(Looper.getMainLooper())
        HomeEdit.start()
        main.idleFor(Duration.ofSeconds(100))
        assertTrue(HomeEdit.on.value)
        HomeEdit.touched()
        main.idleFor(Duration.ofSeconds(100))
        assertTrue("two minutes after the last touch", HomeEdit.on.value)
        main.idleFor(Duration.ofSeconds(30))
        assertFalse(HomeEdit.on.value)
        HomeEdit.touched()
        assertFalse("a touch doesn't start it", HomeEdit.on.value)
    }

    /** Waits for work on another thread: rule.waitUntil only counts the test's own clock. */
    private fun soon(done: () -> Boolean) {
        repeat(100) { rule.waitForIdle(); if (done()) return; Thread.sleep(50) }
        throw AssertionError("still not")
    }

    @Test fun aPersonIsStoredWithTheTilesAndCanBeRemoved() {
        lang("en"); freshSettings()
        val models = ViewModelProvider(rule.activity)
        val settings = models[SettingsViewModel::class.java]
        val home = models[HomeViewModel::class.java]
        val watching = CoroutineScope(Dispatchers.Main).launch { home.state.collect { } }
        fun people() = home.state.value.allVisibleApps.mapNotNull { it.person }
        fun waitFor(what: String, done: () -> Boolean) {
            repeat(100) { shadowOf(Looper.getMainLooper()).idle(); if (done()) return; Thread.sleep(50) }
            throw AssertionError("$what: ${home.state.value.allVisibleApps.map { it.id }}")
        }
        settings.addAppMappingsBulk(mapOf("contact_5" to anna.encode()))
        waitFor("Anna on Home") { people() == listOf(anna) }
        settings.updateVisibleApps(home.state.value.settings.visibleApps - "contact_5")
        waitFor("Anna gone") { people().isEmpty() }
        watching.cancel()
    }

    @Test fun recentCallsPerPersonAndCallingBack() {
        lang("en")
        shadowOf(LauncherApp.instance).grantPermissions(Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG)
        val now = System.currentTimeMillis()
        FakeCallLog.set(
            CallLogEntry(1, "+12025550143", "Anna", CallLog.Calls.MISSED_TYPE, now - 60_000, unseen = true),
            CallLogEntry(2, "+12025550143", "Anna", CallLog.Calls.MISSED_TYPE, now - 120_000, unseen = true),
            CallLogEntry(3, "+12025550177", "Bob", CallLog.Calls.OUTGOING_TYPE, now - 180_000)
        )
        var opened by mutableStateOf<String?>(null)
        val called = mutableListOf<String>()
        rule.setContent { SeniorenLauncherTheme { RecentsList(emptyList(), opened, { opened = it }, { called += it }) } }
        val new = i18n(R.string.nieuw).uppercase()
        soon { rule.onAllNodesWithText("Anna").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("Anna").assertCountEquals(1)
        rule.onNodeWithText("Calls: 2").assertExists()
        rule.onAllNodesWithText(new).assertCountEquals(1)
        assertTrue("a tap on the list calls nobody", called.isEmpty())

        rule.onNodeWithText("Anna").tap()
        soon { opened != null }
        soon { FakeCallLog.calls.none { it.unseen } }
        rule.onNodeWithText(i18n(R.string.tgc_call).uppercase()).tap()
        assertEquals(listOf("+12025550143"), called)
        rule.runOnUiThread { opened = null }
        soon { rule.onAllNodesWithText("Bob").fetchSemanticsNodes().isNotEmpty() && rule.onAllNodesWithText(new).fetchSemanticsNodes().isEmpty() }
    }

    @Test fun louderRaisesTheCallUntilItCanNotGoFurther() {
        lang("en")
        val am = LauncherApp.instance.getSystemService(AudioManager::class.java)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL)
        am.setStreamVolume(AudioManager.STREAM_VOICE_CALL, max - 2, 0)
        rule.setContent { SeniorenLauncherTheme { CallScreen(TgCall(1, 7, "Anna", false, false, TgCallPhase.Active(0)), null, {}, {}) } }
        rule.onNodeWithText(i18n(R.string.call_louder)).tap()
        assertEquals(max - 1, am.getStreamVolume(AudioManager.STREAM_VOICE_CALL))
        rule.onNodeWithText(i18n(R.string.call_louder)).performClick()
        assertEquals(max, am.getStreamVolume(AudioManager.STREAM_VOICE_CALL))
        rule.onNodeWithText(i18n(R.string.call_loudest)).assertExists()
    }
}
