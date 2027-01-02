package com.seniorenlauncher.ui

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.CallLog
import android.telecom.Call
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.seniorenlauncher.FakeCallLog
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.AlarmEntry
import com.seniorenlauncher.data.model.AppSettings
import com.seniorenlauncher.data.model.Conversation
import com.seniorenlauncher.data.model.DayPartForecast
import com.seniorenlauncher.data.model.LayoutType
import com.seniorenlauncher.data.model.Medication
import com.seniorenlauncher.data.model.MedicationLog
import com.seniorenlauncher.data.model.Note
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.data.model.SafetyStatus
import com.seniorenlauncher.data.model.SmsMessage
import com.seniorenlauncher.data.model.WeatherData
import com.seniorenlauncher.data.telegram.TgCall
import com.seniorenlauncher.data.telegram.TgCallEnd
import com.seniorenlauncher.data.telegram.TgCallPhase
import com.seniorenlauncher.service.FakeTelecom
import com.seniorenlauncher.service.PastNotification
import com.seniorenlauncher.service.SeniorInCallService
import com.seniorenlauncher.ui.screens.*
import com.seniorenlauncher.ui.screens.home.*
import com.seniorenlauncher.ui.telegram.CallScreen
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.CallLogEntry
import com.seniorenlauncher.util.ContactTile
import com.seniorenlauncher.util.DialLookup
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import java.io.File

/**
 * The daily screens on a small phone (360x720 dp) with normal, large and the largest text, which leaves 180x360 dp:
 * no word is broken or cut off, no text is too small to read, and every button is on the screen and large enough for
 * a finger. One class per group and language, so they run in parallel.
 */
abstract class CompactScreensTest(private val language: String) : UiTest() {
    protected val name = "Екатерина Воскресенская"
    protected val now = System.currentTimeMillis()
    private val hour = 3_600_000L

    /** [fixed]: a screen that must fit without scrolling, so its buttons may not be below the edge either. */
    protected fun check(screen: String, fixed: Boolean = false, content: @Composable () -> Unit) {
        lang(language)
        val size = mutableIntStateOf(18)
        rule.setContent { SeniorenLauncherTheme(fontSize = size.intValue) { Surface(color = MaterialTheme.colorScheme.background) { key(size.intValue) { content() } } } }
        val problems = listOf(18, 24, 36).flatMap { s ->
            rule.runOnUiThread { size.intValue = s }
            rule.waitForIdle()
            shot("compact-$screen-$language-$s")
            dialogShot("compact-$screen-$language-$s-dialog")
            problems(fixed).map { "$s: $it" }
        }
        assertEquals("$screen in $language", "", problems.distinct().joinToString("\n"))
    }

