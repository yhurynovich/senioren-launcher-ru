package com.seniorenlauncher.util

import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Dates as people write them where the phone is: "Tuesday, December 29" in Canada and the US, "dinsdag 29 december"
 * in the Netherlands. The words are in the app's language, the order goes by that language in the phone's region.
 * Only for what is shown: the replies to remote commands keep their own fixed form.
 */
object Dates {
    /** "Tuesday, December 29" */
    fun dayAndMonth(date: Date): String = format(date, "EEEEdMMMM")
    /** "Tuesday, December 29, 2026" */
    fun dayMonthYear(date: Date): String = format(date, "EEEEdMMMMyyyy")
    /** "December 29, 2026" */
    fun monthAndYear(date: Date): String = format(date, "dMMMMyyyy")
    /** "December 29" */
    fun month(date: Date): String = format(date, "dMMMM")
    /** "Tue, Dec 29", where the whole words don't fit */
    fun short(date: Date): String = format(date, "EEEdMMM")
    /** "Tuesday" */
    fun weekday(date: Date): String = SimpleDateFormat("EEEE", Str.language()).format(date)

    /** The time alone for today ("2:05 PM"), otherwise with the date in front: "Dec 29, 2:05 PM". */
    fun recent(millis: Long, now: Long = System.currentTimeMillis()): String =
        if (sameDay(millis, now)) Clock.format(millis) else format(Date(millis), "dMMM") + ", " + Clock.format(millis)

    fun sameDay(a: Long, b: Long): Boolean {
        val x = Calendar.getInstance().apply { timeInMillis = a }
        val y = Calendar.getInstance().apply { timeInMillis = b }
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR)
    }

    private fun format(date: Date, parts: String): String =
        SimpleDateFormat(pattern(parts, Str.language().language, LocaleHelper.systemLocale().country), Str.language()).format(date)

    internal fun pattern(parts: String, language: String, country: String): String =
        DateFormat.getBestDateTimePattern(regional(language, country), parts)
            // "c" is a weekday that stands alone; the same word as "E" in these languages, and plain Java knows only that.
            .split("'").mapIndexed { i, part -> if (i % 2 == 0) part.replace('c', 'E') else part }.joinToString("'")

    /** English in a country Android has no English for (Russia, Turkey): not the American order, but the international one. */
    private fun regional(language: String, country: String): Locale {
        val wanted = try { Locale.Builder().setLanguage(language).setRegion(country).build() } catch (e: Exception) { Locale.forLanguageTag(language) }
        val known = language != "en" || country.isEmpty() || Locale.getAvailableLocales().any { it.language == "en" && it.country == country }
        return if (known) wanted else Locale("en", "001")
    }
}
