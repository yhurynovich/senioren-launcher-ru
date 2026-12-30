package com.seniorenlauncher.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.service.FallDetectionService
import com.seniorenlauncher.service.StepCounterService
import com.seniorenlauncher.util.AlarmScheduler
import com.seniorenlauncher.util.MedicationAlarmScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Sets alarms and reminders again and starts the background services after a restart, and after an update of the
 * launcher: the phone may not restart for months, and an alarm that an older version lost must come back.
 */
class BootReceiver : BroadcastReceiver() {
    private companion object { const val TAG = "BootReceiver" }

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == "android.intent.action.QUICKBOOT_POWERON" ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = LauncherApp.instance
                    val db = app.database
                    // (Restart-setup-after-reboot is handled when the app process starts: LauncherApp.)
                    // 1. Medication reminders and alarms first: Android forgets them on a reboot, and they
                    // matter most. Each step on its own, so one failure cannot skip the others.
                    step("medication reminders") {
                        db.medicationDao().getAllSync().forEach { med ->
                            if (med.active) step("medication ${med.id}") { MedicationAlarmScheduler.scheduleAlarms(ctx, med) }
                        }
                    }
                    step("alarms") {
                        db.alarmDao().getAllSync().forEach { alarm ->
                            if (alarm.enabled) step("alarm ${alarm.id}") { AlarmScheduler.scheduleAlarm(ctx, alarm) }
                        }
                    }

                    // 2. Background services. Android may refuse to start one (missing permission,
                    // background-start rules): that must not stop the others.
                    val settings = app.settingsRepository.settingsFlow.first()

                    // Telegram: stay reachable for calls after a reboot.
                    step("Telegram keep-alive") { com.seniorenlauncher.service.TgKeepAliveService.startIfNeeded(ctx) }

                    // Fall detection if enabled and permissions granted
                    if (settings.fallDetectionEnabled && hasFallDetectionPermissions(ctx)) {
                        step("fall detection") { ctx.startForegroundService(Intent(ctx, FallDetectionService::class.java)) }
                    }

                    // Step counter if permissions granted
                    if (hasFallDetectionPermissions(ctx)) {
                        step("step counter") { ctx.startForegroundService(Intent(ctx, StepCounterService::class.java)) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "boot restore failed", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private inline fun step(what: String, block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "after a restart or update: $what failed", e)
        }
    }

    private fun hasFallDetectionPermissions(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
