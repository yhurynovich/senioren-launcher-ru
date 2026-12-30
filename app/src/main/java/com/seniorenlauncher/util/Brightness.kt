package com.seniorenlauncher.util

import android.content.Context
import android.content.res.Resources
import android.provider.Settings
import kotlin.math.roundToInt

/** Screen brightness in steps from 1 to 10, whatever scale the phone uses. */
object Brightness {
    private const val USUAL_MAX = 255

    /** The step the phone is at now; null when it doesn't say. */
    fun level(context: Context): Int? {
        val value = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, -1)
        return if (value < 0) null else level(value, max(context))
    }

    /** Needs the permission to change system settings. */
    fun set(context: Context, level: Int) {
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value(level, max(context)))
    }

    internal fun level(value: Int, max: Int): Int = (value * 10f / max).roundToInt().coerceIn(1, 10)

    internal fun value(level: Int, max: Int): Int = max * level.coerceIn(1, 10) / 10

    /** Android's scale ends at 255, but some makers use their own: 2047 on many Xiaomi phones, where 255 is dark. */
    private fun max(context: Context): Int = try {
        val id = context.resources.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android")
        if (id == 0) USUAL_MAX else context.resources.getInteger(id).takeIf { it > 0 } ?: USUAL_MAX
    } catch (_: Resources.NotFoundException) {
        USUAL_MAX
    }
}
