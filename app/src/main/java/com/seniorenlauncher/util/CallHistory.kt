package com.seniorenlauncher.util

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.telecom.TelecomManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.seniorenlauncher.data.telegram.TgCallLog

data class CallLogEntry(
    val id: Long,
    val number: String,
    val name: String?,
    val type: Int,
    val date: Long,
    /** Telegram user id when this was a Telegram call (call back over Telegram). */
    val tgUserId: Long? = null,
    /** Android keeps for each missed call whether it was looked at. */
    val unseen: Boolean = false
) {
    /** The senior spoke with them, or tried to: whoever they missed before that needs no reminder any more. */
    val wasContact get() = type == CallLog.Calls.OUTGOING_TYPE || type == CallLog.Calls.INCOMING_TYPE
}

/** Everyone the senior called or was called by, with all calls of one person together, the newest call first. */
data class PersonCalls(val key: String, val calls: List<CallLogEntry>) {
    val last get() = calls.first()
    val name get() = calls.firstNotNullOfOrNull { it.name?.takeIf(String::isNotBlank) }
    /** A number to show and to call; null for a hidden number and for someone known only by Telegram. */
    val number get() = calls.map { it.number }.firstOrNull { n -> n.any(Char::isDigit) && !n.startsWith("-") && !n.startsWith("tg:") }
    val canCall get() = last.tgUserId != null || number != null
    /** Missed calls nobody looked at, or that came after the last talk with this person. */
    val new get() = calls.takeWhile { !it.wasContact }.filter { it.type == CallLog.Calls.MISSED_TYPE && it.unseen }
}

object CallHistory {
    private const val TAG = "CallHistory"
    const val DAY = 24 * 60 * 60 * 1000L
    private const val MAX_ROWS = 1000

    /** The calls since [since], the newest first; null without the permission to read them. */
    fun read(context: Context, since: Long): List<CallLogEntry>? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return null
        val found = mutableListOf<CallLogEntry>()
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI, null, "${CallLog.Calls.DATE} >= ?", arrayOf(since.toString()), CallLog.Calls.DATE + " DESC"
            )?.use {
                val id = it.getColumnIndex(CallLog.Calls._ID)
                val number = it.getColumnIndex(CallLog.Calls.NUMBER)
                val name = it.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val type = it.getColumnIndex(CallLog.Calls.TYPE)
                val date = it.getColumnIndex(CallLog.Calls.DATE)
                val account = it.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
                val new = it.getColumnIndex(CallLog.Calls.NEW)
                val isRead = it.getColumnIndex(CallLog.Calls.IS_READ)
                while (it.moveToNext() && found.size < MAX_ROWS) found += CallLogEntry(
                    id = it.getLong(id),
                    number = it.getString(number) ?: "",
                    name = it.getString(name),
                    type = it.getInt(type),
                    date = it.getLong(date),
                    tgUserId = if (account >= 0) TgCallLog.userIdFromAccount(it.getString(account)) else null,
                    unseen = new >= 0 && it.getInt(new) == 1 && (isRead < 0 || it.getInt(isRead) != 1)
                )
            }
        } catch (e: Exception) { Log.w(TAG, "can't read the calls", e) }
        return found
    }

    /** One entry per person. Phone and Telegram calls go together when Telegram shows the caller's number. */
    fun perPerson(calls: List<CallLogEntry>): List<PersonCalls> {
        fun numberKey(c: CallLogEntry) = if (c.number.startsWith("tg:") || c.number.startsWith("-")) "" else c.number.filter { it.isDigit() }.takeLast(9)
        val numberOfTgUser = calls.filter { it.tgUserId != null && numberKey(it).isNotEmpty() }.associate { it.tgUserId to numberKey(it) }
        return calls.groupBy { c ->
            numberKey(c).ifEmpty { numberOfTgUser[c.tgUserId] ?: c.tgUserId?.let { "tg:$it" } ?: "" }
        }.map { (key, theirs) -> PersonCalls(key, theirs.sortedByDescending { it.date }) }.sortedByDescending { it.last.date }
    }

    /** The senior looked at this person's calls: they are not "New" any more. */
    fun markSeen(context: Context, person: PersonCalls, othersAreNew: Boolean) {
        val ids = person.calls.filter { it.unseen }.map { it.id }
        if (ids.isEmpty()) return
        try {
            context.contentResolver.update(
                CallLog.Calls.CONTENT_URI,
                ContentValues().apply { put(CallLog.Calls.NEW, 0); put(CallLog.Calls.IS_READ, 1) },
                "${CallLog.Calls._ID} IN (${ids.joinToString(",")})", null
            )
            // Android's "missed calls" notification, once nothing in it is new (only the default phone app may).
            if (!othersAreNew) (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.cancelMissedCallsNotification()
        } catch (e: Exception) { Log.w(TAG, "can't mark the calls as seen", e) }
    }
}
