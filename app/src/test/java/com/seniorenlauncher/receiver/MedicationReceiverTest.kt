package com.seniorenlauncher.receiver

import android.Manifest
import android.app.Notification
import android.content.Intent
import android.telephony.TelephonyManager
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.Medication
import com.seniorenlauncher.util.MedicationAlarmScheduler
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import java.util.Calendar

/** Medicine reminders: every time, again tomorrow, and the family hears it when a medicine is not taken. */
class MedicationReceiverTest : ReceiverTest() {
    private fun medicine(times: String = "08:00", pending: Boolean = false, active: Boolean = true): Medication {
        val m = Medication(name = "TEST", dose = "1 pill", times = times, stockCount = 30, isPending = pending, active = active)
        return m.copy(id = runBlocking { db.medicationDao().insert(m) })
    }
    private fun stored(m: Medication) = runBlocking { db.medicationDao().getById(m.id) }!!
    private fun log(m: Medication) = runBlocking { db.medicationDao().getLogsForMedication(m.id).first() }.map { it.status }
    private fun remind(m: Medication, vararg extra: String, until: () -> Boolean = { false }) =
        deliver(MedicationAlarmReceiver::class.java, Intent().putExtra("medication_id", m.id).also { i -> extra.forEach { i.putExtra(it, true) } }, until)

    @Test fun theReminderShowsAndIsSetForTomorrow() {
        val m = medicine("08:00,20:00")
        remind(m) { notifications().isNotEmpty() }
        assertEquals(i18n(R.string.neem_nu_in, "TEST", "1 pill"), notifications().single().extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertTrue("waiting to be taken", stored(m).isPending)
        val next = scheduled(MedicationAlarmReceiver::class.java)
        val (check, reminders) = next.partition { it.second.getBooleanExtra("is_escalation", false) }
        assertEquals(setOf("8:0", "20:0"), reminders.map { (c, _) -> "${c.get(Calendar.HOUR_OF_DAY)}:${c.get(Calendar.MINUTE)}" }.toSet())
        assertTrue("in the future", reminders.all { it.first.timeInMillis > System.currentTimeMillis() })
        val minutes = (check.single().first.timeInMillis - System.currentTimeMillis()) / 60_000
        assertTrue("a check after an hour, not $minutes minutes", minutes in 58..60)
    }

    @Test fun notTakenAfterAnHourTheSosContactsHearIt() {
        sosContact("+31611111111"); sosContact("+31622222222")
        val m = medicine(pending = true)
        remind(m, "is_escalation") { sent.size == 2 }
        val text = i18n(R.string.let_op_uw_familielid_heeft, "TEST", "1 pill")
        assertEquals(setOf("+31611111111" to text, "+31622222222" to text), sent.toSet())
        assertEquals(listOf("MISSED"), log(m))
    }

    @Test fun takenInTimeNobodyIsTold() {
        sosContact()
        val m = medicine(pending = false)
        remind(m, "is_escalation")
        assertTrue(sent.isEmpty())
        assertTrue(log(m).isEmpty())
    }

    /** Without a SIM card it goes over Telegram; there is none here, but it must not fail either. */
    @Test fun withoutASimCardItIsStillWrittenDown() {
        shadowOf(app.getSystemService(TelephonyManager::class.java)).setSimState(TelephonyManager.SIM_STATE_ABSENT)
        shadowOf(app).denyPermissions(Manifest.permission.SEND_SMS)
        sosContact()
        val m = medicine(pending = true)
        remind(m, "is_escalation") { log(m).isNotEmpty() }
        assertTrue(sent.isEmpty())
        assertEquals(listOf("MISSED"), log(m))
    }

    @Test fun laterShowsItAgainOnlyWhileItIsNotTaken() {
        val taken = medicine(pending = false)
        remind(taken, "is_snooze")
        assertTrue("taken in the meantime", notifications().isEmpty())
        val waiting = medicine(pending = true)
        remind(waiting, "is_snooze") { notifications().isNotEmpty() }
        assertEquals(1, notifications().size)
    }

    @Test fun aStoppedOrDeletedMedicineIsSilent() {
        remind(medicine(active = false))
        remind(medicine().copy(id = 4711))
        deliver(MedicationAlarmReceiver::class.java, Intent())
        assertTrue(notifications().isEmpty())
        assertTrue(scheduled(MedicationAlarmReceiver::class.java).isEmpty())
    }

    @Test fun deletingCancelsTheRemindersAndTheSnooze() {
        val m = medicine("08:00,12:00,20:00")
        MedicationAlarmScheduler.scheduleAlarms(app, m)
        MedicationAlarmScheduler.scheduleSnooze(app, m.id, "TEST")
        assertEquals(4, scheduled(MedicationAlarmReceiver::class.java).size)
        MedicationAlarmScheduler.cancelAlarms(app, m)
        assertEquals(0, scheduled(MedicationAlarmReceiver::class.java).size)
    }

    @Test fun unreadableTimesDontStopTheOthers() {
        MedicationAlarmScheduler.scheduleAlarms(app, medicine("morning, 25, 08:00"))
        assertEquals(1, scheduled(MedicationAlarmReceiver::class.java).size)
        assertFalse(scheduled(MedicationAlarmReceiver::class.java).isEmpty())
    }
}
