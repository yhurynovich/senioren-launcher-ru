package com.seniorenlauncher.util

import android.content.Context
import android.util.Log
import com.seniorenlauncher.remote.CommandSource

/**
 * Limits on remote commands: so many command messages an hour, and after [MAX_WRONG_PINS] wrong PINs no PIN command
 * for an hour. SMS senders can be faked, so a 4-digit PIN must not be guessable by sending thousands of messages.
 *
 * Counted per way in. A faked SMS can use up the limit of SMS, but it must not lock out a caregiver on Telegram, where
 * the sender can't be faked, or one whose Nanny app sends encrypted commands.
 * Kept in private prefs that are not backed up.
 */
object RemoteCommandGuard {
    private const val TAG = "RemoteCommandGuard"
    private const val PREFS = "remote_commands"
    private const val HOUR = 60 * 60 * 1000L
    const val MAX_PER_HOUR = 20
    /** Encrypted messages can't be faked: this only stops a Nanny that runs wild. */
    const val MAX_SEALED_PER_HOUR = 60
    const val MAX_WRONG_PINS = 3

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Messages: per sender, so that one number that is being faked doesn't stop the other caregivers. */
    private fun messages(context: Context, s: CommandSource) = s.sealedBy?.let { "sealed:$it" } ?: when (s) {
        is CommandSource.Sms -> "sms:" + PhoneMatch.normalize(s.number, PhoneMatch.countryIso(context))
        is CommandSource.Telegram -> "tg:${s.userId}"
    }

    /** PINs: all SMS senders together, or each faked number would give three more guesses. */
    private fun pins(s: CommandSource) = s.sealedBy?.let { "sealed:$it" } ?: when (s) {
        is CommandSource.Sms -> "sms"
        is CommandSource.Telegram -> "tg:${s.userId}"
    }

    /** Counts one command message; false when the hourly limit is used up (the message is then ignored). */
    @Synchronized
    fun allowMessage(context: Context, source: CommandSource): Boolean {
        val now = System.currentTimeMillis()
        val p = prefs(context)
        val key = "times:" + messages(context, source)
        val recent = (p.getString(key, "") ?: "").split(',').mapNotNull { it.toLongOrNull() }.filter { now - it in 0 until HOUR }
        val most = if (source.sealedBy != null) MAX_SEALED_PER_HOUR else MAX_PER_HOUR
        if (recent.size >= most) { Log.w(TAG, "too many command messages this hour from ${source.describe()}, ignored"); return false }
        p.edit().putString(key, (recent + now).joinToString(",")).apply()
        return true
    }

    fun isLockedOut(context: Context, source: CommandSource): Boolean =
        prefs(context).getLong("locked_until:" + pins(source), 0) > System.currentTimeMillis()

    @Synchronized
    fun wrongPin(context: Context, source: CommandSource) {
        val p = prefs(context)
        val way = pins(source)
        val fails = p.getInt("fails:$way", 0) + 1
        if (fails >= MAX_WRONG_PINS) {
            Log.w(TAG, "$fails wrong PINs: PIN commands blocked for an hour (${source.describe()})")
            p.edit().putInt("fails:$way", 0).putLong("locked_until:$way", System.currentTimeMillis() + HOUR).apply()
        } else {
            p.edit().putInt("fails:$way", fails).apply()
        }
    }

    fun goodPin(context: Context, source: CommandSource) { prefs(context).edit().putInt("fails:" + pins(source), 0).apply() }
}