    protected fun parts(screen: String, content: @Composable ColumnScope.() -> Unit) = check(screen) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp), Arrangement.spacedBy(8.dp), content = content)
    }

    private fun dialogShot(name: String) {
        val dialog = ShadowDialog.getLatestDialog()?.takeIf { it.isShowing } ?: return
        val view = dialog.window!!.decorView
        if (view.width == 0 || view.height == 0) return
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("uiShots") ?: return).apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun problems(fixed: Boolean): List<String> {
        val found = mutableListOf<String>()
        val screen = rule.activity.window.decorView
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            rule.runOnUiThread { node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results) }
            val layout = results.firstOrNull() ?: return@forEach
            val text = layout.layoutInput.text.text
            if (text.isBlank()) return@forEach
            val lines = layout.multiParagraph
            val inWord = (0 until layout.lineCount - 1).map { layout.getLineEnd(it) }.any { it in 1 until text.length && text[it - 1].isLetterOrDigit() && text[it].isLetterOrDigit() }
            if (inWord) found += "\"$text\" broken"
            val wide = (0 until layout.lineCount).any { layout.getLineRight(it) - layout.getLineLeft(it) > layout.layoutInput.constraints.maxWidth + 1 }
            // A name may end in "…", nothing else.
            if (text != name && (wide || lines.didExceedMaxLines || lines.height > node.size.height + 2)) found += "\"$text\" cut off"
            val sp = with(layout.layoutInput.density) { layout.layoutInput.style.fontSize.toPx() } / screen.resources.displayMetrics.density
            if (sp < 9) found += "\"$text\" tiny: $sp sp"
            val x = node.positionInRoot.x
            if (x < -1 || x + node.size.width > screen.width + 1) found += "\"$text\" off the screen: $x+${node.size.width}"
        }
        val density = rule.activity.resources.displayMetrics.density
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().forEach { node ->
            if (SemanticsProperties.EditableText in node.config) return@forEach // text fields bring their own size
            if (node.config.getOrNull(SemanticsProperties.Role) == Role.Switch) return@forEach // the whole row can be tapped
            val label = node.config.getOrNull(SemanticsProperties.Text)?.joinToString() ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "?"
            val w = node.size.width / density
            val h = node.size.height / density
            if (minOf(w, h) < 46) found += "button \"$label\" is only ${w.toInt()}x${h.toInt()} dp"
            val at = node.positionInRoot
            if (at.x < -1 || at.x + node.size.width > screen.width + 1) found += "button \"$label\" beside the screen"
            if (fixed && (at.y < -1 || at.y + node.size.height > screen.height + 1)) found += "button \"$label\" below the screen: ${(at.y + node.size.height) / density}"
        }
        return found
    }

    protected fun allow(vararg permissions: String) = shadowOf(LauncherApp.instance).grantPermissions(*permissions)

    protected val weather get() = WeatherData(
        temp = -12.4, condition = i18n(R.string.locatie_toegang_nodig), iconUrl = "", humidity = 80, windSpeed = 30.0,
        clothingAdvice = i18n(R.string.zet_verschijnen_bovenop_aan_voor), clothingIcons = "🧥 🧣 🧤"
    )
    protected fun call(id: Long, number: String, who: String?, type: Int, hoursAgo: Long, unseen: Boolean = false) =
        CallLogEntry(id, number, who, type, now - hoursAgo * hour, unseen = unseen)
}

abstract class CompactCallsTest(language: String) : CompactScreensTest(language) {
    private fun phoneAllowed() = allow(Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG)

    @Test fun phone() {
        noServices()
        phoneAllowed()
        FakeCallLog.set()
        val vm = ViewModelProvider(rule.activity)[SettingsViewModel::class.java]
        check("phone", fixed = true) { PhoneScreen({}, {}, vm) }
    }
    @Test fun keypad() = check("keypad", fixed = true) { DialerContent("", null, {}, {}, {}) }
    @Test fun keypadWithAName() = check("keypad-name", fixed = true) {
        DialerContent("2025550143", DialLookup.Match(name, "2025550143", whole = true), {}, {}, {})
    }
    @Test fun keypadSuggestsAName() = check("keypad-suggestion", fixed = true) {
        DialerContent("202555", DialLookup.Match(name, "+12025550143", whole = false), {}, {}, {})
    }
    @Test fun phoneNotAllowed() {
        noServices()
        val vm = ViewModelProvider(rule.activity)[SettingsViewModel::class.java]
        check("phone-permission", fixed = true) { PhoneScreen({}, {}, vm) }
    }
    @Test fun contacts() = check("contacts") {
        AllContactsList(emptyList(), listOf(DeviceContact(name, "+1 (202) 555-0143", isMe = true), DeviceContact("Dr. Wohlgemuth", "2025550177")), null, onToggleFavorite = {}, onContactSelected = {}, onSetMyNumber = {})
    }
    private fun someCalls() {
        phoneAllowed()
        FakeCallLog.set(
            call(1, "+12025550143", name, CallLog.Calls.MISSED_TYPE, 1, unseen = true), call(2, "+12025550143", name, CallLog.Calls.MISSED_TYPE, 30, unseen = true),
            call(3, "", null, CallLog.Calls.INCOMING_TYPE, 50), call(4, "+12025550177", null, CallLog.Calls.OUTGOING_TYPE, 80)
        )
    }
    @Test fun recents() { someCalls(); check("recents") { RecentsList(emptyList(), null, {}, {}) } }
    @Test fun person() { someCalls(); check("person") { RecentsList(emptyList(), "025550143", {}, {}) } }
    @Test fun hiddenPerson() { someCalls(); check("person-hidden") { RecentsList(emptyList(), "", {}, {}) } }

