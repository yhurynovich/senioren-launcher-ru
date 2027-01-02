package com.seniorenlauncher.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelProvider
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.mayChangeSettings
import com.seniorenlauncher.data.model.AppTheme
import com.seniorenlauncher.data.model.EmergencyInfo
import com.seniorenlauncher.ui.screens.SettingsViewModel
import com.seniorenlauncher.ui.screens.SetupWizardScreen
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowNotificationManager
import org.robolectric.shadows.ShadowSettings

/** Robolectric 4.14 has no switch for this one. */
@Implements(NotificationManager::class)
class FullScreenIntentShadow : ShadowNotificationManager() {
    @Implementation(minSdk = 34) fun canUseFullScreenIntent(): Boolean = allowed
    companion object { var allowed = true }
}

/** The setup wizard as a helper or a senior walks through it, with permissions given and refused. */
@Config(shadows = [FullScreenIntentShadow::class])
class WizardTest : UiTest() {
    private var finished = false
    private val app get() = LauncherApp.instance
    private lateinit var settings: SettingsViewModel

    private val asked = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        Manifest.permission.FOREGROUND_SERVICE_LOCATION, Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS, Manifest.permission.RECORD_AUDIO,
        Manifest.permission.SEND_SMS, Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.ACTIVITY_RECOGNITION,
        Manifest.permission.FOREGROUND_SERVICE_HEALTH, Manifest.permission.CAMERA, Manifest.permission.POST_NOTIFICATIONS)

    /** Everything a helper can switch on in the wizard. */
    private fun allAllowed() {
        shadowOf(app).grantPermissions(*asked.toTypedArray())
        ShadowSettings.setCanDrawOverlays(true)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        FullScreenIntentShadow.allowed = true
        shadowOf(app.packageManager).setCanRequestPackageInstalls(true)
        shadowOf(app.getSystemService(PowerManager::class.java)).setIgnoringBatteryOptimizations(app.packageName, true)
        Settings.Secure.putString(app.contentResolver, "enabled_notification_listeners", "${app.packageName}/com.seniorenlauncher.service.NotificationListener")
        val roles = shadowOf(app.getSystemService(RoleManager::class.java))
        listOf(RoleManager.ROLE_HOME, RoleManager.ROLE_DIALER, RoleManager.ROLE_SMS).forEach { roles.addAvailableRole(it); roles.addHeldRole(it) }
    }

    private fun nothingAllowed() {
        shadowOf(app).denyPermissions(*asked.toTypedArray())
        shadowOf(app.packageManager).setCanRequestPackageInstalls(false)
        FullScreenIntentShadow.allowed = false
    }

    private fun wizard(code: String = "en", accepted: Boolean = true, restore: StateRestorationTester? = null) {
        noServices()
        lang(code)
        freshSettings()
        mayChangeSettings(app, false) // Robolectric starts with it on, a phone with it off
        settings = ViewModelProvider(rule.activity)[SettingsViewModel::class.java]
        if (accepted) settings.acceptPrivacy()
        val content: @androidx.compose.runtime.Composable () -> Unit = {
            val s = settings.settings.collectAsState().value
            SeniorenLauncherTheme(appTheme = s.theme, fontSize = s.fontSize) { SetupWizardScreen(onFinished = { finished = true }, settingsVm = settings) }
        }
        if (restore != null) restore.setContent(content) else rule.setContent(content)
        rule.waitForIdle()
        if (accepted) rule.waitUntil(10_000) { shows(R.string.ik_ben_de_mantelzorger) }
    }

    private fun shows(text: String) = rule.onAllNodesWithText(text, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
    private fun shows(id: Int) = shows(i18n(id))

    private fun waitFor(id: Int, vararg args: Any) = rule.waitUntil("waiting for \"${i18n(id, *args)}\"", 10_000) { shows(i18n(id, *args)) }

    /** The button is on the screen without searching for it, or can be scrolled to. */
    private fun press(id: Int, vararg args: Any) {
        waitFor(id, *args)
        val button = rule.onAllNodesWithText(i18n(id, *args), ignoreCase = true).onFirst()
        try { button.performScrollTo() } catch (_: AssertionError) { } // not in a list: always visible
        button.assertIsDisplayed()
        button.tap()
        rule.waitForIdle()
    }

    /** Saving goes on after the screen has moved on: give it the time, without failing here. */
    private fun eventually(done: () -> Boolean) = repeat(100) {
        shadowOf(android.os.Looper.getMainLooper()).idle()
        if (done()) return
        Thread.sleep(50)
    }

    private fun field(index: Int) = rule.onAllNodes(hasSetTextAction())[index]

    private fun permissionSteps(answer: Int) {
        for (step in 1..6) {
            waitFor(R.string.stap_van, step, 6)
            if (answer == R.string.volgende_stap && step == 6) return
            press(answer)
        }
    }

    // ---- both routes from start to finish

    @Test fun theCaregiverSetsUpThePhoneAndHandsItOver() {
        allAllowed()
        wizard()
        press(R.string.ik_ben_de_mantelzorger)
        permissionSteps(R.string.volgende_stap)
        lastPermissionButton()
        waitFor(R.string.wekker_sos_rechten); press(R.string.volgende_2)
        waitFor(R.string.tidy_toggle); press(R.string.volgende_2)
        waitFor(R.string.standaard_apps); press(R.string.volgende_2)
        waitFor(R.string.setup_extra_title); press(R.string.volgende_2)
        waitFor(R.string.hoofdcontacten_instellen)
        field(0).performTextInput("Anna"); field(1).performTextInput("0612345678")
        addContact()
        press(R.string.volgende_2)
        waitFor(R.string.valdetectie_2); press(R.string.volgende_2)
        waitFor(R.string.beveiliging_instellen)
        enterPin("4826")
        waitFor(R.string.de_techniek_is_klaar); press(R.string.start_visuele_instellingen)
        waitFor(R.string.welkom); press(R.string.beginnen)
        waitFor(R.string.welkom_hoe_groot_wilt_u); press(R.string.volgende_2)
        waitFor(R.string.welkom_welke_kleuren_vindt_u); press(R.string.volgende_2)
        rule.waitUntil(10_000) { finished }

        val contacts = runBlocking { app.database.contactDao().getSosContactsSync() }
        assertEquals(listOf("Anna" to "0612345678"), contacts.map { it.name to it.phoneNumber })
        fun saved() = runBlocking { app.settingsRepository.settingsFlow.first() }.let { "done ${it.hasCompletedSetup}, PIN ${it.pinIsSet}, locked ${it.settingsLocked}" }
        eventually { saved() == "done true, PIN true, locked true" }
        assertEquals("done true, PIN true, locked true", saved())
        assertTrue(runBlocking { app.settingsRepository.pinMatches("4826") })
    }

    @Test fun theSeniorSetsUpThePhoneAlone() {
        allAllowed()
        wizard()
        press(R.string.ik_ben_de_gebruiker)
        waitFor(R.string.welkom); press(R.string.beginnen)
        permissionSteps(R.string.volgende_stap)
        lastPermissionButton()
        waitFor(R.string.de_telefoon_veilig_maken); press(R.string.het_is_gelukt_ga_verder)
        waitFor(R.string.setup_extra_title); press(R.string.volgende_2)
        waitFor(R.string.welkom_hoe_groot_wilt_u); press(R.string.dit_is_reusachtig); press(R.string.volgende_2)
        waitFor(R.string.welkom_welke_kleuren_vindt_u); press(R.string.volgende_2)
        waitFor(R.string.wie_wilt_u_bellen_in)
        field(0).performTextInput("Piet"); field(1).performTextInput("0687654321")
        press(R.string.bewaar_contact)
        rule.waitUntil(10_000) { finished }
        assertEquals(listOf("Piet"), runBlocking { app.database.contactDao().getSosContactsSync() }.map { it.name })
    }

    private fun lastPermissionButton() {
        assertFalse("\"Start the app\" while the setup goes on", shows(R.string.start_de_app))
        press(R.string.volgende_stap)
    }

    private fun addContact() {
        // The "+" next to the two fields.
        val plus = rule.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes()
            .filter { n -> n.config.getOrNull(SemanticsProperties.EditableText) == null && n.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() }
            .minBy { it.boundsInRoot.top }
        rule.onNode(SemanticsMatcher("plus") { it.id == plus.id }).tap()
        rule.waitForIdle()
    }

    private fun enterPin(pin: String) {
        field(0).performTextInput(pin)
        if (rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size > 1) field(1).performTextInput(pin)
        press(R.string.beveiliging_opslaan)
    }

    // ---- refusing

    @Test fun aHelperWhoRefusesEverythingIsNeverStuck() {
        nothingAllowed()
        wizard()
        press(R.string.ik_ben_de_mantelzorger)
        permissionSteps(R.string.nu_even_niet)
        waitFor(R.string.wekker_sos_rechten); press(R.string.nu_even_niet)
        waitFor(R.string.tidy_toggle); press(R.string.volgende_2)
        waitFor(R.string.standaard_apps); press(R.string.nu_even_niet)
        waitFor(R.string.setup_extra_title); press(R.string.volgende_2)
        waitFor(R.string.hoofdcontacten_instellen)
    }

    // ---- the extras

    private fun awayAndBack() {
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    private fun telegramInstalled() {
        val telegram = android.content.ComponentName("org.telegram.messenger", "org.telegram.ui.LaunchActivity")
        shadowOf(app.packageManager).addActivityIfNotPresent(telegram)
        shadowOf(app.packageManager).addIntentFilterForActivity(telegram, android.content.IntentFilter(android.content.Intent.ACTION_MAIN).apply { addCategory(android.content.Intent.CATEGORY_LAUNCHER) })
        awayAndBack()
        waitFor(R.string.setup_tg_open)
    }

    private fun toExtras() {
        allAllowed()
        wizard()
        press(R.string.ik_ben_de_mantelzorger)
        permissionSteps(R.string.volgende_stap)
        press(R.string.volgende_stap)
        waitFor(R.string.wekker_sos_rechten); press(R.string.volgende_2)
        waitFor(R.string.tidy_toggle); press(R.string.volgende_2)
        waitFor(R.string.standaard_apps); press(R.string.volgende_2)
        waitFor(R.string.setup_extra_title)
    }

    private fun opened(): android.content.Intent? = shadowOf(rule.activity).nextStartedActivity ?: shadowOf(app).nextStartedActivity

    @Test fun theBrightnessIsAllowedOnAndroidsOwnPage() {
        toExtras()
        while (opened() != null) { }
        press(R.string.setup_allow)
        val page = opened()!!
        assertEquals(Settings.ACTION_MANAGE_WRITE_SETTINGS to "package:${app.packageName}", page.action to page.dataString)
        mayChangeSettings(app, true)
        awayAndBack()
        waitFor(R.string.setup_allowed)
        assertFalse("nothing left to allow", shows(R.string.setup_allow))
        mayChangeSettings(app, false)
    }

    @Test fun telegramComesFromTheStoreAndOpensOnceItIsThere() {
        toExtras()
        while (opened() != null) { }
        press(R.string.setup_tg_install)
        assertEquals("market://details?id=org.telegram.messenger", opened()!!.dataString)
        telegramInstalled()
        assertFalse(shows(R.string.setup_tg_install))
        while (opened() != null) { }
        press(R.string.setup_tg_open)
        assertEquals("org.telegram.messenger", opened()!!.component?.packageName)
    }

    // ---- Back

    @Test fun backInThePermissionsGoesOnePermissionBack() {
        nothingAllowed()
        wizard()
        press(R.string.ik_ben_de_mantelzorger)
        press(R.string.nu_even_niet); press(R.string.nu_even_niet)
        waitFor(R.string.stap_van, 3, 6)
        systemBack()
        waitFor(R.string.stap_van, 2, 6)
        systemBack()
        waitFor(R.string.stap_van, 1, 6)
        systemBack()
        waitFor(R.string.ik_ben_de_mantelzorger)
    }

    // ---- what is saved

    private fun toContacts() {
        allAllowed()
        wizard()
        press(R.string.ik_ben_de_mantelzorger)
        permissionSteps(R.string.volgende_stap)
        press(R.string.volgende_stap)
        waitFor(R.string.wekker_sos_rechten); press(R.string.volgende_2)
        waitFor(R.string.tidy_toggle); press(R.string.volgende_2)
        waitFor(R.string.standaard_apps); press(R.string.volgende_2)
        waitFor(R.string.setup_extra_title); press(R.string.volgende_2)
        waitFor(R.string.hoofdcontacten_instellen)
    }

    /** The phone's own contacts. */
    class PhoneBook : android.content.ContentProvider() {
        override fun onCreate() = true
        override fun query(u: android.net.Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?): android.database.Cursor =
            android.database.MatrixCursor(p).apply { listOf("Anna", "Bert", "Carla", "Dirk", "Eva").forEachIndexed { i, name -> addRow(arrayOf(name, "061234567$i")) } }
        override fun getType(uri: android.net.Uri): String? = null
        override fun insert(uri: android.net.Uri, values: android.content.ContentValues?) = null
        override fun delete(u: android.net.Uri, s: String?, a: Array<String>?) = 0
        override fun update(u: android.net.Uri, v: android.content.ContentValues?, s: String?, a: Array<String>?) = 0
    }

    /** By finger, as on a phone. Otherwise the search field takes the focus at once and never comes to rest here. */
    private fun byFinger() = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(true)

    private fun textIs(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun openContacts(whenever: String) {
        press(R.string.kies_uit_contacten)
        try { rule.waitUntil(5_000) { shows(R.string.kies_een_contact) && textIs("Anna") } }
        catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
            shot("wizard-contacts-stuck")
            throw AssertionError("contacts $whenever: open ${shows(R.string.kies_een_contact)}, filled ${textIs("Anna")}", e)
        }
    }

    private fun choose(name: String) {
        // By searching: the last ones are below the edge of the list.
        rule.onNode(hasSetTextAction() and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.isDialog())).performTextInput(name.take(2))
        rule.onNodeWithText(name).tap()
        closed()
    }

    private fun closed() = rule.waitUntil("contacts closed", 5_000) { !shows(R.string.kies_een_contact) }

    @Test fun theContactsOpenAgainAndAgain() {
        byFinger()
        org.robolectric.Robolectric.setupContentProvider(PhoneBook::class.java, android.provider.ContactsContract.AUTHORITY)
        toContacts()
        openContacts("the first time")
        press(R.string.annuleren); closed()
        openContacts("after Cancel")
        rule.runOnUiThread { org.robolectric.shadows.ShadowDialog.getLatestDialog().let { (it as androidx.activity.ComponentDialog).onBackPressedDispatcher.onBackPressed() } }
        closed()
        openContacts("after the phone's Back")
        choose("Bert")
        openContacts("after choosing one")
        press(R.string.annuleren); closed()
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        openContacts("after the launcher was away")
        choose("Carla")
        openContacts("with two chosen")
        choose("Dirk")
        openContacts("with three chosen")
        choose("Eva")
        shot("wizard-contacts-four")
        rule.onNodeWithText(i18n(R.string.kies_uit_contacten)).assertIsDisplayed().assertIsNotEnabled()
        rule.onAllNodes(androidx.compose.ui.test.hasContentDescription(i18n(R.string.verwijderen))).onFirst().tap()
        openContacts("with room again")
    }

    @Test fun withoutThePermissionTheContactsAskForIt() {
        byFinger()
        org.robolectric.Robolectric.setupContentProvider(PhoneBook::class.java, android.provider.ContactsContract.AUTHORITY)
        toContacts()
        shadowOf(app).denyPermissions(Manifest.permission.READ_CONTACTS)
        press(R.string.kies_uit_contacten)
        waitFor(R.string.toestemming_geven)
        assertFalse(textIs("Anna"))
        // Given on Android's own page.
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        rule.waitUntil("the contacts appear", 5_000) { textIs("Anna") }
        assertFalse(shows(R.string.toestemming_geven))
    }

    private fun sosContacts() = runBlocking { app.database.contactDao().getSosContactsSync() }.map { it.name }

    @Test fun aContactThatWasTypedButNotAddedIsNotLost() {
        toContacts()
        field(0).performTextInput("Anna"); field(1).performTextInput("0612345678")
        press(R.string.volgende_2)
        waitFor(R.string.valdetectie_2)
        assertEquals(listOf("Anna"), sosContacts())
    }

    @Test fun backAndNextDoesNotSaveAContactTwice() {
        toContacts()
        field(0).performTextInput("Anna"); field(1).performTextInput("0612345678")
        addContact()
        press(R.string.volgende_2)
        waitFor(R.string.valdetectie_2)
        systemBack()
        waitFor(R.string.hoofdcontacten_instellen)
        rule.waitUntil("the saved contact is shown", 10_000) { shows("Anna") }
        press(R.string.volgende_2)
        waitFor(R.string.valdetectie_2)
        assertEquals(listOf("Anna"), sosContacts())
    }

    @Test fun settingUpAgainKeepsTheMedicalInformation() {
        noServices()
        runBlocking { app.database.emergencyDao().save(EmergencyInfo(fullName = "Jan", bloodType = "A+", allergies = "Penicillin")) }
        toContacts()
        field(0).performTextInput("Anna"); field(1).performTextInput("0612345678")
        addContact()
        press(R.string.volgende_2)
        waitFor(R.string.valdetectie_2)
        val info = runBlocking { app.database.emergencyDao().get().first() }!!
        assertEquals(listOf("Jan", "A+", "Penicillin", "Anna"), listOf(info.fullName, info.bloodType, info.allergies, info.iceContactName))
    }

    private fun toPin() {
        toContacts()
        press(R.string.volgende_2)
        waitFor(R.string.valdetectie_2); press(R.string.volgende_2)
        waitFor(R.string.beveiliging_instellen)
    }

    @Test fun aPinThatIsTooEasyOrMistypedIsRefused() {
        toPin()
        val save = rule.onNodeWithText(i18n(R.string.beveiliging_opslaan))
        field(0).performTextInput("1234"); field(1).performTextInput("1234")
        rule.onNodeWithText(i18n(R.string.pin_weak)).assertExists()
        save.assertIsNotEnabled()
        field(0).performTextClearance(); field(1).performTextClearance()
        field(0).performTextInput("4826"); field(1).performTextInput("4862")
        rule.onNodeWithText(i18n(R.string.pin_mismatch)).assertExists()
        save.assertIsNotEnabled()
    }

    @Test fun switchingRemoteHelpOffTakesItsTileAway() {
        toPin()
        rule.onNodeWithText(i18n(R.string.hulp_op_afstand)).assertExists()
        rule.onAllNodes(androidx.compose.ui.test.isToggleable()).onFirst().performScrollTo().tap()
        enterPin("4826")
        waitFor(R.string.de_techniek_is_klaar)
        fun tile() = "remote_support" in runBlocking { app.settingsRepository.settingsFlow.first() }.visibleApps
        eventually { !tile() }
        assertFalse("the tile is still there", tile())
    }

    /** Android may stop the app while the helper is in Android's own settings; Xiaomi does so readily. */
    @Test fun theWizardGoesOnWhereItWasAfterAndroidStoppedTheApp() {
        nothingAllowed()
        val restore = StateRestorationTester(rule)
        wizard(restore = restore)
        press(R.string.ik_ben_de_mantelzorger)
        press(R.string.nu_even_niet); press(R.string.nu_even_niet)
        waitFor(R.string.stap_van, 3, 6)
        restore.emulateSavedInstanceStateRestore()
        waitFor(R.string.stap_van, 3, 6)
    }

    // ---- readable in every language, on a small phone

    /** No text on the screen is cut off or broken inside a word. */
    private fun readable(where: String) {
        rule.waitForIdle()
        val problems = mutableListOf<String>()
        val nodes = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
        for (n in nodes) {
            val r = mutableListOf<TextLayoutResult>()
            n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(r)
            val l = r.firstOrNull() ?: continue
            val text = l.layoutInput.text.text
            if (text.isBlank()) continue
            for (line in 0 until l.lineCount - 1) {
                val end = l.getLineEnd(line)
                if (end in 1 until text.length && text[end - 1].isLetter() && text[end].isLetter()) problems += "\"$text\" breaks inside a word"
            }
            if (l.multiParagraph.height > n.size.height + 1 || l.multiParagraph.didExceedMaxLines) problems += "\"$text\" is cut off"
        }
        if (problems.isNotEmpty()) found += problems.map { "$where: $it" }
    }
    private val found = mutableListOf<String>()

    private fun everyStep(code: String) {
        allAllowed()
        wizard(code)
        fun at(name: String) { readable("$code $name"); if (code in listOf("en", "ru", "de")) shot("wizard-$code-$name") }
        at("role"); press(R.string.ik_ben_de_mantelzorger)
        for (step in 1..6) { waitFor(R.string.stap_van, step, 6); at("permission$step"); press(R.string.volgende_stap) }
        waitFor(R.string.wekker_sos_rechten); at("system"); press(R.string.volgende_2)
        waitFor(R.string.tidy_toggle); at("tidy"); press(R.string.volgende_2)
        waitFor(R.string.standaard_apps); at("apps"); press(R.string.volgende_2)
        waitFor(R.string.setup_extra_title); at("extras"); telegramInstalled(); at("extras-telegram"); press(R.string.volgende_2)
        waitFor(R.string.hoofdcontacten_instellen); at("contacts")
        field(0).performTextInput("Anna"); field(1).performTextInput("0612345678"); addContact(); at("contact-added"); press(R.string.volgende_2)
        waitFor(R.string.valdetectie_2); at("fall"); press(R.string.volgende_2)
        waitFor(R.string.beveiliging_instellen); at("pin"); enterPin("4826")
        waitFor(R.string.de_techniek_is_klaar); at("handover"); press(R.string.start_visuele_instellingen)
        waitFor(R.string.welkom); at("welcome"); press(R.string.beginnen)
        waitFor(R.string.welkom_hoe_groot_wilt_u); at("reading"); press(R.string.dit_is_reusachtig)
        eventually { settings.settings.value.fontSize == 30 }
        assertEquals(30, settings.settings.value.fontSize)
        at("reading-huge"); press(R.string.volgende_2)
        waitFor(R.string.welkom_welke_kleuren_vindt_u); at("colours-huge"); press(R.string.volgende_2)
        rule.waitUntil(10_000) { finished }
        assertEquals(emptyList<String>(), found)
    }

    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInEnglish() = everyStep("en")
    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInDutch() = everyStep("nl")
    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInRussian() = everyStep("ru")
    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInGerman() = everyStep("de")
    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInFrench() = everyStep("fr")
    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInTurkish() = everyStep("tr")
    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInArabic() = everyStep("ar")
    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInItalian() = everyStep("it")
    @Test @Config(qualifiers = "w320dp-h533dp-xhdpi") fun everyStepInSpanish() = everyStep("es")

    /** Setting up again with another theme: the text must stand out from the background on every step. */
    private fun visibleIn(theme: AppTheme) {
        allAllowed()
        wizard()
        settings.updateTheme(theme)
        eventually { settings.settings.value.theme == theme }
        rule.waitForIdle()
        press(R.string.ik_ben_de_gebruiker)
        waitFor(R.string.welkom); assertStandsOut(R.string.welkom); assertStandsOut(R.string.we_gaan_uw_telefoon_samen); shot("wizard-$theme-welcome")
        press(R.string.beginnen); permissionSteps(R.string.volgende_stap); press(R.string.volgende_stap)
        waitFor(R.string.de_telefoon_veilig_maken); assertStandsOut(R.string.de_telefoon_veilig_maken); assertStandsOut(R.string.zodat_u_altijd_de_grote); shot("wizard-$theme-apps")
        press(R.string.het_is_gelukt_ga_verder)
        waitFor(R.string.setup_extra_title); assertStandsOut(R.string.setup_extra_title); assertStandsOut(R.string.setup_display_title); assertStandsOut(R.string.setup_display_desc); shot("wizard-$theme-extras")
        press(R.string.volgende_2)
        waitFor(R.string.welkom_hoe_groot_wilt_u); assertStandsOut(R.string.welkom_hoe_groot_wilt_u); assertStandsOut(R.string.dit_is_grote_tekst); shot("wizard-$theme-reading")
        press(R.string.volgende_2)
        waitFor(R.string.welkom_welke_kleuren_vindt_u); assertStandsOut(R.string.welkom_welke_kleuren_vindt_u); shot("wizard-$theme-colours")
        press(R.string.volgende_2)
        waitFor(R.string.wie_wilt_u_bellen_in); assertStandsOut(R.string.wie_wilt_u_bellen_in); shot("wizard-$theme-emergency")
    }
    @Test fun visibleInTheLightTheme() = visibleIn(AppTheme.LIGHT)
    @Test fun visibleInHighContrast() = visibleIn(AppTheme.HIGH_CONTRAST)

    /** The lightest and the darkest colour where the text is differ enough to read (WCAG: 3 for large text). */
    private fun assertStandsOut(id: Int) {
        val b = rule.onAllNodesWithText(i18n(id), useUnmergedTree = true).onFirst().fetchSemanticsNode().boundsInRoot
        val view = rule.activity.window.decorView
        val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bitmap)) }
        val light = mutableListOf<Double>()
        for (y in b.top.toInt().coerceAtLeast(0) until b.bottom.toInt().coerceAtMost(view.height) step 2)
            for (x in b.left.toInt().coerceAtLeast(0) until b.right.toInt().coerceAtMost(view.width) step 2)
                light += androidx.core.graphics.ColorUtils.calculateLuminance(bitmap.getPixel(x, y))
        val contrast = (light.max() + 0.05) / (light.min() + 0.05)
        assertTrue("\"${i18n(id)}\" has contrast $contrast", contrast >= 3)
    }

    // ---- the very first screens

    @Test @Config(qualifiers = "w320dp-h480dp-xhdpi") fun languageAndPrivacyComeFirst() {
        freshSettings()
        settings = ViewModelProvider(rule.activity)[SettingsViewModel::class.java]
        rule.setContent { SeniorenLauncherTheme { SetupWizardScreen(onFinished = { finished = true }, settingsVm = settings) } }
        rule.waitForIdle()
        for (name in LocaleHelper.SUPPORTED.values) rule.onNodeWithText(name).performScrollTo().assertIsDisplayed()
        shot("wizard-language")
    }

    @Test @Config(qualifiers = "w320dp-h480dp-xhdpi") fun privacyHasToBeAccepted() {
        wizard("ru", accepted = false)
        readable("ru privacy")
        shot("wizard-privacy")
        assertFalse("not yet", shows(R.string.ik_ben_de_mantelzorger))
        press(R.string.privacy_accept)
        waitFor(R.string.ik_ben_de_mantelzorger)
        assertEquals(emptyList<String>(), found)
    }
}
