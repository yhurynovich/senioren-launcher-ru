package com.seniorenlauncher.util

import android.content.ContentResolver
import android.content.ContentUris
import android.provider.CalendarContract.Instances
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.CalendarEventInfo
import java.util.Calendar
import java.util.TimeZone

/** The appointments in Android's calendar, each time a repeating one takes place included. */
object Agenda {
    private const val DAY = 24 * 60 * 60 * 1000L

    /** What takes place between two moments, in order. The caller has the permission to read the calendar. */
    fun between(resolver: ContentResolver, from: Long, until: Long): List<CalendarEventInfo> {
        val uri = Instances.CONTENT_URI.buildUpon()
        // A day more at both ends: whole days are kept in UTC and only fall in the right place once converted
        ContentUris.appendId(uri, from - DAY)
        ContentUris.appendId(uri, until + DAY)
        val columns = arrayOf(Instances._ID, Instances.EVENT_ID, Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY)
        val found = mutableListOf<CalendarEventInfo>()
        resolver.query(uri.build(), columns, null, null, Instances.BEGIN + " ASC")?.use { c ->
            while (c.moveToNext()) {
                val allDay = c.getInt(5) != 0
                val start = if (allDay) localDay(c.getLong(3)) else c.getLong(3)
                val end = if (allDay) localDay(c.getLong(4)) else c.getLong(4)
                // A whole day ends where the next begins
                if (start <= until && (if (allDay) end > from else end >= from)) {
                    found += CalendarEventInfo(c.getLong(0), c.getLong(1), c.getString(2) ?: i18n(R.string.geen_titel), start, end, null, allDay)
                }
            }
        }
        return found.sortedBy { it.startTime }
    }

    /**
     * Android keeps a whole day as midnight in UTC, which in Canada is still the evening before.
     * This is the start of the same date where the phone is.
     */
    internal fun localDay(utcMidnight: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMidnight }
        return Calendar.getInstance(zone).apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
}
