package com.seniorenlauncher.ui

import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import com.seniorenlauncher.ui.screens.SettingsViewModel
import com.seniorenlauncher.ui.screens.home.HomeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.robolectric.Shadows.shadowOf

class HomeTilesTest : UiTest() {
    @Test fun wifiAndBluetoothFollowTheirSwitches() {
        lang("en")
        freshSettings()
        val models = ViewModelProvider(rule.activity)
        val settings = models[SettingsViewModel::class.java]
        val home = models[HomeViewModel::class.java]
        fun tiles() = home.state.value.allVisibleApps.map { it.id }
        fun waitFor(what: String, condition: () -> Boolean) {
            repeat(100) {
                shadowOf(Looper.getMainLooper()).idle()
                if (condition()) return
                Thread.sleep(50)
            }
            fail("$what: ${tiles()}")
        }
        val watching = CoroutineScope(Dispatchers.Main).launch { home.state.collect { } }

        waitFor("both at first") { "wifi" in tiles() && "bluetooth" in tiles() }
        settings.toggleAppVisibility("wifi")
        waitFor("Wi-Fi switched off") { "wifi" !in tiles() }
        assertTrue("bluetooth" in tiles() && "settings" in tiles())
        settings.updateVisibleApps(emptySet())
        waitFor("only Settings can't be removed") { tiles() == listOf("settings") }
        watching.cancel()
    }
}
