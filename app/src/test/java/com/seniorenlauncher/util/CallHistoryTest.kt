package com.seniorenlauncher.util

import android.provider.CallLog.Calls.INCOMING_TYPE
import android.provider.CallLog.Calls.MISSED_TYPE
import android.provider.CallLog.Calls.OUTGOING_TYPE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** One row per person in the recent calls, and which missed calls are still new. */
class CallHistoryTest {
    private fun call(date: Long, number: String, type: Int = MISSED_TYPE, unseen: Boolean = type == MISSED_TYPE, name: String? = null, tg: Long? = null) =
        CallLogEntry(date, number, name, type, date, tg, unseen)

    @Test fun oneRowPerPersonTheLastCallerFirst() {
        val people = CallHistory.perPerson(listOf(
            call(5, "+12025550143", name = "Anna"), call(4, "2025550177"), call(3, "(202) 555-0143"), call(2, "+1 202 555 0143", OUTGOING_TYPE)
        ))
        assertEquals(listOf(3, 1), people.map { it.calls.size })
        assertEquals("Anna", people[0].name)
        assertEquals("+12025550143", people[0].number)
        assertEquals(5, people[0].last.date)
    }

    @Test fun telegramAndPhoneCallsOfOnePersonGoTogetherWhenTheNumberIsKnown() {
        val people = CallHistory.perPerson(listOf(
            call(5, "tg:7", tg = 7, name = "Anna"), call(4, "+12025550143", tg = 7), call(3, "+12025550143"), call(2, "tg:8", tg = 8, name = "Bob")
        ))
        assertEquals(listOf("Anna", "Bob"), people.map { it.name })
        assertEquals(3, people[0].calls.size)
        assertEquals("+12025550143", people[0].number)
        assertNull("only Telegram", people[1].number)
        assertTrue(people[1].canCall)
    }

    @Test fun hiddenNumbersAreOneRowThatCannotBeCalled() {
        val hidden = CallHistory.perPerson(listOf(call(5, ""), call(4, "-2"), call(3, ""))).single()
        assertEquals(3, hidden.calls.size)
        assertNull(hidden.number)
        assertFalse(hidden.canCall)
    }

    @Test fun aMissedCallIsNewUntilItWasSeenOrTheyTalked() {
        fun new(vararg calls: CallLogEntry) = CallHistory.perPerson(calls.toList()).single().new.map { it.date }
        assertEquals(listOf(5L, 4L), new(call(5, "1234567"), call(4, "1234567")))
        assertEquals("looked at", listOf(5L), new(call(5, "1234567"), call(4, "1234567", unseen = false)))
        assertEquals("called back", emptyList<Long>(), new(call(6, "1234567", OUTGOING_TYPE), call(5, "1234567")))
        assertEquals("missed again after that", listOf(7L), new(call(7, "1234567"), call(6, "1234567", INCOMING_TYPE), call(5, "1234567")))
    }

    @Test fun aContactTileKeepsWhoItCalls() {
        for (tile in listOf(ContactTile("Anna\nMaria", "+12025550143", "content://photo/1"), ContactTile("Папа", "112233", null)))
            assertEquals(tile.copy(name = tile.name.replace('\n', ' ')), ContactTile.decode(tile.encode()))
        assertTrue(ContactTile.isId(ContactTile.newId(1)))
        assertFalse(ContactTile.isId("mapped_1"))
    }
}
