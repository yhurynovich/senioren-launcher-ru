package com.seniorenlauncher.service

import android.telecom.Call.STATE_ACTIVE
import android.telecom.Call.STATE_DIALING
import android.telecom.Call.STATE_DISCONNECTED
import android.telecom.Call.STATE_HOLDING
import android.telecom.Call.STATE_RINGING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which of two phone calls is on screen, and how each one ended. */
class CallTrackerTest {
    private var time = 1_000L
    private val calls = CallTracker<String> { time }

    private fun shows(call: String?, state: Int) {
        assertEquals(call, calls.current)
        assertEquals(state, calls.state)
    }

    @Test fun aSecondCallerWhoGivesUpLeavesTheFirstCallOnScreen() {
        calls.add("anna", STATE_RINGING)
        calls.update("anna", STATE_ACTIVE)
        calls.add("bob", STATE_RINGING)
        shows("bob", STATE_RINGING)
        time += 5_000
        assertEquals(CallEnd(answered = false, activeMs = 0, cause = 7, endedAt = 6_000), calls.update("bob", STATE_DISCONNECTED) { 7 })
        shows("anna", STATE_ACTIVE)
        assertTrue(calls.remove("bob"))
        shows("anna", STATE_ACTIVE)
        // Bob's call doesn't change how long Anna's took.
        assertEquals(CallEnd(answered = true, activeMs = 5_000, cause = 0, endedAt = 6_000), calls.update("anna", STATE_DISCONNECTED))
    }

    @Test fun answeringTheSecondCallAndHangingUpGoesBackToTheFirst() {
        calls.add("anna", STATE_ACTIVE)
        calls.add("bob", STATE_RINGING)
        calls.update("anna", STATE_HOLDING)
        shows("bob", STATE_RINGING)
        calls.update("bob", STATE_ACTIVE)
        shows("bob", STATE_ACTIVE)
        calls.update("bob", STATE_DISCONNECTED)
        calls.remove("bob")
        shows("anna", STATE_HOLDING)
    }

    @Test fun oneCallFromStartToEnd() {
        assertTrue(calls.isEmpty)
        shows(null, STATE_DISCONNECTED)
        calls.add("anna", STATE_DIALING)
        shows("anna", STATE_DIALING)
        assertNull(calls.update("anna", STATE_ACTIVE))
        assertEquals(true, calls.update("anna", STATE_DISCONNECTED)?.answered)
        assertNull("it ends once", calls.update("anna", STATE_DISCONNECTED))
        shows("anna", STATE_DISCONNECTED)
        calls.remove("anna")
        shows(null, STATE_DISCONNECTED)
    }

    @Test fun aRejectedCallWasNeverHere() {
        calls.add("anna", STATE_ACTIVE)
        assertNull(calls.update("spam", STATE_DISCONNECTED))
        assertFalse(calls.remove("spam"))
        shows("anna", STATE_ACTIVE)
    }
}
