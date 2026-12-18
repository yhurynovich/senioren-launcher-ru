package com.seniorenlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ClockTest {
    private val en = Locale.US

    private fun at(hour: Int, minute: Int) = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
    }.time

    @Test fun `24-hour phone shows 14 05`() =
        assertEquals("14:05", Clock.format(at(14, 5), true, en))

    @Test fun `12-hour phone shows 2 05 PM`() =
        assertEquals("2:05 PM", Clock.format(at(14, 5), false, en))

    @Test fun `midnight and noon on a 12-hour phone`() {
        assertEquals("12:00 AM", Clock.format(at(0, 0), false, en))
        assertEquals("12:30 PM", Clock.format(at(12, 30), false, en))
    }

    @Test fun `stored medication time follows the phone`() {
        assertEquals("8:00 PM", Clock.formatStored("20:00", false, en))
        assertEquals("20:00", Clock.formatStored("20:00", true, en))
        assertEquals("8:05 AM", Clock.formatStored("8:05", false, en))
    }

    @Test fun `stored text that is not a time is left alone`() {
        assertEquals("", Clock.formatStored("", false, en))
        assertEquals("ochtend", Clock.formatStored("ochtend", false, en))
        assertEquals("25:00", Clock.formatStored("25:00", false, en))
    }

    @Test fun `a list of medication times`() {
        assertEquals("8:00 AM, 8:00 PM", Clock.formatStoredList("08:00,20:00", false, en))
        assertEquals("08:00, 20:00", Clock.formatStoredList("08:00, 20:00,", true, en))
    }

    @Test fun `picker hour`() {
        assertEquals("07", Clock.pickerHour(7, true))
        assertEquals("19", Clock.pickerHour(19, true))
        assertEquals("7", Clock.pickerHour(19, false))
        assertEquals("12", Clock.pickerHour(0, false))
        assertEquals("12", Clock.pickerHour(12, false))
    }

    @Test fun `pattern for dates with a time`() {
        assertEquals("HH:mm", Clock.pattern(true))
        assertEquals("h:mm a", Clock.pattern(false))
    }
}
