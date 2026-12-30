package com.seniorenlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.io.File

/**
 * Only in the "coverage" build for the test phone: writes which code has run so far to files/coverage.ec.
 * Ask for it with `am broadcast -n com.seniorenlauncher/.CoverageReceiver`; without it the numbers are lost
 * when the app stops.
 */
class CoverageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val agent = Class.forName("org.jacoco.agent.rt.RT").getMethod("getAgent").invoke(null)!!
        val data = agent.javaClass.getMethod("getExecutionData", Boolean::class.javaPrimitiveType).invoke(agent, false) as ByteArray
        File(context.filesDir, "coverage.ec").writeBytes(data)
        resultData = "${data.size} bytes"
    }
}
