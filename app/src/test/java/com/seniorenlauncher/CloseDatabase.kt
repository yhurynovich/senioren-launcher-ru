package com.seniorenlauncher

import org.junit.rules.ExternalResource
import org.robolectric.RuntimeEnvironment

/**
 * Every test starts the app with a new database, and Robolectric cuts its connection when the test ends.
 * Work still going on in Room then fails, and the next test gets the blame (UncaughtExceptionsBeforeTest).
 * Closing waits for that work. Use a low order, so that it comes after the screen is gone.
 * Not for tests with another `application` in their @Config: they have no database.
 */
class CloseDatabase : ExternalResource() {
    override fun after() = (RuntimeEnvironment.getApplication() as LauncherApp).database.close()
}
