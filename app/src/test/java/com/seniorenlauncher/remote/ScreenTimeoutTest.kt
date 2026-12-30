package com.seniorenlauncher.remote

import org.junit.Assert.assertEquals
import org.junit.Test

/** #SCHERM_TIJD takes minutes: 1 used to give 30 seconds and 2 one minute. */
class ScreenTimeoutTest {
    private fun minutes(command: String) = RemoteCommands.screenTimeoutMs(command) / 60_000.0

    @Test fun theNumberIsMinutes() {
        assertEquals(1.0, minutes("#SCHERM_TIJD 1"), 0.0)
        assertEquals(2.0, minutes("#SCHERM_TIJD 2"), 0.0)
        assertEquals(5.0, minutes("#SCHERM_TIJD 5"), 0.0)
        assertEquals(10.0, minutes("#SCHERM_TIJD 10"), 0.0)
        assertEquals(15.0, minutes("#SCHERM_TIJD 15 min"), 0.0)
    }

    @Test fun maxIsHalfAnHour() {
        assertEquals(30.0, minutes("#SCHERM_TIJD MAX"), 0.0)
        assertEquals(30.0, minutes("#SCHERM_TIJD max"), 0.0)
        assertEquals("never longer", 30.0, minutes("#SCHERM_TIJD 99"), 0.0)
    }

    @Test fun withoutANumberOneMinute() {
        assertEquals(1.0, minutes("#SCHERM_TIJD"), 0.0)
        assertEquals("never off at once", 1.0, minutes("#SCHERM_TIJD 0"), 0.0)
        assertEquals(1.0, minutes("#SCHERM_TIJD long"), 0.0)
    }
}
