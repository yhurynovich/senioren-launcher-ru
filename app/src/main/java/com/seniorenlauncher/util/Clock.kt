package com.seniorenlauncher.util

import android.text.format.DateFormat
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import com.seniorenlauncher.LauncherApp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Times of day as the phone shows them: 24-hour ("14:05") or 12-hour ("2:05 PM"), following the phone's own
 * setting (Settings > Date & time > 24-hour format; "use locale default" goes by the phone's region).
 *
 * Only what is shown changes: stored times (alarms, medication times "08:00,20:00", medication logs) and the
 * replies to remote commands stay 24-hour.
 */
object Clock {
    /**
     * Asked each time, because the setting can change while the launcher runs. The application context keeps
     * the phone's own locale (only the activities get the app language), so "use locale default" gives the
     * same answer as the phone's status-bar clock.
     */
    fun is24h(): Boolean = DateFormat.is24HourFormat(LauncherApp.instance)

    /** "14:05" or "2:05 PM". */
    fun format(date: Date, locale: Locale = Locale.getDefault()): String = format(date, is24h(), locale)
    fun format(millis: Long): String = format(Date(millis))
    fun format(hour: Int, minute: Int): String = format(dateOf(hour, minute))

    /** A stored "HH:mm" ("20:00") as the phone shows times ("8:00 PM"); anything else is returned unchanged. */
    fun formatStored(hhmm: String): String = formatStored(hhmm, is24h(), Locale.getDefault())

    /** Stored medication times "08:00,20:00" -> "8:00 AM, 8:00 PM" (or "08:00, 20:00"). */
    fun formatStoredList(times: String): String = formatStoredList(times, is24h(), Locale.getDefault())

    /** The pattern to put in a date-and-time pattern: "HH:mm" or "h:mm a". */
    fun pattern(): String = pattern(is24h())

    /** [format] with the AM/PM marker at [markerSize] of the digits, so large digits keep their size. */
    fun styled(date: Date, markerSize: Float = 0.45f): AnnotatedString {
        val locale = Locale.getDefault()
        if (is24h()) return AnnotatedString(format(date, true, locale))
        return buildAnnotatedString {
            append(SimpleDateFormat("h:mm", locale).format(date))
            withStyle(SpanStyle(fontSize = markerSize.em)) { append(" " + marker(date, locale)) }
        }
    }

    /** The digits alone ("14:05" or "2:05"), for screens that show the AM/PM marker on its own line. */
    fun digits(date: Date): String = SimpleDateFormat(if (is24h()) "HH:mm" else "h:mm", Locale.getDefault()).format(date)

    /** "PM", or null on a phone set to 24-hour time. */
    fun marker(date: Date): String? = if (is24h()) null else marker(date, Locale.getDefault())

    /** The hour on a time picker that steps through 0..23: "14", or "2" with [pickerMarker] "PM". */
    fun pickerHour(hour: Int): String = pickerHour(hour, is24h())
    fun pickerMarker(hour: Int): String? = if (is24h()) null else marker(dateOf(hour, 0), Locale.getDefault())

    // Pure versions, for the unit tests.

    internal fun pattern(is24: Boolean) = if (is24) "HH:mm" else "h:mm a"

    internal fun format(date: Date, is24: Boolean, locale: Locale): String =
        SimpleDateFormat(pattern(is24), locale).format(date)

    internal fun formatStored(hhmm: String, is24: Boolean, locale: Locale): String {
        val m = STORED.matchEntire(hhmm.trim()) ?: return hhmm
        val hour = m.groupValues[1].toInt()
        val minute = m.groupValues[2].toInt()
        if (hour > 23 || minute > 59) return hhmm
        return format(dateOf(hour, minute), is24, locale)
    }

    internal fun formatStoredList(times: String, is24: Boolean, locale: Locale): String =
        times.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ") { formatStored(it, is24, locale) }

    internal fun pickerHour(hour: Int, is24: Boolean): String =
        if (is24) String.format(Locale.getDefault(), "%02d", hour)
        else String.format(Locale.getDefault(), "%d", (hour % 12).let { if (it == 0) 12 else it })

    private fun marker(date: Date, locale: Locale): String = SimpleDateFormat("a", locale).format(date)

    /** Today at [hour]:[minute], for formatting a stored time of day. */
    fun dateOf(hour: Int, minute: Int): Date = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.time

    private val STORED = Regex("(\\d{1,2}):(\\d{2})")
}