    private fun phoneCall(screen: String, state: Int) {
        noServices()
        val service = Robolectric.buildService(SeniorInCallService::class.java).create()
        try {
            val telecom = FakeTelecom(service.get())
            telecom.add("anna", "+12025550143", if (state == Call.STATE_RINGING) state else Call.STATE_DIALING)
            if (state == Call.STATE_ACTIVE) telecom.change("anna", state)
            check(screen, fixed = true) { IncomingCallScreen(onEnd = {}) }
        } finally { service.destroy() }
    }
    @Test fun ringing() = phoneCall("call-ringing", Call.STATE_RINGING)
    @Test fun active() = phoneCall("call-active", Call.STATE_ACTIVE)

    private fun telegram(phase: TgCallPhase, video: Boolean = false) =
        check("tg-${phase.javaClass.simpleName}-$video", fixed = true) { CallScreen(TgCall(1, 7, name, false, video, phase), null, {}, {}) }
    @Test fun telegramRinging() = telegram(TgCallPhase.Incoming)
    @Test fun telegramActive() = telegram(TgCallPhase.Active(now))
    @Test fun telegramVideo() = telegram(TgCallPhase.Active(now), video = true)
    @Test fun telegramEnded() = telegram(TgCallPhase.Ended(TgCallEnd.HungUp))
}

abstract class CompactHomeTest(language: String) : CompactScreensTest(language) {
    private val people = listOf(
        HomeApp("contact_1", name, null, null, null, androidx.compose.ui.graphics.Color.Blue, null, ContactTile(name, "1")),
        HomeApp("contact_2", "Papa", null, null, null, androidx.compose.ui.graphics.Color.Blue, null, ContactTile("Papa", "2"))
    )
    private fun home(screen: String, layout: LayoutType, locked: Boolean, arranging: Boolean = false) = check(screen) {
        HomeScreenContent(AppSettings(layout = layout, homeLocked = locked), people, 0, emptyMap(), 0, {}, {}, {}, {}, {}, {}, {}, arranging = arranging)
    }
    @Test fun home() = home("home", LayoutType.GRID_2x3, locked = false)
    @Test fun homeSmallTiles() = home("home-3x4", LayoutType.GRID_3x4, locked = true)
    @Test fun header() = check("header") { HomeTopBar(13, {}) }
    @Test fun headerBesideACameraHole() = check("header-hole") { Box(Modifier.padding(start = 24.dp)) { HomeTopBar(128, {}) } }
    @Test fun arranging() = home("home-arranging", LayoutType.GRID_2x3, locked = true, arranging = true)
    @Test fun clock() = check("clock") { BigClockDialog({}, true, weather) }
    @Test fun addTile() = check("add-tile") { AddTileDialog({}, {}, {}) }
    @Test fun pickPerson() = check("pick-person") { ContactPickerContent(listOf(DeviceContact(name, "2025550143"), DeviceContact("Papa", "2025550177")), {}, {}) }
    @Test fun nobodyToPick() = check("pick-nobody") { ContactPickerContent(emptyList(), {}, {}) }
    @Test fun tileOptions() = check("tile-options") { TileOptionsDialog(name, 1, 5, {}, {}, showMore = false, canRemove = true, onMore = {}, onRemove = {}, onDismiss = {}) }
    @Test fun fall() = check("fall", fixed = true) { FallDetectionDialog(120, {}, {}) }

