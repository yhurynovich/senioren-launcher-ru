package com.seniorenlauncher

import org.junit.rules.ExternalResource

/**
 * Every test starts the app with a new database, and Robolectric cuts its connection when the test ends.
 * Work still going on in Room then fails, and the next test gets the blame (UncaughtExceptionsBeforeTest).
 * Closing waits for that work. Use a low order, so that it comes after the screen is gone.
 */
class CloseDatabase : ExternalResource() {
    override fun after() = LauncherApp.instance.database.close()
}
