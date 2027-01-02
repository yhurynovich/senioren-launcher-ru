package com.seniorenlauncher.util

import android.content.Context
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.ALL_APPS
import com.seniorenlauncher.data.model.AlarmEntry
import com.seniorenlauncher.data.model.AppSettings
import com.seniorenlauncher.data.model.AppTheme
import com.seniorenlauncher.data.model.BlockedNumber
import com.seniorenlauncher.data.model.EmergencyInfo
import com.seniorenlauncher.data.model.LayoutType
import com.seniorenlauncher.data.model.Medication
import com.seniorenlauncher.data.model.QuickContact
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The launcher's settings as a readable file, for a new phone or as a backup.
 *
 * Each setting is named here one by one, so nothing gets into the file by accident. [NOT_SAVED] are the ones that must
 * never be in it (the PIN) or belong to one phone. People, medicines, alarms, blocked numbers and medical information
 * go along only when the helper says so: the file isn't encrypted.
 */
object SettingsFile {
    const val MIME = "application/json"
    const val VERSION = 1
    private const val APP = "senioren-launcher"
    /** Larger is not a settings file. */
    const val MAX_BYTES = 2_000_000

    /** Fields of [AppSettings] that stay out of the file; a test checks that all others are in it. */
    val NOT_SAVED = setOf("pinIsSet", "settingsLocked", "hasCompletedSetup", "privacyAccepted", "userPhoneNumber", "stepsToday", "restartSetupOnReboot")

    fun name(now: Date = Date()) = "senioren-launcher-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now) + ".json"

    // ---- saving --------------------------------------------------------------------------

    suspend fun write(ctx: Context, withPeople: Boolean, now: Long = System.currentTimeMillis()): String {
        val s = LauncherApp.instance.settingsRepository.settingsFlow.first()
        // A person's tile on Home is a name and a number: only together with the people.
        val tiles = s.appMappings.filterKeys { withPeople || !ContactTile.isId(it) }
        fun kept(id: String) = !ContactTile.isId(id) || id in tiles
        val file = JSONObject().put("app", APP).put("version", VERSION).put("saved", now)
            .put("settings", JSONObject()
                .put("theme", s.theme.name).put("layout", s.layout.name).put("fontSize", s.fontSize).put("language", s.language)
                .put("nightModeAuto", s.nightModeAuto)
                .put("visibleApps", JSONArray(s.visibleApps.filter(::kept))).put("appOrder", JSONArray(s.appOrder.filter(::kept)))
                .put("appMappings", JSONObject(tiles.mapValues { (id, value) -> if (ContactTile.isId(id)) ContactTile.decode(value).copy(photo = null).encode() else value }))
                .put("fallDetectionEnabled", s.fallDetectionEnabled).put("fallSeconds", s.fallSeconds)
                .put("batteryAlertEnabled", s.batteryAlertEnabled).put("chargingReminderEnabled", s.chargingReminderEnabled)
                .put("scamProtectionEnabled", s.scamProtectionEnabled)
                .put("telegramCallsAll", s.telegramCallsAll).put("telegramCallsInternational", s.telegramCallsInternational)
                .put("telegramPhotos", s.telegramPhotos).put("autoAnswerStarred", s.autoAnswerStarred)
                .put("tidyOnScreenOff", s.tidyOnScreenOff).put("keepOpenApps", JSONArray(s.keepOpenApps))
                .put("sosBarVisible", s.sosBarVisible).put("homeLocked", s.homeLocked).put("talkingClock", s.talkingClock)
                .put("notificationHistory", s.notificationHistory)
                .put("keepRingVolume", VolumeGuard.isOn(ctx)))
            // For the list of what is missing: a package name says nothing to the helper.
            .put("appNames", JSONObject(tiles.filterKeys { !ContactTile.isId(it) }.values.associateWith { appName(ctx, it) ?: it }))
        if (withPeople) {
            val db = LauncherApp.instance.database
            file.put("contacts", JSONArray(db.contactDao().getAllSync().map {
                JSONObject().put("name", it.name).put("number", it.phoneNumber).put("emoji", it.emoji).put("color", it.color).put("sos", it.isSosContact).put("order", it.sortOrder)
            }))
            file.put("medicines", JSONArray(db.medicationDao().getAllSync().map {
                JSONObject().put("name", it.name).put("dose", it.dose).put("times", it.times).put("days", it.daysOfWeek).put("active", it.active)
                    .put("stock", it.stockCount).put("lowStock", it.lowStockThreshold)
            }))
            file.put("alarms", JSONArray(db.alarmDao().getAllSync().map {
                JSONObject().put("hour", it.hour).put("minute", it.minute).put("label", it.label).put("days", it.daysOfWeek).put("enabled", it.enabled).put("morning", it.isMorningRoutine)
            }))
            file.put("blocked", JSONArray(db.blockedDao().getAllSync().map { it.phoneNumber }))
            db.emergencyDao().get().first()?.let { file.put("medical", medicalToJson(it)) }
        }
        return file.toString(2)
    }

