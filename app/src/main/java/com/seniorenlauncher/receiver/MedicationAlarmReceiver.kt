package com.seniorenlauncher.receiver
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.MainActivity
import com.seniorenlauncher.data.model.Medication
import com.seniorenlauncher.data.model.MedicationLog
import com.seniorenlauncher.util.ContactNotice
import com.seniorenlauncher.util.MedicationAlarmScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MedicationAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val medicationId = intent.getLongExtra("medication_id", -1L)
        val isSnooze = intent.getBooleanExtra("is_snooze", false)
        val isEscalation = intent.getBooleanExtra("is_escalation", false)
        val label = intent.getStringExtra("label") ?: i18n(R.string.medicijn)

        if (medicationId == -1L) return

        // Keep the broadcast (and so the process) alive until the reminder is shown: when the app was not
        // running, Android may otherwise stop it as soon as onReceive returns, and the reminder is lost.
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = LauncherApp.instance.database.medicationDao()
                val med = dao.getById(medicationId)?.takeIf { it.active } ?: return@launch

                if (isEscalation) {
                    handleEscalation(ctx, med)
                    return@launch
                }

                if (isSnooze && !med.isPending) return@launch

                if (!isSnooze) {
                    dao.update(med.copy(isPending = true))
                    MedicationAlarmScheduler.scheduleAlarms(ctx, med)
                    // Plan de escalatie over 1 uur
                    scheduleEscalation(ctx, med)
                }

                showFullScreenNotification(ctx, med, label)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MedReceiver", "medication reminder $medicationId failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun scheduleEscalation(ctx: Context, med: Medication) {
        val alarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val escalationTime = System.currentTimeMillis() + (60 * 60 * 1000L) // 1 uur later

        val intent = Intent(ctx, MedicationAlarmReceiver::class.java).apply {
            putExtra("medication_id", med.id)
            putExtra("is_escalation", true)
            action = "com.seniorenlauncher.MED_ESCALATION_${med.id}"
        }

        val pendingIntent = PendingIntent.getBroadcast(
            ctx, (med.id + 8000).toInt(), intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, escalationTime, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, escalationTime, pendingIntent)
            }
        } catch (e: Exception) {
            Log.e("MedReceiver", "Escalation failed", e)
        }
    }

    private suspend fun handleEscalation(ctx: Context, med: Medication) {
        val dao = LauncherApp.instance.database.medicationDao()
        val currentMed = dao.getById(med.id)
        
        if (currentMed?.isPending == true) {
            // Not taken after an hour: tell the SOS contacts. Not waited for: the broadcast must end within a minute.
            CoroutineScope(Dispatchers.IO).launch {
                try { ContactNotice.send(ctx.applicationContext, i18n(R.string.let_op_uw_familielid_heeft, med.name, med.dose)) }
                catch (e: Exception) { Log.e("MedEscalation", "SOS contacts not told", e) }
            }

            // Log als gemist
            dao.insertLog(MedicationLog(
                medicationId = med.id, 
                date = System.currentTimeMillis(), 
                time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), 
                status = "MISSED"
            ))
        }
    }

    private fun showFullScreenNotification(ctx: Context, med: Medication, label: String) {
        val notificationId = (med.id + 5000).toInt()
        val tapIntent = com.seniorenlauncher.util.NavIntents.main(ctx).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("NAVIGATE_TO", "alarm_trigger")
            putExtra("ALARM_LABEL", "Medicijn: ${med.name}")
            putExtra("ALARM_ID", med.id)
            putExtra("MED_PHOTO", med.photoUri)
            action = "com.seniorenlauncher.MED_ALARM_${med.id}"
        }
        
        val pendingIntent = PendingIntent.getActivity(
            ctx, notificationId, tapIntent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(ctx, LauncherApp.CH_MEDS)
            .setContentTitle(i18n(R.string.tijd_voor_medicijnen))
            .setContentText(i18n(R.string.neem_nu_in, med.name, med.dose))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pendingIntent, true) 
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 800, 400, 800, 400, 800))
            .build()

        val notificationManager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, notification)
    }
}
