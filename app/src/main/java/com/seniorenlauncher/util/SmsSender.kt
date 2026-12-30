package com.seniorenlauncher.util

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

object SmsSender {
    private const val TAG = "SmsSender"

    /** Sends an SMS and waits (at most 30 s) until the network took it. False when it failed. */
    suspend fun sendConfirmed(context: Context, number: String, text: String): Boolean {
        val sms = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getSystemService(SmsManager::class.java)
            else @Suppress("DEPRECATION") SmsManager.getDefault()) ?: return false
        val parts = try { sms.divideMessage(text) } catch (e: Exception) { arrayListOf(text) }
        val action = "com.seniorenlauncher.SMS_SENT." + System.nanoTime()
        val done = CompletableDeferred<Boolean>()
        var remaining = parts.size
        var allOk = true
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (resultCode != Activity.RESULT_OK) allOk = false
                remaining -= 1
                if (remaining <= 0) done.complete(allOk)
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
        return try {
            val sent = ArrayList(parts.indices.map { idx ->
                PendingIntent.getBroadcast(context, idx, Intent(action).setPackage(context.packageName),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
            })
            if (parts.size == 1) sms.sendTextMessage(number, null, text, sent[0], null)
            else sms.sendMultipartTextMessage(number, null, parts, sent, null)
            withTimeoutOrNull(30_000) { done.await() } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "SMS to ${PhoneMatch.mask(number)} failed", e)
            false
        } finally {
            try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
        }
    }
}
