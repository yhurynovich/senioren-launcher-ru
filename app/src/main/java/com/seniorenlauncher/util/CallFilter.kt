package com.seniorenlauncher.util

import android.content.Context

/**
 * Decides whether an incoming call may ring: the Anti-Scam Filter (only numbers in the contacts) and the
 * blocked numbers (`#BLOKKEER`). Numbers are compared in full, however they are written: the network says
 * "+12025550143" where the contact was saved as "(202) 555-0143".
 */
object CallFilter {
    enum class Verdict { RING, UNKNOWN, BLOCKED }

    /**
     * [isKnown] is only asked when the filter needs it. A hidden number is never "blocked" (there is
     * nothing to compare), but it isn't in the contacts either, so the filter rejects it.
     * During an [emergency] the filter lets everyone through: the emergency service may call back.
     */
    suspend fun decide(
        number: String, filterOn: Boolean, emergency: Boolean, blocked: List<String>,
        iso: String, isKnown: suspend () -> Boolean
    ): Verdict = when {
        blocked.any { same(it, number, iso) } -> Verdict.BLOCKED
        filterOn && !emergency && !isKnown() -> Verdict.UNKNOWN
        else -> Verdict.RING
    }

    /** The same number: in full, or digit for digit (short numbers, or a saved number without its "+"). */
    fun same(a: String, b: String, iso: String): Boolean {
        val da = digits(a)
        val db = digits(b)
        if (da.isEmpty() || db.isEmpty()) return false
        if (da == db) return true
        val na = PhoneMatch.normalize(a, iso)
        return na.count { it.isDigit() } >= 6 && na == PhoneMatch.normalize(b, iso)
    }

    private fun digits(number: String) = number.filter { it.isDigit() }

    /** In the launcher's contacts ([saved]) or in the phone's own. */
    suspend fun isKnown(context: Context, number: String, saved: List<String>, iso: String): Boolean =
        number.isNotBlank() && (saved.any { same(it, number, iso) } || CaregiverAlarm.isKnownSender(context, number))
}
