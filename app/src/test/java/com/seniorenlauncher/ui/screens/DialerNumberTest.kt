package com.seniorenlauncher.ui.screens

import android.app.Application
import com.seniorenlauncher.CloseDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The number above the keypad is grouped as people write it in the phone's country, also while typing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class) // the app itself is not needed here
class DialerNumberTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()

    private fun check(iso: String, typed: String, shown: String) =
        assertEquals("$typed in $iso", shown, formatPhoneNumberDisplay(typed, iso))

    @Test fun northAmerica() {
        check("CA", "2025550143", "(202) 555-0143")
        check("US", "202555", "202-555")
        check("US", "+12025550143", "+1 202-555-0143")
        check("CA", "911", "911")
    }

    @Test fun otherCountries() {
        check("FR", "0612345678", "06 12 34 56 78")
        check("RU", "89151234567", "8 915 123-45-67")
        check("NL", "0612345678", "06 12345678")
    }

    @Test fun nothingLost() {
        check("CA", "", "")
        check("", "0612345678", "0612345678")
        assertEquals("202555014399999", formatPhoneNumberDisplay("202555014399999", "CA").filter { it.isDigit() })
    }
}
