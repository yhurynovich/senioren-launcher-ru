package com.seniorenlauncher.remote

import android.content.Context
import android.util.Log
import com.seniorenlauncher.util.PhoneMatch
import org.json.JSONArray
import org.json.JSONObject

/**
 * The caregivers' Nanny apps that are connected with encryption ([PairCrypto] tells how): keeps the keys and opens and
 * seals the messages. Who may send commands, and the PIN, stay the business of [RemoteCommands]. Commands typed by
 * hand aren't encrypted and keep working.
 *
 * Kept in private prefs that are not backed up: on another phone the Nanny connects anew.
 */
object SecureChannel {
    private const val TAG = "SecureChannel"
    internal const val PREFS = "secure_channel"
    /** More phones than this for one SOS contact: the oldest connection goes. */
    private const val MAX_PER_CONTACT = 3
    private const val MAX_REMOVED = 200

    /** One connected Nanny, for the list in Settings. */
    data class Connection(val id: String, val number: String, val code: String, val since: Long)

    sealed interface Result {
        /** The message, and the connection it came by (its answers go back the same way). */
        class Text(val id: String, val text: String) : Result
        /** Sealed for a connection this phone doesn't have (any more). */
        object Unknown : Result
        /** Changed on the way, or sent before: not to be answered. */
        object Refused : Result
    }

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    private fun load(c: Context): List<JSONObject> = JSONArray(prefs(c).getString("connections", "[]")).objects()
    private fun save(c: Context, all: List<JSONObject>) { prefs(c).edit().putString("connections", JSONArray(all).toString()).commit() }
    private fun key(o: JSONObject, name: String) = PairCrypto.decode(o.getString(name))!!

    /** This phone's own key pair, made once. */
    @Synchronized
    private fun own(c: Context): PairCrypto.Own {
        val p = prefs(c)
        val private = p.getString("private", null)
        val public = p.getString("public", null)
        if (private != null && public != null) return PairCrypto.Own(PairCrypto.decode(private)!!, PairCrypto.decode(public)!!)
        return PairCrypto.newKeyPair().also {
            p.edit().putString("private", PairCrypto.encode(it.privateKey)).putString("public", PairCrypto.encode(it.publicKey)).commit()
        }
    }

    fun publicKey(c: Context): ByteArray = own(c).publicKey

    /** A Nanny that asks to connect: its keys and the PIN it sent. Nothing is kept yet. */
    class Request internal constructor(internal val keys: PairCrypto.Keys, val pin: String) { val id get() = keys.id }

    /** Step 3: null when it can't be read (made for another key, or damaged). */
    fun request(c: Context, payload: ByteArray): Request? {
        if (payload.size <= PairCrypto.PUBLIC_SIZE) return null
        val nanny = payload.copyOf(PairCrypto.PUBLIC_SIZE)
        val own = own(c)
        val keys = PairCrypto.agree(own.privateKey, nanny, nannyPublic = nanny, launcherPublic = own.publicKey) ?: return null
        val opened = PairCrypto.open(keys.toLauncher, payload.copyOfRange(PairCrypto.PUBLIC_SIZE, payload.size)) ?: return null
        return Request(keys, opened.text)
    }

    /**
     * Step 4, after the PIN was checked. The same request again (its answer got lost) changes nothing: starting to
     * count anew would let old messages in. False for a connection that was removed here.
     */
    @Synchronized
    fun connect(c: Context, request: Request, number: String): Boolean {
        val k = request.keys
        if (k.id in removed(c)) return false
        val all = load(c)
        if (all.any { it.getString("id") == k.id }) return true
        val iso = PhoneMatch.countryIso(c)
        val whose = PhoneMatch.normalize(number, iso)
        val theirs = all.filter { it.getString("number") == whose }.sortedBy { it.getLong("since") }
        val drop = theirs.take((theirs.size - MAX_PER_CONTACT + 1).coerceAtLeast(0)).map { it.getString("id") }
        val new = JSONObject().put("id", k.id).put("number", whose).put("code", k.code).put("since", System.currentTimeMillis())
            .put("in", PairCrypto.encode(k.toLauncher)).put("out", PairCrypto.encode(k.toNanny)).put("last", 0L).put("seen", JSONArray())
        forget(c, drop)
        save(c, all.filter { it.getString("id") !in drop } + new)
        Log.i(TAG, "connected with ${PhoneMatch.mask(number)}")
        return true
    }

    @Synchronized
    fun open(c: Context, message: String): Result {
        val sealed = PairCrypto.sealedPayload(message) ?: return Result.Refused
        val id = PairCrypto.idOf(sealed) ?: return Result.Refused
        val all = load(c)
        val o = all.firstOrNull { it.getString("id") == id } ?: return Result.Unknown
        val opened = PairCrypto.open(key(o, "in"), sealed) ?: run { Log.w(TAG, "a message that is not from the Nanny, ignored"); return Result.Refused }
        val seen = o.getJSONArray("seen")
        val received = PairCrypto.Received((0 until seen.length()).map { seen.getLong(it) })
        if (!received.accept(opened.number)) { Log.w(TAG, "a message that was received before, ignored"); return Result.Refused }
        o.put("seen", JSONArray(received.numbers()))
        save(c, all)
        return Result.Text(id, opened.text)
    }

    /** [text] for the Nanny of connection [id]; null when that is gone (then nothing may be sent: it would be readable). */
    @Synchronized
    fun seal(c: Context, id: String, text: String): String? {
        val all = load(c)
        val o = all.firstOrNull { it.getString("id") == id } ?: return null
        val number = PairCrypto.nextNumber(o.getLong("last"))
        o.put("last", number)
        save(c, all)
        return PairCrypto.sealedMessage(PairCrypto.seal(key(o, "out"), id, number, text))
    }

    fun connections(c: Context): List<Connection> =
        load(c).map { Connection(it.getString("id"), it.getString("number"), it.getString("code"), it.getLong("since")) }

    @Synchronized
    fun remove(c: Context, id: String) {
        forget(c, listOf(id))
        save(c, load(c).filter { it.getString("id") != id })
    }

    /** Removed connections stay known by their id: someone who kept the old request must not get it back with it. */
    private fun removed(c: Context): List<String> = prefs(c).getString("removed", "").orEmpty().split(',').filter { it.isNotEmpty() }
    private fun forget(c: Context, ids: List<String>) {
        if (ids.isNotEmpty()) prefs(c).edit().putString("removed", (removed(c) + ids).takeLast(MAX_REMOVED).joinToString(",")).commit()
    }
}