    @Test fun messages() = parts("messages") {
        ConversationItem(Conversation("+12025550143", "Bonjour", now, name, isRead = false), {}, 1f)
        ConversationItem(Conversation("tg-7", "Bonjour", now, "Papa"), {}, 1f)
        MessageBubble(SmsMessage(1, "+12025550143", i18n(R.string.zet_verschijnen_bovenop_aan_voor), now, true, true), 1f)
        MessageBubble(SmsMessage(2, "+12025550143", "OK", now, false, true), 1f)
        DefaultSmsBanner {}
    }
    @Test fun messagesNotAllowed() = check("messages-permission") { PermissionRequestView {} }
    @Test fun messagesScreen() {
        noServices()
        allow(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS, Manifest.permission.READ_CONTACTS)
        check("messages-screen") { MessagesScreen(onBack = {}) }
    }
    @Test fun chat() {
        noServices()
        allow(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS, Manifest.permission.READ_CONTACTS)
        check("chat") { MessagesScreen(onBack = {}, initialAddress = "+12025550143") }
    }
}

abstract class CompactDailyTest(language: String) : CompactScreensTest(language) {
    private val pills = Medication(id = 1, name = "Hydrochlorothiazide", dose = "2 × 12,5 mg", times = "08:00,13:00,21:30", stockCount = 3, isPending = true)

    @Test fun weatherParts() = parts("weather") {
        SafetyStatus.entries.forEach { SafetyTrafficLight(it, -12.0) }
        ClothingIcons("🧥 🧣 🧤")
        AdviceCard(i18n(R.string.zet_verschijnen_bovenop_aan_voor), androidx.compose.ui.graphics.Color.Green, "🌱")
        listOf(R.string.ochtend, R.string.middag, R.string.avond).forEach { DayPartCard(DayPartForecast(i18n(it), -12, 0, i18n(R.string.onweer), "01d")) }
    }
    @Test fun weatherScreen() {
        noServices()
        val vm = ViewModelProvider(rule.activity)[WeatherViewModel::class.java]
        lang("en")
        val field = WeatherViewModel::class.java.getDeclaredField("_currentWeather").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") (field.get(vm) as MutableStateFlow<WeatherData?>).value = weather
        check("weather-screen") { WeatherScreen({}, vm) }
    }
    @Test fun weatherCity() = check("weather-city") { LocationDialog(emptyList(), {}, {}, {}, {}) }

    @Test fun medication() = parts("medication") {
        MedicationActionCard(pills) {}
        MedicationInfoCard(pills, {}, {})
        MedicationInfoCard(pills.copy(stockCount = 90), {}, {})
    }
    @Test fun medicationLog() = check("medication-log") {
        MedicationHistoryView(listOf(MedicationLog(1, 1, now, "08:00", "TAKEN"), MedicationLog(2, 9, now, "21:30", "MISSED")), listOf(pills))
    }
    @Test fun medicationScreen() { noServices(); check("medication-screen") { MedicationScreen {} } }
    @Test fun medicationEdit() = check("medication-edit") { MedicationEditDialog(pills, {}, {}) }

