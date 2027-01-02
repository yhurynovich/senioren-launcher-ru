package com.seniorenlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale

/** The order of a date goes by the phone's region, its words by the app's language. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DatesTest {
    private val day = GregorianCalendar(2026, Calendar.DECEMBER, 29).time
    private fun shown(parts: String, language: String, country: String) =
        SimpleDateFormat(Dates.pattern(parts, language, country), Locale.forLanguageTag(language)).format(day)

    @Test fun americansPutTheMonthFirstAndTheBritishTheDay() {
        assertEquals("Tuesday, December 29", shown("EEEEdMMMM", "en", "US"))
        assertEquals("Tuesday, December 29", shown("EEEEdMMMM", "en", "CA"))
        assertTrue(shown("EEEEdMMMM", "en", "GB"), Regex("Tuesday,? 29 December").matches(shown("EEEEdMMMM", "en", "GB")))
        assertEquals("December 29, 2026", shown("dMMMMyyyy", "en", "US"))
    }

    @Test fun englishWhereAndroidHasNoEnglishIsNotAmerican() {
        assertTrue(shown("dMMMM", "en", "RU"), shown("dMMMM", "en", "RU").startsWith("29"))
    }

    @Test fun otherLanguagesKeepTheirOwnOrder() {
        assertEquals("dinsdag 29 december", shown("EEEEdMMMM", "nl", "NL"))
        assertEquals("mardi 29 décembre", shown("EEEEdMMMM", "fr", "CA"))
        assertEquals("Dienstag, 29. Dezember", shown("EEEEdMMMM", "de", "US"))
        assertEquals("вторник, 29 декабря", shown("EEEEdMMMM", "ru", "RU"))
        assertEquals("martes, 29 de diciembre", shown("EEEEdMMMM", "es", "ES"))
    }

    @Test fun everyLanguageAndRegionGivesAPatternThatWorks() {
        for (language in LocaleHelper.SUPPORTED.keys) for (country in listOf("", "US", "CA", "NL", "BE", "RU", "BY", "TR", "EG", "MX", "XX"))
            for (parts in listOf("EEEEdMMMM", "EEEEdMMMMyyyy", "dMMMMyyyy", "dMMMM", "dMMM"))
                assertTrue("$parts $language $country", shown(parts, language, country).isNotBlank())
    }

    @Test fun sameDay() {
        val morning = day.time + 60_000
        assertTrue(Dates.sameDay(morning, day.time + 23 * 3_600_000L))
        assertFalse(Dates.sameDay(morning, day.time - 60_000))
    }
}
