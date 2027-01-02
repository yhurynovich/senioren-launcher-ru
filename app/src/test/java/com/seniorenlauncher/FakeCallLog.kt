package com.seniorenlauncher

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CallLog
import com.seniorenlauncher.util.CallLogEntry
import org.robolectric.Robolectric

/** Android's list of calls, which Robolectric doesn't have. */
class FakeCallLog : ContentProvider() {
    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor {
        val c = CallLog.Calls.DATE
        val cursor = MatrixCursor(arrayOf(CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, c,
            CallLog.Calls.PHONE_ACCOUNT_ID, CallLog.Calls.NEW, CallLog.Calls.IS_READ))
        val since = if (selection?.contains("$c >= ?") == true) args!![0].toLong() else 0
        calls.filter { it.date >= since }.sortedByDescending { it.date }.forEach {
            cursor.addRow(arrayOf<Any?>(it.id, it.number, it.name, it.type, it.date, null, if (it.unseen) 1 else 0, if (it.unseen) 0 else 1))
        }
        return cursor
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?): Int {
        val ids = Regex("\\d+").findAll(selection!!.substringAfter("IN")).map { it.value.toLong() }.toSet()
        calls = calls.map { if (it.id in ids && values!!.getAsInteger(CallLog.Calls.NEW) == 0) it.copy(unseen = false) else it }
        context!!.contentResolver.notifyChange(uri, null)
        return ids.size
    }

    companion object {
        var calls = emptyList<CallLogEntry>()
        fun set(vararg entries: CallLogEntry) {
            calls = entries.toList()
            Robolectric.setupContentProvider(FakeCallLog::class.java, CallLog.AUTHORITY)
        }
    }
}
