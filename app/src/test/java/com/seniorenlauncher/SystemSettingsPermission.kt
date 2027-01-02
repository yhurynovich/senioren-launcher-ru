package com.seniorenlauncher

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import org.robolectric.Shadows.shadowOf

/** "Modify system settings", which is given on a page of Android and not with the other permissions. */
fun mayChangeSettings(context: Context, allowed: Boolean) =
    shadowOf(context.getSystemService(AppOpsManager::class.java)).setMode(
        AppOpsManager.OPSTR_WRITE_SETTINGS, Process.myUid(), context.packageName, if (allowed) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_ERRORED
    )
