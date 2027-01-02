package com.seniorenlauncher.service

import android.content.Context
import android.util.Log
import com.seniorenlauncher.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

/** One notification that came in: which app, from whom ([title]) and when. Never what it said. */
data class PastNotification(val key: String, val packageName: String, val title: String, val time: Long)

/**
 * What came in the last days, for "I heard a sound, what was it?". It stays on this phone: the file is not backed up,
 * and the text of messages is not in it.
 */
object NotificationHistory {
    private const val TAG = "NotificationHistory"
    const val FILE = "notification_history.json"
    const val MAX = 50
    const val KEEP_MS = 3 * 24 * 3_600_000L
    /** An app that shows its notification again within this time is telling about the same thing. */
    private const val SAME_MS = 60_000L

    private val _list = MutableStateFlow<List<PastNotification>>(emptyList())
    /** Newest first. */
    val list: StateFlow<List<PastNotification>> = _list
    private var loaded = false

    /** The list after [new] came in. */
    internal fun with(list: List<PastNotification>, new: PastNotification, now: Long): List<PastNotification> {
        val again = list.any { it.key == new.key && it.title == new.title && new.time - it.time < SAME_MS }
        if (again || new.title.isBlank()) return fresh(list, now)
        // The official Telegram app tells about the launcher's own Telegram messages too: only the launcher's is listed.
        val twin = list.firstOrNull { it.title == new.title && abs(new.time - it.time) < SAME_MS && (isTwin(it, new) || isTwin(new, it)) }
        if (twin != null && isTwin(new, twin)) return fresh(list, now)
        return fresh((list - setOfNotNull(twin) + new).sortedByDescending { it.time }, now)
    }

    /** [a] can be the Telegram app's notification of the message in the launcher's [b]. */
    private fun isTwin(a: PastNotification, b: PastNotification) = a.packageName in NotificationListener.TELEGRAM_APPS && b.packageName == BuildConfig.APPLICATION_ID

    private fun fresh(list: List<PastNotification>, now: Long) = list.filter { now - it.time < KEEP_MS }.take(MAX)

    private fun file(c: Context) = File(c.applicationContext.filesDir, FILE)

    @Synchronized
    fun load(c: Context, now: Long = System.currentTimeMillis()) {
        if (!loaded) {
            loaded = true
            _list.value = try {
                if (!file(c).exists()) emptyList() else JSONArray(file(c).readText()).let { a ->
                    (0 until a.length()).map { a.getJSONObject(it) }.map { PastNotification(it.getString("key"), it.getString("app"), it.getString("title"), it.getLong("time")) }
                }
            } catch (e: Exception) { Log.w(TAG, "unreadable, started again: ${e.javaClass.simpleName}"); emptyList() }
        }
        val fresh = fresh(_list.value, now)
        if (fresh != _list.value) save(c, fresh)
    }

    @Synchronized
    fun add(c: Context, new: PastNotification, now: Long = System.currentTimeMillis()) {
        load(c, now)
        val list = with(_list.value, new, now)
        if (list != _list.value) save(c, list)
    }

    @Synchronized
    fun clear(c: Context) {
        loaded = true
        _list.value = emptyList()
        file(c).delete()
    }

    private fun save(c: Context, list: List<PastNotification>) {
        _list.value = list
        try {
            file(c).writeText(JSONArray(list.map { JSONObject().put("key", it.key).put("app", it.packageName).put("title", it.title).put("time", it.time) }).toString())
        } catch (e: Exception) { Log.w(TAG, "not saved", e) }
    }

    /** For tests: as after a restart of the app. */
    internal fun forgetLoaded() { loaded = false; _list.value = emptyList() }
}
