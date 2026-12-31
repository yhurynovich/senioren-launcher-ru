package com.seniorenlauncher.util

import com.seniorenlauncher.CloseDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Whose number is being typed on the number pad. */
@RunWith(RobolectricTestRunner::class) // the phone number rules are Android's
@Config(sdk = [34])
class DialLookupTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()

    private val dutch = DialLookup(listOf("Anna" to "+31 6 12345678", "Bram" to "06 1234 9999", "Taxi" to "0800 1234", "Oma" to "+49 30 901820"), "NL")

    private fun name(lookup: DialLookup, typed: String) = lookup.find(typed)?.name

    @Test fun onlyWhenOneContactFits() {
        assertNull("too short", name(dutch, "061"))
        assertNull("Anna or Bram", name(dutch, "061234"))
        assertEquals(DialLookup.Match("Anna", "+31612345678", false), dutch.find("0612345"))
        assertEquals(DialLookup.Match("Bram", "0612349999", false), dutch.find("0612349"))
        assertNull("nobody", name(dutch, "0687"))
    }

    @Test fun aWholeNumber() {
        assertEquals(DialLookup.Match("Anna", "+31612345678", true), dutch.find("0612345678"))
        assertEquals("after a tap on the name", true, dutch.find("+31612345678")?.whole)
        assertNull("one digit too many", dutch.find("06123456789"))
    }

    @Test fun withOrWithoutTheCountryCode() {
        for (typed in listOf("0612345", "612345", "31612345", "0031612345", "+31612345")) assertEquals(typed, "Anna", name(dutch, typed))
        for (typed in listOf("003161234999", "316123499")) assertEquals(typed, "Bram", name(dutch, typed))
        for (typed in listOf("00493090", "+493090")) assertEquals(typed, "Oma", name(dutch, typed))
        val canadian = DialLookup(listOf("Dad" to "+1 (202) 555-0143", "Work" to "202-555-0177"), "CA")
        for (typed in listOf("20255501", "120255501")) assertNull(typed, name(canadian, typed))
        for (typed in listOf("202555014", "1202555014", "+1202555014")) assertEquals(typed, "Dad", name(canadian, typed))
        val russian = DialLookup(listOf("Мама" to "+7 912 345-67-89"), "RU")
        for (typed in listOf("8912", "912345", "7912", "+7912")) assertEquals(typed, "Мама", name(russian, typed))
    }

    @Test fun oneNumberSavedTwiceIsOnePerson() {
        val lookup = DialLookup(listOf("Anna ❤" to "0612345678", "Anna Jansen" to "+31612345678"), "NL")
        assertEquals("Anna ❤", name(lookup, "0612"))
    }

    @Test fun shortNumbersAndCodes() {
        val lookup = DialLookup(listOf("Voicemail" to "1233", "Receptie" to "12", "Leeg" to "-"), "NL")
        assertEquals(true, lookup.find("12")?.whole)
        assertEquals(true, lookup.find("1233")?.whole)
        assertNull(lookup.find("123"))
        assertNull(lookup.find("*123"))
        assertNull(lookup.find(""))
    }
}
