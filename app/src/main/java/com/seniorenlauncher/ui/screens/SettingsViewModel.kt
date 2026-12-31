package com.seniorenlauncher.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.model.*
import com.seniorenlauncher.util.FallDetection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel : ViewModel() {
    private val repository = LauncherApp.instance.settingsRepository

    /**
     * The saved settings, or null until they have been read once. After a cold start that takes a moment,
     * and the defaults in between say "setup not done": MainActivity waits for this instead of showing them.
     */
    val loadedSettings: StateFlow<AppSettings?> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<AppSettings> = loadedSettings
        .map { it ?: AppSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    fun updateTheme(t: AppTheme) {
        viewModelScope.launch { repository.setTheme(t) }
    }

    fun updateLayout(l: LayoutType) {
        viewModelScope.launch { repository.setLayout(l) }
    }

    fun updateFontSize(s: Int) {
        viewModelScope.launch { repository.setFontSize(s) }
    }

    fun updateLanguage(l: String) {
        viewModelScope.launch { repository.setLanguage(l) }
    }

    fun toggleNightMode() {
        viewModelScope.launch { repository.setNightModeAuto(!settings.value.nightModeAuto) }
    }

    fun toggleFallDetection() {
        viewModelScope.launch { FallDetection.set(LauncherApp.instance, !settings.value.fallDetectionEnabled) }
    }

    fun setFallSeconds(seconds: Int) {
        viewModelScope.launch { repository.setFallSeconds(seconds) }
    }

    fun toggleHomeLocked() {
        viewModelScope.launch { repository.setHomeLocked(!settings.value.homeLocked) }
    }

    fun toggleTalkingClock() {
        viewModelScope.launch { repository.setTalkingClock(!settings.value.talkingClock) }
    }

    /** Off also forgets what was remembered. */
    fun toggleNotificationHistory() {
        viewModelScope.launch {
            val on = !settings.value.notificationHistory
            repository.setNotificationHistory(on)
            if (!on) com.seniorenlauncher.service.NotificationHistory.clear(LauncherApp.instance)
        }
    }

    fun toggleScamProtection() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(scamProtectionEnabled = !it.scamProtectionEnabled) }
        }
    }

    fun toggleBatteryAlert() {
        viewModelScope.launch { repository.setBatteryAlert(!settings.value.batteryAlertEnabled) }
    }

    fun toggleDefaultLauncher() {
        // Handled in UI via intent
    }

    fun toggleChargingReminder() {
        viewModelScope.launch { repository.setChargingReminder(!settings.value.chargingReminderEnabled) }
    }
    
    fun setAppMapping(appId: String, packageName: String) {
        viewModelScope.launch {
            val m = settings.value.appMappings.toMutableMap()
            m[appId] = packageName
            repository.setAppMappings(m)
        }
    }

    fun addAppMappingsBulk(newMappings: Map<String, String>) {
        viewModelScope.launch {
            val m = settings.value.appMappings.toMutableMap()
            m.putAll(newMappings)
            repository.setAppMappings(m)
            
            val s = settings.value.visibleApps.toMutableSet()
            s.addAll(newMappings.keys)
            repository.setVisibleApps(s)
        }
    }

    /** Verplaats een tegel [delta] plaatsen (-1 = eerder, +1 = later) binnen de huidige volgorde. */
    fun moveApp(id: String, delta: Int, current: List<String>) {
        viewModelScope.launch {
            val l = current.toMutableList()
            val i = l.indexOf(id)
            val j = i + delta
            if (i < 0 || j !in l.indices) return@launch
            l.removeAt(i); l.add(j, id)
            repository.setAppOrder(l)
        }
    }

    fun updateVisibleApps(apps: Set<String>) {
        viewModelScope.launch {
            repository.setVisibleApps(apps)
        }
    }

    fun toggleAppVisibility(id: String) {
        viewModelScope.launch {
            val s = settings.value.visibleApps.toMutableSet()
            if (s.contains(id)) s.remove(id) else s.add(id)
            repository.setVisibleApps(s)
        }
    }

    fun lockSettings() {
        viewModelScope.launch { repository.setSettingsLocked(true) }
    }

    fun unlockSettings() {
        viewModelScope.launch { repository.setSettingsLocked(false) }
    }

    fun setPinCode(pin: String) {
        viewModelScope.launch { repository.setPinCode(pin) }
    }

    /** Saves the new PIN and returns once it is stored; then tells the SOS contacts (and their Nanny app). */
    suspend fun savePinCode(pin: String) {
        repository.setPinCode(pin)
        val context = LauncherApp.instance.applicationContext
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try { com.seniorenlauncher.remote.PinChangeNotice.send(context) }
            catch (e: Exception) { android.util.Log.w("SettingsViewModel", "PIN change notice", e) }
        }
    }

    fun toggleTelegramCallsAll() {
        viewModelScope.launch { repository.setTelegramCallsAll(!settings.value.telegramCallsAll) }
    }

    fun toggleTelegramCallsInternational() {
        viewModelScope.launch { repository.setTelegramCallsInternational(!settings.value.telegramCallsInternational) }
    }

    fun toggleTelegramPhotos() {
        viewModelScope.launch { repository.setTelegramPhotos(!settings.value.telegramPhotos) }
    }

    fun toggleTidy() {
        viewModelScope.launch { repository.setTidyOnScreenOff(!settings.value.tidyOnScreenOff) }
    }

    fun setKeepOpenApps(apps: Set<String>) {
        viewModelScope.launch { repository.setKeepOpenApps(apps) }
    }

    fun toggleAutoAnswerStarred() {
        viewModelScope.launch {
            val on = !repository.settingsFlow.first().autoAnswerStarred
            repository.setAutoAnswerStarred(on)
            android.util.Log.i("TgCallManager", "auto-answer: setting switched ${if (on) "on" else "off"}")
        }
    }

    fun toggleSosBar() {
        viewModelScope.launch { repository.setSosBarVisible(!settings.value.sosBarVisible) }
    }

    fun toggleRestartSetupOnReboot() {
        viewModelScope.launch { repository.setRestartSetupOnReboot(!settings.value.restartSetupOnReboot) }
    }

    fun completeSetup() {
        viewModelScope.launch { repository.setHasCompletedSetup(true) }
    }

    fun acceptPrivacy() {
        viewModelScope.launch { repository.setPrivacyAccepted(true) }
    }

    suspend fun checkPin(pin: String): com.seniorenlauncher.data.repository.SettingsRepository.PinCheck = repository.checkPin(pin)

    fun setUserPhoneNumber(number: String?) {
        viewModelScope.launch { repository.setUserPhoneNumber(number) }
    }
}
