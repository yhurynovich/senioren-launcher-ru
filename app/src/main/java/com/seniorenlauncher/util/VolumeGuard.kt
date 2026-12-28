package com.seniorenlauncher.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.seniorenlauncher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * "Keep the ring volume": when the ring volume is turned down on the phone itself (a pocket press, a confused
 * tap on the volume keys) or the phone is put on vibrate or silent, the launcher sets it back, so the senior
 * keeps hearing calls. Off by default; a caregiver switches it on in Settings → Calls or with `#VOLUME_VAST ON`.
 *
 * - The level kept is a minimum: the one the phone has when the guard is switched on (full volume if the
 *   ringer is off then), or the one a caregiver sends with `#VOLUME n`. Turning it up on the phone is fine.
 * - A caregiver can still silence the phone on purpose: `#STIL ON` or `#VOLUME 0` pause the guard until
 *   `#STIL OFF` / `#VOLUME n` (or switching the guard on again). Do Not Disturb is never touched.
 * - It waits until the keys are let go, and leaves the phone alone while it rings or is in a call (a volume
 *   key then silences that one call); when a call comes in, the ring volume is set right first.
 *
 * Android has no way for an app to block the volume keys, so this puts the volume back afterwards. The state
 * is in SharedPreferences because the receiver needs it at once.
 */
object VolumeGuard {
    private const val TAG = "VolumeGuard"
    private const val PREFS = "volume_guard"
    private const val K_ON = "on"
    private const val K_LEVEL = "level"
    /** A caregiver silenced the phone (#STIL ON, #VOLUME 0): leave it until they undo it. */
    private const val K_QUIET = "quiet"

    /** Hidden in the SDK but sent by Android for every volume change. */
    private const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
    private const val EXTRA_STREAM = "android.media.EXTRA_VOLUME_STREAM_TYPE"

    /** Wait this long after the last change, so the volume keys are let go before it is set back. */
    private const val SETTLE_MS = 1200L
    /** While a call rings or is going on, look again this often. */
    private const val CALL_RECHECK_MS = 5000L

    data class State(val on: Boolean = false, val level: Int = 0, val max: Int = 0)

    private val _state = MutableStateFlow(State())
    /** For the Settings screen. */
    val state: StateFlow<State> = _state

    private val main = Handler(Looper.getMainLooper())
    @Volatile private var app: Context? = null
    private var started = false
    private val check = Runnable { enforce(showToast = true) }

    /** Called once from LauncherApp.onCreate: watches the volume and sets it right now (e.g. after a reboot). */
    fun start(context: Context) {
        if (started) return
        started = true
        val a = context.applicationContext
        app = a
        publish(a)
        val filter = IntentFilter().apply {
            addAction(VOLUME_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        // Both are sent by the system, which reaches a not-exported receiver.
        ContextCompat.registerReceiver(a, object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (i.action == VOLUME_CHANGED && i.getIntExtra(EXTRA_STREAM, -1) != AudioManager.STREAM_RING) return
                if (!isOn(c)) return
                later(SETTLE_MS)
            }
        }, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        main.post { enforce(showToast = false) }
    }

    /** Settings switch and `#VOLUME_VAST ON/OFF`. On: keeps the level the phone has now (full volume if it is off). */
    fun setOn(context: Context, on: Boolean) {
        val ctx = context.applicationContext
        val am = ctx.getSystemService(AudioManager::class.java) ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_RING)
        val now = if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) am.getStreamVolume(AudioManager.STREAM_RING) else 0
        val level = if (now > 0) now else max
        prefs(ctx).edit().putBoolean(K_ON, on).putInt(K_LEVEL, level).putBoolean(K_QUIET, false).apply()
        Log.i(TAG, if (on) "on: ring volume kept at $level/$max" else "off")
        publish(ctx)
        if (on) main.post { enforce(showToast = false) }
    }

    /** `#VOLUME n` (the phone's own scale): with the guard on, that becomes the level kept; 0 silences on purpose. */
    fun caregiverSetVolume(context: Context, level: Int) {
        val ctx = context.applicationContext
        if (!isOn(ctx)) return
        val e = prefs(ctx).edit()
        if (level <= 0) e.putBoolean(K_QUIET, true) else e.putInt(K_LEVEL, level).putBoolean(K_QUIET, false)
        e.apply()
        Log.i(TAG, if (level <= 0) "caregiver set volume 0: paused" else "caregiver set volume: kept at $level")
        publish(ctx)
        if (level > 0) main.post { enforce(showToast = false) }
    }

    /** `#STIL ON/OFF`: a caregiver silencing the phone pauses the guard until they switch silent mode off. */
    fun caregiverSilent(context: Context, silent: Boolean) {
        val ctx = context.applicationContext
        if (!isOn(ctx)) return
        prefs(ctx).edit().putBoolean(K_QUIET, silent).apply()
        Log.i(TAG, if (silent) "caregiver silenced the phone: paused" else "caregiver ended silent mode: guarding again")
        if (!silent) main.post { enforce(showToast = false) }
    }

    /** A call is coming in: make sure it can be heard before it rings for long. */
    fun beforeRinging(context: Context) {
        app = app ?: context.applicationContext
        main.post { enforce(showToast = false, ringing = true) }
    }

    fun isOn(context: Context): Boolean = prefs(context).getBoolean(K_ON, false)

    /** For #STATUS: "5/7", or null when the guard is off. */
    fun keptLevel(context: Context): String? {
        if (!isOn(context)) return null
        val max = context.getSystemService(AudioManager::class.java)?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: return null
        return "${prefs(context).getInt(K_LEVEL, max).coerceIn(1, max)}/$max"
    }

    private fun later(delayMs: Long) {
        main.removeCallbacks(check)
        main.postDelayed(check, delayMs)
    }

    private fun enforce(showToast: Boolean, ringing: Boolean = false) {
        val ctx = app ?: return
        val p = prefs(ctx)
        if (!p.getBoolean(K_ON, false) || p.getBoolean(K_QUIET, false)) return
        val am = ctx.getSystemService(AudioManager::class.java) ?: return
        // In a call (phone, Telegram, WhatsApp) or while it rings: a volume key then silences that one call.
        if (!ringing && am.mode != AudioManager.MODE_NORMAL) { later(CALL_RECHECK_MS); return }

        val max = am.getStreamMaxVolume(AudioManager.STREAM_RING)
        val want = p.getInt(K_LEVEL, max).coerceIn(1, max)
        var changed = false
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            try {
                am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                changed = true
            } catch (e: SecurityException) {
                // Leaving silent mode can need Do Not Disturb access.
                Log.w(TAG, "can't leave silent/vibrate: no Do Not Disturb access")
            }
        }
        val now = am.getStreamVolume(AudioManager.STREAM_RING)
        if (now < want) {
            try {
                am.setStreamVolume(AudioManager.STREAM_RING, want, 0)
                changed = true
            } catch (e: Exception) { Log.w(TAG, "set ring volume", e) }
        }
        if (!changed) return
        Log.i(TAG, "ring volume set back to $want/$max (was $now)${if (ringing) " for an incoming call" else ""}")
        if (showToast) {
            try { Toast.makeText(ctx, i18n(R.string.volume_guard_kept), Toast.LENGTH_LONG).show() } catch (e: Exception) {}
        }
    }

    private fun publish(ctx: Context) {
        val am = ctx.getSystemService(AudioManager::class.java)
        val max = am?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: 0
        val p = prefs(ctx)
        _state.value = State(p.getBoolean(K_ON, false), p.getInt(K_LEVEL, max).coerceIn(0, max), max)
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