    private fun appName(ctx: Context, pkg: String): String? =
        try { ctx.packageManager.run { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() } } catch (_: Exception) { null }

    private fun medicalToJson(e: EmergencyInfo) = JSONObject()
        .put("name", e.fullName).put("birthDate", e.birthDate).put("address", e.address).put("bloodType", e.bloodType).put("allergies", e.allergies)
        .put("conditions", e.conditions).put("pacemaker", e.hasPacemaker).put("doctorName", e.doctorName).put("doctorPhone", e.doctorPhone)
        .put("contactName", e.iceContactName).put("contactPhone", e.iceContactPhone)

    // ---- reading -------------------------------------------------------------------------

    sealed interface Read {
        /** Not a settings file, or a damaged one. */
        data object NotOurs : Read
        data object TooNew : Read
        /** Read completely, but nothing has been changed yet. */
        data class Content(
            val saved: Long,
            internal val settings: JSONObject,
            internal val appNames: Map<String, String>,
            val contacts: List<QuickContact>,
            val medicines: List<Medication>,
            val alarms: List<AlarmEntry>,
            val blocked: List<String>,
            val medical: EmergencyInfo?
        ) : Read {
            val hasPeople get() = contacts.isNotEmpty() || medicines.isNotEmpty() || alarms.isNotEmpty() || blocked.isNotEmpty() || medical != null
        }
    }

    fun read(text: String): Read = try {
        val file = JSONObject(text)
        when {
            file.optString("app") != APP -> Read.NotOurs
            file.getInt("version") > VERSION -> Read.TooNew
            else -> {
                val names = file.optJSONObject("appNames") ?: JSONObject()
                Read.Content(
                    saved = file.getLong("saved"),
                    settings = file.getJSONObject("settings"),
                    appNames = names.keys().asSequence().associateWith { names.getString(it) },
                    contacts = objects(file, "contacts").map {
                        QuickContact(name = it.getString("name"), phoneNumber = it.getString("number"), emoji = it.optString("emoji", "👤"),
                            color = it.optLong("color", 0xFF718096), isSosContact = it.optBoolean("sos"), sortOrder = it.optInt("order"))
                    }.filter { c -> c.phoneNumber.any { it.isDigit() } },
                    medicines = objects(file, "medicines").map {
                        Medication(name = it.getString("name"), dose = it.optString("dose"), times = it.getString("times").split(",").map { t -> t.trim() }.filter(TIME::matches).joinToString(","),
                            daysOfWeek = days(it.optString("days")), active = it.optBoolean("active", true), stockCount = it.optInt("stock"), lowStockThreshold = it.optInt("lowStock", 5))
                    },
                    alarms = objects(file, "alarms").map {
                        AlarmEntry(hour = it.getInt("hour"), minute = it.getInt("minute"), label = it.optString("label"), daysOfWeek = days(it.optString("days")),
                            enabled = it.optBoolean("enabled", true), isMorningRoutine = it.optBoolean("morning"))
                    }.filter { it.hour in 0..23 && it.minute in 0..59 },
                    blocked = strings(file.optJSONArray("blocked")).filter { n -> n.any { it.isDigit() } },
                    medical = file.optJSONObject("medical")?.let {
                        EmergencyInfo(fullName = it.optString("name"), birthDate = it.optString("birthDate"), address = it.optString("address"), bloodType = it.optString("bloodType"),
                            allergies = it.optString("allergies"), conditions = it.optString("conditions"), hasPacemaker = it.optBoolean("pacemaker"),
                            doctorName = it.optString("doctorName"), doctorPhone = it.optString("doctorPhone"), iceContactName = it.optString("contactName"), iceContactPhone = it.optString("contactPhone"))
                    }?.takeIf { it != EmergencyInfo() }
                )
            }
        }
    } catch (_: Exception) { Read.NotOurs }

