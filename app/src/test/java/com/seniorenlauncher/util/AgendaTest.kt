package com.seniorenlauncher.util

import android.Manifest
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import com.seniorenlauncher.receiver.ReceiverTest
import com.seniorenlauncher.remote.CommandSource
import com.seniorenlauncher.remote.RemoteCommands
import com.seniorenlauncher.remote.SecureChannel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone

/** Whole days, which Android keeps in UTC, on the right date on both sides of Greenwich. */
class AgendaTest : ReceiverTest() {
    private val before = TimeZone.getDefault()

    @Before fun calendar() {
        rows = emptyList()
        Robolectric.setupContentProvider(FakeCalendar::class.java, CalendarContract.AUTHORITY)
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        app.getSharedPreferences(SecureChannel.PREFS, 0).edit().clear().commit()
        app.getSharedPreferences("remote_commands", 0).edit().clear().commit()
        sosContact("+31612345678")
    }

    @After fun zone() = TimeZone.setDefault(before)

    private fun utcDay(day: LocalDate) = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    private fun wholeDay(title: String, day: LocalDate, days: Long = 1) = Row(title, utcDay(day), utcDay(day.plusDays(days)), true)
    private fun local(time: LocalDateTime) = time.atZone(ZoneId.of(TimeZone.getDefault().id)).toInstant().toEpochMilli()

    @Test fun aWholeDayFallsOnItsOwnDate() {
        val day = LocalDate.of(2026, 12, 31)
        for (zone in ZONES) {
            TimeZone.setDefault(TimeZone.getTimeZone(zone))
            assertEquals(zone, local(day.atStartOfDay()), Agenda.localDay(utcDay(day)))
        }
    }

    @Test fun onlyTodayCountsAsToday() {
        val today = LocalDate.of(2026, 12, 30)
        for (zone in ZONES) {
            TimeZone.setDefault(TimeZone.getTimeZone(zone))
            val from = local(today.atStartOfDay()); val until = local(today.atTime(23, 59))
            rows = listOf(
                wholeDay("yesterday", today.minusDays(1)), wholeDay("today", today), wholeDay("tomorrow", today.plusDays(1)),
                wholeDay("holiday", today.minusDays(3), 5),
                Row("dentist", local(today.atTime(14, 30)), local(today.atTime(15, 0)), false),
                Row("late yesterday", local(today.minusDays(1).atTime(20, 0)), local(today.minusDays(1).atTime(21, 0)), false)
            )
            assertEquals(zone, listOf("holiday", "today", "dentist"), Agenda.between(app.contentResolver, from, until).map { it.title })
        }
    }

    @Test fun aWholeDayStaysUntilTheEveningIsOver() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Toronto"))
        val today = LocalDate.of(2026, 12, 30)
        rows = listOf(wholeDay("today", today))
        val evening = local(today.atTime(22, 0)) // already tomorrow in UTC
        assertEquals(listOf("today"), Agenda.between(app.contentResolver, evening, evening + 1000).map { it.title })
    }

    @Test fun theCaregiverIsToldTheSame() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Toronto"))
        val today = LocalDate.now()
        rows = listOf(wholeDay("Birthday", today), wholeDay("New Year", today.plusDays(1)), Row("Dentist", local(today.atTime(14, 30)), local(today.atTime(15, 0)), false))
        runBlocking { RemoteCommands.handle(app, "#AGENDA_VANDAAG", CommandSource.Sms("+31612345678")) }
        waitUntil { sent.isNotEmpty() }
        val reply = sent.last().second
        assertTrue(reply, "All day: Birthday" in reply && "14:30: Dentist" in reply && "New Year" !in reply)
    }

    class Row(val title: String, val begin: Long, val end: Long, val allDay: Boolean)

    /** Android's calendar: what overlaps the range asked for, as the real one answers. */
    class FakeCalendar : ContentProvider() {
        override fun onCreate() = true
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
        override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor {
            val (from, until) = uri.pathSegments.takeLast(2).map { it.toLong() }
            val cursor = MatrixCursor(projection!!)
            rows.filter { it.begin <= until && it.end >= from }.sortedBy { it.begin }.forEachIndexed { i, r ->
                cursor.addRow(projection.map {
                    when (it) {
                        Instances.TITLE -> r.title
                        Instances.BEGIN -> r.begin
                        Instances.END -> r.end
                        Instances.ALL_DAY -> if (r.allDay) 1 else 0
                        else -> i.toLong()
                    }
                }.toTypedArray<Any?>())
            }
            return cursor
        }
    }

    private companion object {
        var rows = emptyList<Row>()
        val ZONES = listOf("America/Toronto", "America/Vancouver", "UTC", "Europe/Amsterdam", "Europe/Moscow", "Pacific/Auckland")
    }
}
