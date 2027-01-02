package com.seniorenlauncher.service

import android.app.Notification
import android.os.Process
import android.service.notification.StatusBarNotification
import com.seniorenlauncher.receiver.ReceiverTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Robolectric
import java.io.File

/** "Earlier notifications": who and when, for three days, never the text. */
class NotificationHistoryTest : ReceiverTest() {
    private val now = System.currentTimeMillis()
    private val file get() = File(app.filesDir, NotificationHistory.FILE)
    private val titles get() = NotificationHistory.list.value.map { it.title }

    @Before fun empty() { NotificationHistory.clear(app); runBlocking { app.settingsRepository.setNotificationHistory(true) } }

    private fun from(title: String, time: Long = now, key: String = title) = PastNotification(key, "com.whatsapp", title, time)

    @Test fun newestFirstAndAfterARestart() {
        NotificationHistory.add(app, from("Anna", now - 5000), now)
        NotificationHistory.add(app, from("Bram"), now)
        assertEquals(listOf("Bram", "Anna"), titles)
        NotificationHistory.forgetLoaded()
        assertEquals(emptyList<String>(), titles)
        NotificationHistory.load(app, now)
        assertEquals(listOf("Bram", "Anna"), titles)
    }

    @Test fun shownAgainIsNotNew() {
        var list = NotificationHistory.with(emptyList(), from("Anna"), now)
        list = NotificationHistory.with(list, from("Anna", now + 10_000), now)
        assertEquals("the same message", 1, list.size)
        list = NotificationHistory.with(list, from("Anna", now + 120_000), now + 120_000)
        assertEquals("two minutes later: another one", 2, list.size)
        assertEquals("without a name", 2, NotificationHistory.with(list, from(" "), now).size)
    }

    @Test fun aTelegramMessageIsListedOnce() {
        val own = PastNotification("a", app.packageName, "Anna", now)
        val official = PastNotification("b", "org.telegram.messenger", "Anna", now + 2000)
        assertEquals("the official app second", listOf(own), NotificationHistory.with(listOf(own), official, now))
        assertEquals("the official app first", listOf(own), NotificationHistory.with(listOf(official), own, now))
        assertEquals("only the official app", listOf(official), NotificationHistory.with(emptyList(), official, now))
        assertEquals("another sender", 2, NotificationHistory.with(listOf(own), official.copy(title = "Bram"), now).size)
        assertEquals("another app", 2, NotificationHistory.with(listOf(own), official.copy(packageName = "com.whatsapp"), now).size)
        assertEquals("two minutes later", 2, NotificationHistory.with(listOf(own), official.copy(time = now + 120_000), now + 120_000).size)
    }

    @Test fun threeDaysAndFiftyAtMost() {
        NotificationHistory.add(app, from("Old", now), now)
        NotificationHistory.load(app, now + NotificationHistory.KEEP_MS + 1)
        assertEquals(emptyList<String>(), titles)
        repeat(60) { NotificationHistory.add(app, from("P$it", now + it), now + it) }
        assertEquals(NotificationHistory.MAX, titles.size)
        assertEquals("P59", titles.first())
    }

    @Test fun aDamagedFileStartsAgain() {
        file.writeText("[{")
        NotificationHistory.forgetLoaded()
        NotificationHistory.add(app, from("Anna"), now)
        assertEquals(listOf("Anna"), titles)
    }

    private fun posted(category: String?, title: String, pkg: String = "org.example.chat") {
        val n = Notification.Builder(app, "x").setSmallIcon(1).setContentTitle(title).setContentText("the secret text").setCategory(category).setWhen(now).build()
        val listener = Robolectric.buildService(NotificationListener::class.java).get()
        listener.onNotificationPosted(StatusBarNotification(pkg, pkg, title.hashCode(), null, 1, 1, 0, n, Process.myUserHandle(), now))
    }

    @Test fun messagesWithoutTheirText() {
        posted(Notification.CATEGORY_MESSAGE, "Anna")
        waitUntil { titles.isNotEmpty() }
        posted(null, "Battery saver")
        posted(Notification.CATEGORY_EVENT, "Dentist")
        waitUntil { "Dentist" in titles }
        assertEquals(setOf("Anna", "Dentist"), titles.toSet())
        assertFalse("secret" in file.readText())
    }

    @Test fun switchedOffNothingIsKept() {
        runBlocking { app.settingsRepository.setNotificationHistory(false) }
        posted(Notification.CATEGORY_MESSAGE, "Anna")
        repeat(5) { waitUntil { true } }
        Thread.sleep(300)
        assertTrue(titles.isEmpty() && !file.exists())
    }
}