    private val TIME = Regex("([01]?\\d|2[0-3]):[0-5]\\d")

    /** The schedulers expect "1,2,…,7" and nothing else. */
    private fun days(text: String) = text.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.joinToString(",")

    private fun objects(o: JSONObject, name: String) = o.optJSONArray(name)?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.orEmpty()
    private fun strings(a: JSONArray?) = a?.let { (0 until it.length()).map { i -> it.getString(i) } }.orEmpty()

    // ---- loading -------------------------------------------------------------------------

    /**
     * Replaces the settings. People and their tiles on Home, medicines, alarms and blocked numbers are only added: a file from last year must
     * not take away the SOS contact of today. Returns what the helper still has to do, in the language of the file.
     */
    suspend fun load(ctx: Context, content: Read.Content): List<String> {
        val repository = LauncherApp.instance.settingsRepository
        val o = content.settings
        val todo = mutableListOf<String>()

        val stored = o.optJSONObject("appMappings") ?: JSONObject()
        val tiles = stored.keys().asSequence().filter { ',' !in it }.associateWith { stored.getString(it) }
            .filter { (id, value) -> if (ContactTile.isId(id)) ContactTile.decode(value).number.any { it.isDigit() } else id.startsWith("mapped_") }
        val (here, missing) = tiles.entries.partition { (id, value) -> ContactTile.isId(id) || ctx.packageManager.getLaunchIntentForPackage(value) != null }
        // Somebody's tile on Home is never taken away either: most files have no people in them.
        val iso = PhoneMatch.countryIso(ctx)
        fun person(value: String) = PhoneMatch.normalize(ContactTile.decode(value).number, iso)
        val now = repository.settingsFlow.first()
        val people = now.appMappings.filterKeys(ContactTile::isId)
        val inFile = here.filter { ContactTile.isId(it.key) }.map { person(it.value) }.toSet()
        val staying = people.filter { (id, value) -> id in now.visibleApps && person(value) !in inFile }
        val photos = people.values.associate { person(it) to ContactTile.decode(it).photo }
        val mappings = staying + here.associate { (id, value) ->
            id to if (ContactTile.isId(id)) ContactTile.decode(value).copy(photo = photos[person(value)]).encode() else value
        }
        val known = mappings.keys + ALL_APPS.map { it.id }

        val language = o.optString("language").takeIf { it in LocaleHelper.SUPPORTED }
        repository.updateSettings { old ->
            fun on(name: String, now: Boolean) = o.optBoolean(name, now)
            old.copy(
                theme = AppTheme.entries.firstOrNull { it.name == o.optString("theme") } ?: old.theme,
                layout = LayoutType.entries.firstOrNull { it.name == o.optString("layout") } ?: old.layout,
                fontSize = o.optInt("fontSize", old.fontSize).coerceIn(16, 36),
                language = language ?: old.language,
                nightModeAuto = on("nightModeAuto", old.nightModeAuto),
                visibleApps = if (o.has("visibleApps")) strings(o.optJSONArray("visibleApps")).filter { it in known }.toSet() + staying.keys else old.visibleApps,
                fallSeconds = o.optInt("fallSeconds", old.fallSeconds).coerceIn(FallDetection.SECONDS),
                batteryAlertEnabled = on("batteryAlertEnabled", old.batteryAlertEnabled),
                chargingReminderEnabled = on("chargingReminderEnabled", old.chargingReminderEnabled),
                scamProtectionEnabled = on("scamProtectionEnabled", old.scamProtectionEnabled),
                telegramCallsAll = on("telegramCallsAll", old.telegramCallsAll),
                telegramCallsInternational = on("telegramCallsInternational", old.telegramCallsInternational),
                telegramPhotos = on("telegramPhotos", old.telegramPhotos),
                autoAnswerStarred = on("autoAnswerStarred", old.autoAnswerStarred),
                tidyOnScreenOff = on("tidyOnScreenOff", old.tidyOnScreenOff),
                keepOpenApps = if (o.has("keepOpenApps")) strings(o.optJSONArray("keepOpenApps")).filter { ',' !in it }.toSet() else old.keepOpenApps,
                sosBarVisible = on("sosBarVisible", old.sosBarVisible),
                homeLocked = on("homeLocked", old.homeLocked),
                talkingClock = on("talkingClock", old.talkingClock),
                notificationHistory = on("notificationHistory", old.notificationHistory)
            )
        }
        if (o.has("appMappings")) repository.setAppMappings(mappings)
        if (o.has("appOrder")) repository.setAppOrder((strings(o.optJSONArray("appOrder")).filter { it in known } + now.appOrder.filter { it in staying }).distinct())
        if (language != null) { LocaleHelper.save(ctx, language); Str.refresh(ctx) }
        val fall = o.optBoolean("fallDetectionEnabled")
        FallDetection.set(ctx, fall)
        val volume = o.optBoolean("keepRingVolume")
        if (volume != VolumeGuard.isOn(ctx)) VolumeGuard.setOn(ctx, volume)

        loadPeople(ctx, content)

        if (missing.isNotEmpty()) todo += i18n(R.string.file_no_app, missing.map { content.appNames[it.value] ?: it.value }.distinct().joinToString())
        if (fall && !FallDetection.isPermitted(ctx)) todo += i18n(R.string.file_needs_permission, i18n(R.string.valdetectie))
        if (o.optBoolean("tidyOnScreenOff") && !Tidy.accessibilityEnabled(ctx)) todo += i18n(R.string.file_needs_permission, i18n(R.string.tidy_title))
        return todo + i18n(R.string.file_do_yourself)
    }

