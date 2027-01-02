package com.seniorenlauncher.util

import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.AlarmEntry
import com.seniorenlauncher.data.model.AppSettings
import com.seniorenlauncher.data.model.AppTheme
import com.seniorenlauncher.data.model.BlockedNumber
import com.seniorenlauncher.data.model.EmergencyInfo
import com.seniorenlauncher.data.model.LayoutType
import com.seniorenlauncher.data.model.Medication
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.receiver.ReceiverTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings as a file: what is in it, what never is, and what loading it does. */
class SettingsFileTest : ReceiverTest() {
    private val settings get() = runBlocking { app.settingsRepository.settingsFlow.first() }

    private val other = AppSettings(
        theme = AppTheme.LIGHT, layout = LayoutType.GRID_1x1, fontSize = 27, language = "fr", nightModeAuto = false,
        visibleApps = setOf("phone", "radio", "sos", "mapped_1"), fallSeconds = 60, batteryAlertEnabled = false, chargingReminderEnabled = false,
        scamProtectionEnabled = true, telegramCallsAll = true, telegramCallsInternational = false, telegramPhotos = false, autoAnswerStarred = true,
        tidyOnScreenOff = false, keepOpenApps = setOf("org.example.music"), sosBarVisible = false, homeLocked = true, talkingClock = false, notificationHistory = false,
        userPhoneNumber = "+31611112222"
    )

    private fun fill() = runBlocking {
        app.settingsRepository.setPinCode("4826")
        app.settingsRepository.updateSettings { other }
        app.settingsRepository.setAppOrder(listOf("radio", "contact_5", "phone", "mapped_1"))
        app.settingsRepository.setAppMappings(mapOf("mapped_1" to "org.example.gone", "contact_5" to ContactTile("Anna", "+31612345678", "content://photo/1").encode()))
        db.contactDao().insert(QuickContact(name = "Anna", phoneNumber = "+31612345678", isSosContact = true, sortOrder = 2, photoUri = "content://photo/1"))
        db.medicationDao().insert(Medication(name = "Paracetamol", dose = "1", times = "08:00,20:00", stockCount = 12))
        db.alarmDao().insert(AlarmEntry(hour = 7, minute = 30, label = "Opstaan", daysOfWeek = "2,3", soundUri = "content://sound/1"))
        db.blockedDao().insert(BlockedNumber("+31699999999"))
        db.emergencyDao().save(EmergencyInfo(fullName = "Oma Jansen", bloodType = "A+"))
    }

    private fun file(withPeople: Boolean) = runBlocking { SettingsFile.write(app, withPeople) }
    private fun content(text: String) = SettingsFile.read(text) as SettingsFile.Read.Content
    private fun load(text: String) = runBlocking { SettingsFile.load(app, content(text)) }

    private fun otherPhone() = runBlocking {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { db.clearAllTables() }
        app.settingsRepository.updateSettings { AppSettings(language = "en") }
        app.settingsRepository.setAppMappings(emptyMap())
        app.settingsRepository.setAppOrder(emptyList())
    }

    @Test fun everySettingIsInTheFileOrOnTheListOfWhatIsNot() {
        val inFile = JSONObject(file(false)).getJSONObject("settings").keys().asSequence().toSet()
        val fields = AppSettings::class.java.declaredFields.map { it.name }.filter { !it.startsWith("$") }.toSet()
        assertTrue("fields: $fields", "theme" in fields)
        assertEquals("add new settings to SettingsFile, or to its NOT_SAVED", fields - SettingsFile.NOT_SAVED, inFile - "keepRingVolume")
        assertEquals(emptySet<String>(), SettingsFile.NOT_SAVED intersect inFile)
    }

    @Test fun neverThePinTheOwnNumberOrThePhotos() {
        fill()
        for (people in listOf(true, false)) {
            val text = file(people)
            for (secret in listOf("4826", "\"pin", "pinIsSet", "hash", "p1$", "31611112222", "content:")) assertFalse("\"$secret\" in the file", text.contains(secret, ignoreCase = true))
        }
        val without = file(false)
        for (private in listOf("Anna", "31612345678", "Paracetamol", "Opstaan", "31699999999", "Jansen", "contact_5")) assertFalse("\"$private\" without people", private in without)
    }

    @Test fun aNewPhoneGetsEverything() {
        fill()
        val text = file(true)
        otherPhone()
        val todo = load(text)

        assertEquals(other.copy(visibleApps = setOf("phone", "radio", "sos"), userPhoneNumber = settings.userPhoneNumber,
            appOrder = listOf("radio", "contact_5", "phone"), appMappings = mapOf("contact_5" to ContactTile("Anna", "+31612345678").encode()), pinIsSet = settings.pinIsSet), settings)
        assertTrue("the PIN stays as it was", settings.pinIsSet)
        assertEquals("fr", LocaleHelper.saved(app))
        runBlocking {
            db.contactDao().getAllSync().single().let { assertEquals(listOf("Anna", "+31612345678", true, 2, null), listOf(it.name, it.phoneNumber, it.isSosContact, it.sortOrder, it.photoUri)) }
            db.medicationDao().getAllSync().single().let { assertEquals(listOf("Paracetamol", "08:00,20:00", 12), listOf(it.name, it.times, it.stockCount)) }
            db.alarmDao().getAllSync().single().let { assertEquals(listOf(7, 30, "Opstaan", "2,3"), listOf(it.hour, it.minute, it.label, it.daysOfWeek)) }
            assertEquals("+31699999999", db.blockedDao().getAllSync().single().phoneNumber)
            assertEquals("A+", db.emergencyDao().get().first()!!.bloodType)
        }
        assertEquals(listOf(i18n(R.string.file_no_app, "org.example.gone"), i18n(R.string.file_do_yourself)), todo)
    }

