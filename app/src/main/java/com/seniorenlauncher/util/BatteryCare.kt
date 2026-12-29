package com.seniorenlauncher.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.data.telegram.TelegramClient
import com.seniorenlauncher.receiver.BatteryReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.atomic.AtomicBoolean

/**
 * A phone that dies unnoticed can't ring or send an SOS.
 * - "Battery SMS": below [LOW] % the SOS contacts get one message, and the next one only after the phone
 *   was charged.
 * - "Charging reminder": a notification for the senior at [REMIND_HOUR]:00 when the phone isn't charging.
 */
object BatteryCare {
    private const val TAG = "BatteryCare"
    const val LOW = 15
    /** Charged to at least this: the next time it runs low is news again. */
    const val CHARGED = 25
    /** From here on the phone lasts the night. */
    const val ENOUGH = 80
    const val REMIND_HOUR = 22
    private const val NOTIF_ID = 47300
    private const val REQUEST = 4712
    private const val PREFS = "battery_care"
    private const val KEY_TOLD = "told"

    data class Battery(val level: Int, val charging: Boolean)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sending = AtomicBoolean(false)
    @Volatile private var registered = false
    @Volatile private var lastTried = -1

    // ---- the rules ------------------------------------------------------------------------------

    fun shouldTell(b: Battery, alreadyTold: Boolean) = !b.charging && b.level in 1 until LOW && !alreadyTold
    fun shouldRemind(b: Battery) = !b.charging && b.level in 0 until ENOUGH

    /** The next [REMIND_HOUR]:00 after [from], in the phone's time zone. */
    fun nextReminder(from: Long): Long = Calendar.getInstance().apply {
        timeInMillis = from
        set(Calendar.HOUR_OF_DAY, REMIND_HOUR); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= from) add(Calendar.DAY_OF_YEAR, 1)
    }.timeInMillis

    fun read(i: Intent?): Battery? {
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: return null
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        return Battery(level * 100 / scale, i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0)
    }

    // ---- watching -------------------------------------------------------------------------------

    /**
     * Android doesn't deliver battery broadcasts to a receiver in the manifest (Android 8+), so this one lives
     * in the app's process. That runs all the time: the launcher is the home screen.
     */
    fun start(app: Context) {
        if (registered) return
        registered = true
        ContextCompat.registerReceiver(app, object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { read(i)?.let { onBattery(app, it) } }
        }, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        scheduleReminder(app)
    }

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    internal fun onBattery(ctx: Context, b: Battery) {
        if (b.charging) ctx.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
        val told = prefs(ctx).getBoolean(KEY_TOLD, false)
        if (b.level >= CHARGED) {
            lastTried = -1
            if (told) prefs(ctx).edit().putBoolean(KEY_TOLD, false).apply()
            return
        }
        // Nobody reached (no signal)? Try again when the battery has gone down another percent.
        if (!shouldTell(b, told) || b.level == lastTried || !sending.compareAndSet(false, true)) return
        lastTried = b.level
        scope.launch {
            try {
                if (LauncherApp.instance.settingsRepository.settingsFlow.first().batteryAlertEnabled && tellContacts(ctx, b.level)) {
                    prefs(ctx).edit().putBoolean(KEY_TOLD, true).apply()
                }
            } catch (e: Exception) { Log.w(TAG, "battery message", e) } finally { sending.set(false) }
        }
    }

    /**
     * SMS to every SOS contact, or Telegram for those it doesn't reach. No 🆘 marker: this must not sound the
     * caregiver alarm. It starts with "🔋 14%", which the Nanny app reads as the battery level.
     */
    private suspend fun tellContacts(ctx: Context, level: Int): Boolean {
        val contacts = LauncherApp.instance.database.contactDao().getSosContactsSync()
        if (contacts.isEmpty()) return false
        val text = "🔋 $level% " + i18n(R.string.bat_low_message)
        val canSms = SimUtil.hasUsableSim(ctx) &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        val missed = contacts.filterNot { canSms && SmsSender.sendConfirmed(ctx, it.phoneNumber, text) }
        var told = contacts.size - missed.size
        if (missed.isNotEmpty() && TelegramClient.awaitReady(ctx)) {
            for (c in missed) {
                val chat = TelegramClient.chatForPhone(c.phoneNumber) ?: continue
                if (TelegramClient.sendTextConfirmed(chat, text)) told++
            }
        }
        Log.i(TAG, "battery $level%: told $told of ${contacts.size} SOS contacts")
        return told > 0
    }

    // ---- the reminder ---------------------------------------------------------------------------

    /** Set at every start of the app (a reboot starts it too, and Android forgets alarms then). */
    fun scheduleReminder(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(ctx, REQUEST, Intent(ctx, BatteryReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val at = nextReminder(System.currentTimeMillis())
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    suspend fun remindIfNeeded(ctx: Context) {
        val app = LauncherApp.instance
        if (!app.settingsRepository.settingsFlow.first().chargingReminderEnabled) return
        // A caregiver may have the launcher only for the 🆘 alarm: don't remind them about their own phone.
        if (!AppLauncher.isDefaultHome(ctx) && app.database.contactDao().getSosContactsSync().isEmpty()) return
        val b = read(ctx.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))) ?: return
        if (shouldRemind(b)) showReminder(ctx, b.level)
    }

    internal fun showReminder(ctx: Context, level: Int) {
        val open = PendingIntent.getActivity(ctx, NOTIF_ID, NavIntents.main(ctx), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, LauncherApp.CH_BATTERY)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle(i18n(R.string.bat_charge_title))
            .setContentText(i18n(R.string.bat_charge_text, level))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open).setAutoCancel(true)
            .setTimeoutAfter(10 * 60 * 60 * 1000L) // no longer of use in the morning
            .build()
        try { ctx.getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, n) } catch (e: Exception) { Log.w(TAG, "reminder", e) }
    }
}