    private suspend fun loadPeople(ctx: Context, content: Read.Content) {
        val db = LauncherApp.instance.database
        val iso = PhoneMatch.countryIso(ctx)
        fun key(number: String) = PhoneMatch.normalize(number, iso)

        val contacts = db.contactDao().getAllSync().associateBy { key(it.phoneNumber) }.toMutableMap()
        for (c in content.contacts) {
            val here = contacts[key(c.phoneNumber)]
            // Known already: only somebody who gets the SOS in the file gets it here too.
            if (here == null) { db.contactDao().insert(c); contacts[key(c.phoneNumber)] = c }
            else if (c.isSosContact && !here.isSosContact) db.contactDao().insert(here.copy(isSosContact = true))
        }
        val blocked = db.blockedDao().getAllSync().map { key(it.phoneNumber) }.toMutableSet()
        for (n in content.blocked) if (blocked.add(key(n))) db.blockedDao().insert(BlockedNumber(n))

        val medicines = db.medicationDao().getAllSync().map { it.name.lowercase() to it.times }.toMutableSet()
        for (m in content.medicines) if (medicines.add(m.name.lowercase() to m.times)) {
            val id = db.medicationDao().insert(m)
            if (m.active && m.times.isNotEmpty()) MedicationAlarmScheduler.scheduleAlarms(ctx, m.copy(id = id))
        }
        val alarms = db.alarmDao().getAllSync().map { Triple(it.hour, it.minute, it.label) }.toMutableSet()
        for (a in content.alarms) if (alarms.add(Triple(a.hour, a.minute, a.label))) {
            val id = db.alarmDao().insert(a)
            if (a.enabled) AlarmScheduler.scheduleAlarm(ctx, a.copy(id = id))
        }
        val medical = content.medical
        if (medical != null && (db.emergencyDao().get().first() ?: EmergencyInfo()).copy(id = 1) == EmergencyInfo()) db.emergencyDao().save(medical)
    }
}
