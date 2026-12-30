package com.seniorenlauncher.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.telegram.TelegramClient

/** A message to the SOS contacts that is not an alarm: battery low, medicine not taken. */
object ContactNotice {
    /**
     * SMS to every SOS contact, or Telegram for those it doesn't reach (all of them without a SIM card). Returns how
     * many were reached. Never start [text] with the 🆘 marker: that sounds the caregivers' alarm.
     */
    suspend fun send(ctx: Context, text: String): Int {
        val contacts = LauncherApp.instance.database.contactDao().getSosContactsSync()
        if (contacts.isEmpty()) return 0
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
        return told
    }
}
