package com.seniorenlauncher.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.Medication
import com.seniorenlauncher.ui.screens.AlarmTriggerScreen
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** "Taken" on the medicine alarm: the screen closes at once, and it must still be written down. */
class MedicineAlarmScreenTest : UiTest() {
    @Test fun takenIsWrittenDownAlthoughTheScreenCloses() {
        lang("en")
        freshSettings()
        val dao = LauncherApp.instance.database.medicationDao()
        val id = runBlocking { dao.insert(Medication(name = "TEST", dose = "1", times = "08:00", stockCount = 30, isPending = true)) }
        var open by mutableStateOf(true)
        rule.mainClock.autoAdvance = false // the clock on it never stops
        rule.setContent { SeniorenLauncherTheme { if (open) AlarmTriggerScreen(label = "Medicijn: TEST", alarmId = id, onDismiss = { open = false }) } }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("TEST").assertExists("without the Dutch word that only marks it as a medicine")
        rule.onNodeWithText(i18n(R.string.nu_ingenomen)).performClick()
        rule.mainClock.advanceTimeBy(500)
        repeat(60) { if (runBlocking { dao.getById(id) }!!.isPending) Thread.sleep(25) }
        val m = runBlocking { dao.getById(id) }!!
        assertEquals("pending false, 29 left", "pending ${m.isPending}, ${m.stockCount} left")
        assertEquals(listOf("TAKEN"), runBlocking { dao.getLogsForMedication(id).first() }.map { it.status })
    }
}
