package com.seniorenlauncher.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** "Modify system settings": needed for the screen brightness and the screen timeout (#HELDER, #SCHERM_TIJD), for nothing else. */
object DisplaySettings {
    fun allowed(context: Context): Boolean = Settings.System.canWrite(context)

    fun askPermission(context: Context) {
        val app = Uri.parse("package:${context.packageName}")
        startFirst(context, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, app), Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
    }
}

/** The official Telegram app. The launcher has its own Telegram screens, but an account can only be made in that app. */
object TelegramApp {
    const val PACKAGE = "org.telegram.messenger"
    private val PACKAGES = listOf(PACKAGE, "org.telegram.messenger.web", "org.thunderdog.challegram")

    fun installed(context: Context): String? = PACKAGES.firstOrNull { context.packageManager.getLaunchIntentForPackage(it) != null }

    /** Google Play when the phone has it, else another store, else Telegram's own page. */
    fun install(context: Context) {
        val page = Uri.parse("market://details?id=$PACKAGE")
        startFirst(context, Intent(Intent.ACTION_VIEW, page).setPackage("com.android.vending"), Intent(Intent.ACTION_VIEW, page),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://telegram.org/android")))
    }

    fun open(context: Context) {
        installed(context)?.let { context.packageManager.getLaunchIntentForPackage(it) }?.let { startFirst(context, it) }
    }
}

/** The first of these pages that this phone has. */
private fun startFirst(context: Context, vararg pages: Intent) {
    for (page in pages) {
        try {
            context.startActivity(page.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) { }
    }
}
