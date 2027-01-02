package com.seniorenlauncher.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.ALL_APPS
import com.seniorenlauncher.data.model.AppInfo
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.i18n
import java.text.Normalizer
import java.util.Locale

/** The groups of the Settings screen, in their order. [title] 0: "Telegram", the same in every language. */
enum class SettingsSection(private val title: Int, val icon: ImageVector) {
    SCREEN(R.string.scherm_stijl, Icons.Default.Palette),
    APPS(R.string.apps_taal, Icons.Default.Language),
    SAFETY(R.string.veiligheid_noodhulp, Icons.Default.Security),
    CALLS(R.string.calls_title, Icons.Default.Call),
    TELEGRAM(0, Icons.Default.Image),
    TIDY(R.string.tidy_title, Icons.Default.CleaningServices),
    SYSTEM(R.string.systeem_beheer, Icons.Default.Build),
    ABOUT(R.string.over_privacy, Icons.Default.Info),
    SUPPORT(R.string.waardering, Icons.Default.Favorite);

    fun title() = if (title == 0) "Telegram" else i18n(title)
}

/**
 * Every setting, in the order of the screen. It is found by its [label], its [hint], its group and [words]: what
 * people call it themselves ("font" for the text size). The Settings screen shows each of them in a `when`, so a new
 * one can't be left out there.
 */
enum class Setting(val section: SettingsSection, val label: Int, val words: Int, val hint: Int = 0) {
    THEME(SettingsSection.SCREEN, R.string.kleurthema, R.string.find_theme),
    LAYOUT(SettingsSection.SCREEN, R.string.knoppen_indeling, R.string.find_layout),
    TEXT_SIZE(SettingsSection.SCREEN, R.string.tekstgrootte, R.string.find_text),
    NIGHT_MODE(SettingsSection.SCREEN, R.string.automatische_nachtmodus, R.string.find_night),
    TALKING_CLOCK(SettingsSection.SCREEN, R.string.clock_talks, R.string.find_clock, R.string.clock_talks_hint),

    LANGUAGE(SettingsSection.APPS, R.string.taal, R.string.find_language),
    HOME_LOCK(SettingsSection.APPS, R.string.home_lock, R.string.find_home_lock, R.string.home_lock_hint),
    ARRANGE_HOME(SettingsSection.APPS, R.string.home_arrange, R.string.find_arrange),
    VISIBLE_APPS(SettingsSection.APPS, R.string.zichtbare_apps, R.string.find_apps),

    MEDICAL(SettingsSection.SAFETY, R.string.medische_noodinfo_bewerken, R.string.find_medical),
    SOS_CONTACTS(SettingsSection.SAFETY, R.string.sos_contacten_instellen, R.string.find_sos),
    SOS_BAR(SettingsSection.SAFETY, R.string.set_sos_bar, R.string.find_sos_bar, R.string.set_sos_bar_hint),
    ANTI_SCAM(SettingsSection.SAFETY, R.string.anti_scam_filter, R.string.find_scam),
    FALL_DETECTION(SettingsSection.SAFETY, R.string.valdetectie, R.string.find_fall, R.string.fall_seconds),
    BATTERY_SMS(SettingsSection.SAFETY, R.string.batterij_sms_15, R.string.find_battery),
    CHARGING(SettingsSection.SAFETY, R.string.oplaadherinnering_22_00, R.string.find_charging),

    /** Only on a Xiaomi phone where something is still off. */
    XIAOMI(SettingsSection.CALLS, R.string.miui_title, R.string.find_xiaomi, R.string.miui_popups),
    TELEGRAM_ALL(SettingsSection.CALLS, R.string.calls_telegram_all, R.string.find_tg_all),
    TELEGRAM_ABROAD(SettingsSection.CALLS, R.string.calls_telegram_international, R.string.find_tg_abroad, R.string.calls_telegram_hint),
    AUTO_ANSWER(SettingsSection.CALLS, R.string.set_auto_answer, R.string.find_auto_answer, R.string.set_auto_answer_hint),
    RING_VOLUME(SettingsSection.CALLS, R.string.set_volume_guard, R.string.find_volume, R.string.set_volume_guard_hint),

    TELEGRAM_PHOTOS(SettingsSection.TELEGRAM, R.string.set_tg_photos, R.string.find_photos, R.string.set_tg_photos_hint),

    TIDY(SettingsSection.TIDY, R.string.tidy_toggle, R.string.find_tidy, R.string.tidy_hint),

    REMOTE_SUPPORT(SettingsSection.SYSTEM, R.string.hulp_op_afstand_web, R.string.find_remote),
    ADVANCED(SettingsSection.SYSTEM, R.string.geavanceerde_instellingen, R.string.find_advanced),
    CHANGE_PIN(SettingsSection.SYSTEM, R.string.pin_change, R.string.find_pin),
    SETTINGS_FILE(SettingsSection.SYSTEM, R.string.file_save, R.string.find_file, R.string.file_load),
    HISTORY(SettingsSection.SYSTEM, R.string.history_setting, R.string.find_history, R.string.history_hint),
    NANNIES(SettingsSection.SYSTEM, R.string.nanny_links, R.string.find_nanny),
    RESTART_SETUP(SettingsSection.SYSTEM, R.string.restart_setup_on_reboot, R.string.find_setup, R.string.restart_setup_on_reboot_hint),
    LOCK(SettingsSection.SYSTEM, R.string.menu_vergrendelen, R.string.find_lock),

    UPDATE(SettingsSection.ABOUT, R.string.controleer_op_updates, R.string.find_update),
    PRIVACY(SettingsSection.ABOUT, R.string.privacy_avg_details, R.string.find_privacy),

    SUPPORT(SettingsSection.SUPPORT, R.string.steun_het_project, R.string.find_support);
}

/** Finding a setting by any word of it, whatever its capitals and accents. */
object SettingsSearch {
    /** "Réglage" and "reglage" are one word, and so are the forms of one Arabic letter. */
    internal fun plain(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD).replace(MARKS, "")
        .lowercase(Locale.ROOT).replace(MARKS, "").replace("ß", "ss").replace('ı', 'i').replace('ى', 'ي').replace('ة', 'ه')

    private val MARKS = Regex("\\p{Mn}+")

    private fun fits(query: String, vararg texts: String): Boolean {
        val all = plain(texts.joinToString(" "))
        return plain(query).split(' ', ',').all { it in all }
    }

    fun matches(setting: Setting, query: String): Boolean =
        fits(query, *own(setting)) || setting == Setting.VISIBLE_APPS && apps(query).isNotEmpty()

    private fun own(s: Setting) = arrayOf(
        i18n(s.label), s.section.title(), i18n(s.words), if (s.hint == 0) "" else i18n(s.hint),
        // So that somebody who can't read the phone's language finds their own.
        if (s == Setting.LANGUAGE) LocaleHelper.SUPPORTED.values.joinToString(" ") else ""
    )

    /** The switches under "Visible apps" that [query] is about: all of them, or the apps with that name. */
    fun apps(query: String): List<AppInfo> {
        val all = ALL_APPS.filter { it.id != "settings" && it.id != "all_apps" }
        return if (fits(query, *own(Setting.VISIBLE_APPS))) all else all.filter { fits(query, it.name) }
    }
}
