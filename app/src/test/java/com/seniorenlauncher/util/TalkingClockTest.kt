package com.seniorenlauncher.util

import android.Manifest
import android.provider.CallLog
import com.seniorenlauncher.FakeCallLog
import com.seniorenlauncher.data.model.WeatherData
import com.seniorenlauncher.receiver.ReceiverTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import java.util.Calendar
import java.util.GregorianCalendar

class TalkingClockTest : ReceiverTest() {
    private val now = GregorianCalendar(2026, Calendar.DECEMBER, 29, 14, 5).time
    private fun call(name: String?, type: Int, minutesAgo: Int) = CallLogEntry(minutesAgo.toLong(), "1234567", name, type, now.time - minutesAgo * 60_000L)

    @Test fun timeMissedCallsAndWeather() {
        val calls = listOf(call("Anna", CallLog.Calls.OUTGOING_TYPE, 5), call("Bob", CallLog.Calls.MISSED_TYPE, 65), call(null, CallLog.Calls.MISSED_TYPE, 125))
        val weather = WeatherData(temp = 3.6, condition = "Cloudy", iconUrl = "", humidity = 80, windSpeed = 3.0)
        assertEquals(
            "It is ${Clock.format(now)}. Missed calls: 2. The last one: Bob, ${Clock.format(now.time - 65 * 60_000L)}. The weather: Cloudy, now 4 degrees, up to 4 today.",
            TalkingClock.text(now, calls, weather)
        )
    }

    @Test fun nothingMissedIsSaidToo() =
        assertEquals("It is ${Clock.format(now)}. No missed calls.", TalkingClock.text(now, listOf(call("Anna", CallLog.Calls.INCOMING_TYPE, 5)), null))

    @Test fun aHiddenNumberHasNoName() =
        assertTrue(i18n(com.seniorenlauncher.R.string.call_hidden_number) in TalkingClock.text(now, listOf(call(null, CallLog.Calls.MISSED_TYPE, 1)), null))

    @Test fun onlyTheCallsOfTheLastDayAndNoneWithoutThePermission() {
        val hour = 3_600_000L
        val t = System.currentTimeMillis()
        FakeCallLog.set(
            CallLogEntry(1, "1", "Yesterday", CallLog.Calls.MISSED_TYPE, t - 30 * hour, unseen = true),
            CallLogEntry(2, "2", "Today", CallLog.Calls.MISSED_TYPE, t - 1000, unseen = true)
        )
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALL_LOG)
        assertFalse("not allowed to look, so it doesn't claim there were none", "issed" in TalkingClock.text(app, null))
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALL_LOG)
        val said = TalkingClock.text(app, null)
        assertTrue(said, "Missed calls: 1" in said && "Today" in said)
    }
}
