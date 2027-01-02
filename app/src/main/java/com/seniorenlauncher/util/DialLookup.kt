package com.seniorenlauncher.util

/**
 * Whose number is being typed on the number pad? The number may be typed as at home ("06…", "202…") or with the
 * country code, whatever way the contact was saved. Numbers without "+" are read as numbers of [iso], the phone's country.
 */
class DialLookup(people: List<Pair<String, String>>, private val iso: String) {
    /** [name] with [number], ready to call. [whole]: that number has been typed completely. */
    data class Match(val name: String, val number: String, val whole: Boolean)

    private class Person(val name: String, val number: String, val full: String, val typedAs: Set<String>)

    // The first of two contacts with one number counts: it is one phone.
    private val people = people.map { (name, number) -> person(name, number) }.filter { it.full.isNotEmpty() }.distinctBy { it.full }

    /** The contact when it is the only one it can be: from [MIN_DIGITS] digits on, or for a complete number. */
    fun find(typed: String): Match? {
        if (typed.any { it == '*' || it == '#' }) return null // a code for the phone company
        val digits = typed.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        val full = PhoneMatch.normalize(typed, iso)
        people.firstOrNull { it.full == full || digits in it.typedAs && !typed.startsWith("+") }?.let { return Match(it.name, it.number, true) }
        if (digits.length < MIN_DIGITS) return null
        val fits = people.filter { p -> if (typed.startsWith("+")) p.full.startsWith("+$digits") else p.typedAs.any { it.startsWith(digits) } }
        return fits.singleOrNull()?.let { Match(it.name, it.number, false) }
    }

    /** All the ways to type this number. */
    private fun person(name: String, number: String): Person {
        val own = number.filter { it.isDigit() }
        val full = PhoneMatch.normalize(number, iso)
        val ways = mutableSetOf(own)
        if (full.startsWith("+")) {
            val abroad = full.drop(1)
            ways += listOf(abroad, "00$abroad", "011$abroad")
            // As at home: without the country code, with the 0 (Russia: 8) in front where people dial that.
            for (code in 1..3) {
                val national = abroad.drop(code)
                val home = listOf(national, "0$national", "8$national").filter { PhoneMatch.normalize(it, iso) == full }
                if (home.isEmpty()) continue
                ways += home + national
                break
            }
        }
        return Person(name, (if (number.trim().startsWith("+")) "+" else "") + own, full, ways.filter { it.isNotEmpty() }.toSet())
    }

    companion object {
        /** With fewer digits the name would change with every key. */
        const val MIN_DIGITS = 4
    }
}