    @Test fun calendar() = parts("calendar") {
        EventCard(CalendarEventInfo(1, 1, "Ophthalmologist", now + 9_000_000, now + 9_900_000, null, false), {}, {})
        EventCard(CalendarEventInfo(2, 2, name, now, now, null, true), {}, {})
    }
    @Test fun calendarNotAllowed() = check("calendar-permission", fixed = true) { CalendarScreen {} }
    @Test fun calendarScreen() {
        allow(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        check("calendar-screen", fixed = true) { CalendarScreen {} }
    }
    @Test fun calendarAdd() = check("calendar-add") { SeniorFriendlyAddEventDialog({}, { _, _ -> }) }

    private val alarm = AlarmEntry(1, 21, 30, "Ophthalmologist", "1,2,3,4,5", isMorningRoutine = true)
    @Test fun alarms() = parts("alarms") { AlarmItem(alarm, {}, {}, {}); AlarmItem(alarm.copy(label = "", daysOfWeek = "", isMorningRoutine = false), {}, {}, {}) }
    @Test fun alarmEdit() {
        Robolectric.setupContentProvider(NoRingtones::class.java, "media")
        check("alarm-edit") { AlarmEditDialog(alarm, false, {}, {}) }
    }
    @Test fun alarmScreen() { noServices(); check("alarm-screen") { AlarmScreen({}) } }

    @Test fun notes() = parts("notes") { NoteCard(Note(1, "Einkaufsliste", "Brot, Milch", now), {}, {}); NoteCard(Note(2, "", "Brot, Milch", now), {}, {}) }
    @Test fun noteEdit() = check("note-edit") { NoteDialog(null, {}, { _, _ -> }) }
    @Test fun notesScreen() { noServices(); check("notes-screen") { NotesScreen {} } }

    @Test fun settings() = check("settings") {
        val s = AppSettings(pinIsSet = true, fallDetectionEnabled = true, settingsLocked = false, homeLocked = true)
        SettingsScreenContent(s, {}, {}, { com.seniorenlauncher.data.repository.SettingsRepository.PinCheck.Ok }, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
    @Test fun settingsFileWhat() = check("file-what") { SettingsFileDialog(FileDialog.What, {}, {}, {}) }
    @Test fun settingsFileReplace() {
        val text = """{"app":"senioren-launcher","version":1,"saved":1798560000000,"settings":{},"contacts":[{"name":"A","number":"1234","sos":true}],"blocked":["123"],
            "medicines":[{"name":"m","times":"08:00"}],"alarms":[{"hour":6,"minute":5}],"medical":{"name":"A"}}"""
        check("file-replace") { SettingsFileDialog(FileDialog.Replace(com.seniorenlauncher.util.SettingsFile.read(text) as com.seniorenlauncher.util.SettingsFile.Read.Content), {}, {}, {}) }
    }
    @Test fun settingsFileLoaded() = check("file-loaded") {
        SettingsFileDialog(FileDialog.Told(i18n(R.string.file_loaded), listOf(i18n(R.string.file_no_app, "WhatsApp, YouTube"), i18n(R.string.file_do_yourself))), {}, {}, {})
    }
    @Test fun earlier() = check("history") {
        NotificationHistoryContent(listOf(PastNotification("1", "com.whatsapp", name, now), PastNotification("2", "com.google.android.gm", "Einkaufsliste", now - 26 * 3_600_000L)), {}, {}, {})
    }
    @Test fun nothingEarlier() = check("history-empty", fixed = true) { NotificationHistoryContent(emptyList(), {}, {}, {}) }
}

class NoRingtones : android.content.ContentProvider() {
    override fun onCreate() = true
    override fun getType(uri: android.net.Uri): String? = null
    override fun insert(uri: android.net.Uri, values: android.content.ContentValues?): android.net.Uri? = null
    override fun delete(uri: android.net.Uri, selection: String?, args: Array<String>?) = 0
    override fun update(uri: android.net.Uri, values: android.content.ContentValues?, selection: String?, args: Array<String>?) = 0
    override fun query(uri: android.net.Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?) =
        android.database.MatrixCursor(projection ?: arrayOf("_id"))
}

class CompactCallsGermanTest : CompactCallsTest("de")
class CompactCallsRussianTest : CompactCallsTest("ru")
class CompactCallsEnglishTest : CompactCallsTest("en")
class CompactCallsSpanishTest : CompactCallsTest("es")
class CompactHomeGermanTest : CompactHomeTest("de")
class CompactHomeRussianTest : CompactHomeTest("ru")
class CompactHomeEnglishTest : CompactHomeTest("en")
class CompactHomeSpanishTest : CompactHomeTest("es")
class CompactDailyGermanTest : CompactDailyTest("de")
class CompactDailyRussianTest : CompactDailyTest("ru")
class CompactDailyEnglishTest : CompactDailyTest("en")
class CompactDailySpanishTest : CompactDailyTest("es")
