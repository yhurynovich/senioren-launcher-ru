package com.seniorenlauncher.util

import android.content.Context
import android.media.AudioManager
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/** The "Louder" button on the call screens: one step per tap, for phone calls and Telegram calls alike. */
object CallVolume {
    /** AudioManager.STREAM_BLUETOOTH_SCO, which is hidden: a Bluetooth headset can have a volume of its own. */
    private const val STREAM_BLUETOOTH = 6

    private fun audio(ctx: Context) = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Suppress("DEPRECATION")
    private fun stream(am: AudioManager) = if (am.isBluetoothScoOn) STREAM_BLUETOOTH else AudioManager.STREAM_VOICE_CALL

    fun isLoudest(ctx: Context): Boolean = try {
        val am = audio(ctx)
        val s = stream(am)
        am.getStreamVolume(s) >= am.getStreamMaxVolume(s)
    } catch (e: Exception) { false }

    fun louder(ctx: Context) {
        try {
            val am = audio(ctx)
            am.adjustStreamVolume(stream(am), AudioManager.ADJUST_RAISE, 0)
        } catch (e: Exception) { Log.w("CallVolume", "louder", e) }
    }
}

/**
 * Whether the call can't get any louder, and what raises it a step. Earpiece, speaker and headset each have their own
 * volume, and the buttons on the side change it too, so it is looked up again every second.
 */
@Composable
fun rememberCallVolume(): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    var loudest by remember { mutableStateOf(CallVolume.isLoudest(context)) }
    LaunchedEffect(Unit) { while (true) { loudest = CallVolume.isLoudest(context); delay(1000) } }
    return loudest to {
        CallVolume.louder(context)
        loudest = CallVolume.isLoudest(context)
    }
}
