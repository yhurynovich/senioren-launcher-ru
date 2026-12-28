package com.seniorenlauncher.service

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationBundlesTest {

    private data class N(val key: String, val group: String?, val summary: Boolean = false)

    private fun visible(vararg n: N) =
        NotificationBundles.withoutSummaries(n.toList(), { it.group }, { it.summary }).map { it.key }

    private fun leftAlone(dismissed: Set<String>, vararg active: N) =
        NotificationBundles.summariesLeftAlone(dismissed, active.toList(), { it.key }, { it.group }, { it.summary }).map { it.key }

    private fun leftAlone(dismissed: N, vararg active: N) = leftAlone(setOf(dismissed.key), *active)

    @Test
    fun oneEmailIsListedOnce() {
        // Gmail with one new email: a summary repeating it, and the email itself.
        assertEquals(listOf("cineplex"), visible(N("summary", "gmail", summary = true), N("cineplex", "gmail")))
    }

    @Test
    fun twoEmailsHaveNoExtraSummaryRow() {
        assertEquals(
            listOf("metro", "cineplex"),
            visible(N("summary", "gmail", summary = true), N("metro", "gmail"), N("cineplex", "gmail"))
        )
    }

    @Test
    fun aSummaryAloneIsKept() {
        assertEquals(listOf("summary"), visible(N("summary", "gmail", summary = true)))
    }

    @Test
    fun otherBundlesAndUngroupedNotificationsAreKept() {
        assertEquals(
            listOf("wa-summary", "sms", "mail"),
            visible(N("wa-summary", "whatsapp", summary = true), N("sms", null), N("mail", "gmail"))
        )
    }

    @Test
    fun dismissingTheLastMessageAlsoRemovesItsSummary() {
        val summary = N("summary", "gmail", summary = true)
        val mail = N("mail", "gmail")
        assertEquals(listOf("summary"), leftAlone(mail, summary, mail))
    }

    @Test
    fun dismissingOneOfSeveralKeepsTheSummary() {
        val summary = N("summary", "gmail", summary = true)
        val a = N("a", "gmail")
        val b = N("b", "gmail")
        assertEquals(emptyList<String>(), leftAlone(a, summary, a, b))
    }

    @Test
    fun clearingAWholeBundleAtOnceRemovesItsSummary() {
        // Android removes cancelled notifications a moment later: all of the group's keys come in one call.
        val summary = N("summary", "gmail", summary = true)
        val a = N("a", "gmail")
        val b = N("b", "gmail")
        assertEquals(listOf("summary"), leftAlone(setOf("a", "b"), summary, a, b))
    }

    @Test
    fun clearingTwoBundlesRemovesBothSummaries() {
        val gs = N("gs", "gmail", summary = true)
        val ws = N("ws", "whatsapp", summary = true)
        assertEquals(
            listOf("gs", "ws"),
            leftAlone(setOf("mail", "chat"), gs, N("mail", "gmail"), ws, N("chat", "whatsapp"))
        )
    }

    @Test
    fun dismissingASummaryRowRemovesNothingElse() {
        // A summary alone is listed; dismissing it is the normal cancel, nothing extra.
        val summary = N("summary", "gmail", summary = true)
        assertEquals(emptyList<String>(), leftAlone(summary, summary))
    }

    @Test
    fun otherBundlesAreNotTouched() {
        val mail = N("mail", "gmail")
        assertEquals(emptyList<String>(), leftAlone(mail, mail, N("wa-summary", "whatsapp", summary = true)))
        assertEquals(emptyList<String>(), leftAlone(N("sms", null), N("sms", null), N("s", null, summary = true)))
    }
}
