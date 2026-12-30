package com.seniorenlauncher.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.service.FallDetectionService
import kotlinx.coroutines.delay

/** Switching fall detection on and off, and whether it is really working: "on" in the settings is not enough. */
object FallDetection {
    /** How long the senior may get to say "I'm fine". */
    val SECONDS = 10..120

    enum class State {
        OFF,
        RUNNING,
        /** On, but Android was never asked, or said no. */
        NO_PERMISSION,
        /** On and allowed, but Android doesn't let it start from the background. [ensureRunning] does that when the launcher opens. */
        NOT_RUNNING
    }

    fun isPermitted(ctx: Context): Boolean {
        fun has(permission: String) = ContextCompat.checkSelfPermission(ctx, permission) == PackageManager.PERMISSION_GRANTED
        return (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || has(Manifest.permission.ACTIVITY_RECOGNITION)) &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || has(Manifest.permission.FOREGROUND_SERVICE_HEALTH))
    }

    fun state(ctx: Context, enabled: Boolean): State = when {
        !enabled -> State.OFF
        FallDetectionService.running -> State.RUNNING
        !isPermitted(ctx) -> State.NO_PERMISSION
        else -> State.NOT_RUNNING
    }

    suspend fun set(ctx: Context, on: Boolean) {
        LauncherApp.instance.settingsRepository.setFallDetection(on)
        if (on) ensureRunning(ctx) else ctx.stopService(Intent(ctx, FallDetectionService::class.java))
    }

    /** Starts it when it is switched on, allowed and not running yet. */
    fun ensureRunning(ctx: Context) {
        if (FallDetectionService.running || !isPermitted(ctx)) return
        try { ctx.startForegroundService(Intent(ctx, FallDetectionService::class.java)) }
        catch (e: Exception) { Log.w("FallDetection", "can't start now", e) }
    }

    /** [state], after giving the service a moment to start. */
    suspend fun settledState(ctx: Context, enabled: Boolean): State {
        repeat(20) {
            val s = state(ctx, enabled)
            if (s != State.NOT_RUNNING) return s
            delay(100)
        }
        return state(ctx, enabled)
    }
}
