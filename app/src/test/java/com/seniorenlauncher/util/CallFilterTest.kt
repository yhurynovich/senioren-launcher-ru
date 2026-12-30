package com.seniorenlauncher.util

import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.util.CallFilter.Verdict.BLOCKED
import com.seniorenlauncher.util.CallFilter.Verdict.RING
import com.seniorenlauncher.util.CallFilter.Verdict.UNKNOWN
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Family must get through the Anti-Scam Filter however their number was saved; blocked numbers must not. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CallFilterTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()

    @Test fun oneNumberWrittenInDifferentWays() {
        for (saved in listOf("2025550143", "(202) 555-0143", "1 202 555 0143", "+1 202-555-0143", "12025550143")) {
            assertTrue(saved, CallFilter.same(saved, "+12025550143", "US"))
        }
        for (saved in listOf("0612345678", "06-12345678", "0031612345678", "31612345678", "+31 6 12345678")) {
            assertTrue(saved, CallFilter.same(saved, "+31612345678", "NL"))
        }
        assertTrue(CallFilter.same("8 (912) 345-67-89", "+79123456789", "RU"))
        assertTrue("short numbers", CallFilter.same("1233", "1233", "NL"))
    }

    @Test fun otherNumbersStayOther() {
        assertFalse(CallFilter.same("2025550143", "+12025550144", "US"))
        assertFalse("the same ending abroad", CallFilter.same("0612345678", "+32612345678", "NL"))
        assertFalse("part of a number", CallFilter.same("2025550143", "5550143", "US"))
        assertFalse("hidden", CallFilter.same("2025550143", "", "US"))
        assertFalse(CallFilter.same("", "", "US"))
    }

    private fun decide(number: String, filter: Boolean, contacts: List<String> = emptyList(), blocked: List<String> = emptyList(), emergency: Boolean = false) =
        runBlocking { CallFilter.decide(number, filter, emergency, blocked, "US") { contacts.any { CallFilter.same(it, number, "US") } } }

    @Test fun theFilter() {
        val family = listOf("(202) 555-0143")
        assertEquals(RING, decide("+12025550143", filter = true, contacts = family))
        assertEquals(UNKNOWN, decide("+12025550199", filter = true, contacts = family))
        assertEquals("hidden number", UNKNOWN, decide("", filter = true, contacts = family))
        assertEquals("the emergency service calls back", RING, decide("+12025550199", filter = true, emergency = true))
        assertEquals("filter off", RING, decide("+12025550199", filter = false))
    }

    @Test fun blockedNumbers() {
        val blocked = listOf("2025550143")
        assertEquals(BLOCKED, decide("+12025550143", filter = false, blocked = blocked))
        assertEquals("another number", RING, decide("+12025550199", filter = false, blocked = blocked))
        assertEquals("a hidden number isn't a blocked one", RING, decide("", filter = false, blocked = blocked))
    }
}
