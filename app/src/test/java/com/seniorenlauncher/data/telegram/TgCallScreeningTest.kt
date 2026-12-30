package com.seniorenlauncher.data.telegram

import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.data.telegram.TgCallScreening.Caller
import com.seniorenlauncher.util.CallFilter
import com.seniorenlauncher.util.CallFilter.Verdict.BLOCKED
import com.seniorenlauncher.util.CallFilter.Verdict.RING
import com.seniorenlauncher.util.CallFilter.Verdict.UNKNOWN
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Anti-Scam Filter and blocked numbers count for Telegram calls too. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TgCallScreeningTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()
    private val anna = "+31612345678"
    private val accounts = mapOf(anna to 7L, "0687654321" to 9L)
    private var lookups = 0

    private fun check(caller: Caller, filter: Boolean = true, emergency: Boolean = false, blocked: List<String> = emptyList()) = runBlocking {
        TgCallScreening.decide(caller, filter, emergency, blocked, listOf(anna), "NL",
            inPhoneBook = { n -> CallFilter.same(anna, n, "NL") }, accountOf = { lookups++; accounts[it] })
    }

    @Test fun strangersDontRing() {
        assertEquals(UNKNOWN, check(Caller(5, "31600000000", false)))
        assertEquals("hidden number", UNKNOWN, check(Caller(5, "", false)))
        assertEquals("filter off", RING, check(Caller(5, "", false), filter = false))
        assertEquals("after an emergency call", RING, check(Caller(5, "", false), emergency = true))
    }

    @Test fun familyDoes() {
        assertEquals(RING, check(Caller(7, "31612345678", false)))
        assertEquals("a contact on Telegram", RING, check(Caller(5, "", true)))
        assertEquals(0, lookups)
        assertEquals("hidden number, but Anna's account", RING, check(Caller(7, "", false)))
        assertTrue(lookups > 0)
    }

    @Test fun blockedNumbers() {
        val blocked = listOf("0687654321")
        assertEquals(BLOCKED, check(Caller(9, "31687654321", true), filter = false, blocked = blocked))
        assertEquals("also with a hidden number", BLOCKED, check(Caller(9, "", true), filter = false, blocked = blocked))
        assertEquals(RING, check(Caller(5, "", false), filter = false, blocked = blocked))
    }
}