    @Test fun nothingOfTheSeniorIsRemoved() {
        fill()
        val text = file(true)
        otherPhone()
        runBlocking {
            db.contactDao().insert(QuickContact(name = "Bram", phoneNumber = "+31687654321", isSosContact = true))
            db.contactDao().insert(QuickContact(name = "Anna J.", phoneNumber = "+31 6 1234 5678"))
            db.emergencyDao().save(EmergencyInfo(fullName = "Opa"))
        }
        load(text)
        load(text) // twice: nothing double
        runBlocking {
            assertEquals(setOf("Bram" to true, "Anna J." to true), db.contactDao().getAllSync().map { it.name to it.isSosContact }.toSet())
            assertEquals(1, db.medicationDao().getAllSync().size)
            assertEquals(1, db.alarmDao().getAllSync().size)
            assertEquals("Opa", db.emergencyDao().get().first()!!.fullName)
        }
    }

    /** A file without people must not clear the people from Home, and one with them must not take their photos. */
    @Test fun peopleStayOnHome() {
        fill()
        val anna = ContactTile("Anna", "+31612345678", "content://photo/1").encode()
        runBlocking { app.settingsRepository.updateSettings { it.copy(visibleApps = it.visibleApps + "contact_5") } }
        for (people in listOf(false, true)) {
            load(file(people))
            assertEquals("people $people", mapOf("contact_5" to anna), settings.appMappings)
            assertTrue("people $people", "contact_5" in settings.visibleApps && "contact_5" in settings.appOrder)
        }
        // The same person under another id, as in a file from another phone: one tile.
        load(file(true).replace("contact_5", "contact_9"))
        assertEquals(mapOf("contact_9" to anna), settings.appMappings)
        assertEquals(setOf("contact_9"), settings.visibleApps.filter(ContactTile::isId).toSet())
    }

    @Test fun whatNeedsAPermissionIsTold() {
        val text = JSONObject(file(false)).apply { getJSONObject("settings").put("fallDetectionEnabled", true).put("tidyOnScreenOff", true) }.toString()
        val todo = load(text)
        assertTrue(settings.fallDetectionEnabled)
        for (name in listOf(R.string.valdetectie, R.string.tidy_title)) assertTrue("$todo", i18n(R.string.file_needs_permission, i18n(name)) in todo)
    }

    @Test fun otherFiles() {
        for (text in listOf("", "hello", "{}", "[1]", """{"app":"senioren-launcher"}""", """{"app":"other","version":1,"saved":1,"settings":{}}"""))
            assertEquals(text, SettingsFile.Read.NotOurs, SettingsFile.read(text))
        assertEquals(SettingsFile.Read.TooNew, SettingsFile.read("""{"app":"senioren-launcher","version":2}"""))
    }

    @Test fun strangeValuesDoNoHarm() {
        val before = settings
        load("""{"app":"senioren-launcher","version":1,"saved":1,"settings":{"theme":"PINK","fontSize":900,"fallSeconds":-5,"language":"xx","visibleApps":["phone","rm -rf"],"appMappings":{"settings":"evil","contact_1":"abc"},"appOrder":["phone","nothing"]},
            "alarms":[{"hour":99,"minute":1,"label":"x"},{"hour":6,"minute":5,"label":"y","days":"1,9,abc"}],"medicines":[{"name":"m","times":"25:00, 08:00"}],"blocked":["abc"],"contacts":[{"name":"n","number":"-"}]}""")
        assertEquals(before.theme, settings.theme)
        assertEquals(36, settings.fontSize)
        assertTrue(settings.fallSeconds in FallDetection.SECONDS)
        assertEquals(before.language, settings.language)
        assertEquals(setOf("phone"), settings.visibleApps - "sos")
        assertEquals(emptyMap<String, String>(), settings.appMappings)
        runBlocking {
            assertEquals(listOf(6 to "1"), db.alarmDao().getAllSync().map { it.hour to it.daysOfWeek })
            assertEquals("08:00", db.medicationDao().getAllSync().single().times)
            assertEquals(0, db.blockedDao().getAllSync().size + db.contactDao().getAllSync().size)
        }
    }

    @Test fun theNameHasTheDate() = assertTrue(Regex("senioren-launcher-\\d{4}-\\d\\d-\\d\\d\\.json").matches(SettingsFile.name()))
}
