package com.seniorenlauncher.service

/**
 * Apps that bundle their notifications (Gmail, WhatsApp, Telegram, SMS apps, and Android's own automatic
 * bundles) post one notification per message plus a group *summary* that Android draws as the bundle's
 * header. With one message, Gmail's summary repeats that message's sender and text; with more, it says
 * "2 new messages". Listing summaries showed every lone email twice, added an empty "2 new messages" row,
 * and counted each bundle once too often on the home tiles.
 *
 * Plain Kotlin (no Android types) so it can be unit-tested; the listener passes the accessors.
 */
internal object NotificationBundles {

    /** [items] without the summaries of bundles whose own notifications are also there. A summary alone is kept. */
    fun <T> withoutSummaries(items: List<T>, groupKey: (T) -> String?, isSummary: (T) -> Boolean): List<T> {
        val bundlesWithMessages = items.filterNot(isSummary).mapNotNull(groupKey).toSet()
        return items.filterNot { item ->
            val group = groupKey(item)
            isSummary(item) && group != null && group in bundlesWithMessages
        }
    }

    /**
     * The hidden summaries to remove together with the notifications in [dismissed] (keys): those of bundles
     * that have no message left once these are gone. Otherwise the summary would stay behind and show up
     * alone as an empty row. Decided from one snapshot of [active], because Android removes cancelled
     * notifications only a moment later (clearing a bundle message by message would never see it empty).
     */
    fun <T> summariesLeftAlone(
        dismissed: Set<String>,
        active: List<T>,
        key: (T) -> String,
        groupKey: (T) -> String?,
        isSummary: (T) -> Boolean,
    ): List<T> {
        val emptiedBundles = active
            .filter { key(it) in dismissed && !isSummary(it) }
            .mapNotNull(groupKey)
            .toSet()
        val bundlesWithMessagesLeft = active
            .filter { key(it) !in dismissed && !isSummary(it) }
            .mapNotNull(groupKey)
            .toSet()
        return active.filter { n ->
            val group = groupKey(n)
            isSummary(n) && key(n) !in dismissed && group != null &&
                group in emptiedBundles && group !in bundlesWithMessagesLeft
        }
    }
}
