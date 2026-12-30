package com.seniorenlauncher.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.seniorenlauncher.util.BatteryCare
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** The daily charging reminder (see [BatteryCare]). */
class BatteryReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        BatteryCare.scheduleReminder(ctx) // tomorrow's
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { BatteryCare.remindIfNeeded(ctx) } catch (e: Exception) { Log.w("BatteryReceiver", "reminder", e) } finally { pending.finish() }
        }
    }
}
