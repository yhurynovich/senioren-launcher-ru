package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.FittedWord
import com.seniorenlauncher.ui.components.orTight
import com.seniorenlauncher.ui.components.isTight
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import androidx.compose.ui.tooling.preview.Preview
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import com.seniorenlauncher.data.model.*
import com.seniorenlauncher.ui.components.ScreenHeader
import com.seniorenlauncher.util.UpdateManager
import kotlinx.coroutines.launch
import com.seniorenlauncher.data.repository.SettingsRepository

@Composable
fun SettingsScreen(vm: SettingsViewModel, onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val loaded by vm.loadedSettings.collectAsState()
    val volumeGuard by com.seniorenlauncher.util.VolumeGuard.state.collectAsState()
    val homeContext = LocalContext.current
    val appContext = homeContext.applicationContext
    val goHome = com.seniorenlauncher.ui.components.LocalGoHome.current ?: onBack
    SettingsScreenContent(
        settings = settings,
        volumeGuard = volumeGuard,
        onToggleVolumeGuard = { com.seniorenlauncher.util.VolumeGuard.setOn(appContext, !volumeGuard.on) },
        onNavigate = onNavigate,
        onBack = onBack,
        onVerifyPin = { vm.checkPin(it) },
        onUnlockSettings = { vm.unlockSettings() },
        onUpdateTheme = { vm.updateTheme(it) },
        onUpdateLayout = { vm.updateLayout(it) },
        onUpdateFontSize = { vm.updateFontSize(it) },
        onToggleNightMode = { vm.toggleNightMode() },
        onUpdateLanguage = { vm.updateLanguage(it) },
        onToggleAppVisibility = { vm.toggleAppVisibility(it) },
        onToggleScamProtection = { vm.toggleScamProtection() },
        onToggleFallDetection = { vm.toggleFallDetection() },
        onToggleBatteryAlert = { vm.toggleBatteryAlert() },
        onToggleChargingReminder = { vm.toggleChargingReminder() },
        onLockSettings = { vm.lockSettings() },
        onToggleTelegramCallsAll = { vm.toggleTelegramCallsAll() },
        onToggleTelegramCallsInternational = { vm.toggleTelegramCallsInternational() },
        onToggleRestartSetupOnReboot = { vm.toggleRestartSetupOnReboot() },
        onToggleTelegramPhotos = { vm.toggleTelegramPhotos() },
        onToggleAutoAnswerStarred = { vm.toggleAutoAnswerStarred() },
        onToggleTidy = { vm.toggleTidy() },
        onSetKeepOpenApps = { vm.setKeepOpenApps(it) },
        onToggleSosBar = { vm.toggleSosBar() },
        onSetFallSeconds = { vm.setFallSeconds(it) },
        onToggleHomeLock = { vm.toggleHomeLocked() },
        onArrangeHome = {
            com.seniorenlauncher.util.HomeEdit.start()
            Toast.makeText(homeContext, i18n(R.string.home_arrange_hint), Toast.LENGTH_LONG).show()
            goHome()
        },
        onToggleTalkingClock = { vm.toggleTalkingClock() },
        onToggleHistory = { vm.toggleNotificationHistory() },
        onSetPin = { vm.savePinCode(it) },
        loaded = loaded != null
    )
}

@Composable
fun SettingsScreenContent(
    settings: AppSettings,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    onVerifyPin: suspend (String) -> SettingsRepository.PinCheck,
    onUnlockSettings: () -> Unit,
    onUpdateTheme: (AppTheme) -> Unit,
    onUpdateLayout: (LayoutType) -> Unit,
    onUpdateFontSize: (Int) -> Unit,
    onToggleNightMode: () -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onToggleAppVisibility: (String) -> Unit,
    onToggleScamProtection: () -> Unit,
    onToggleFallDetection: () -> Unit,
    onToggleBatteryAlert: () -> Unit,
    onToggleChargingReminder: () -> Unit,
    onLockSettings: () -> Unit,
    onToggleTelegramCallsAll: () -> Unit = {},
    onToggleTelegramCallsInternational: () -> Unit = {},
    onToggleRestartSetupOnReboot: () -> Unit = {},
    onToggleTelegramPhotos: () -> Unit = {},
    onToggleAutoAnswerStarred: () -> Unit = {},
    onToggleTidy: () -> Unit = {},
    onSetKeepOpenApps: (Set<String>) -> Unit = {},
    onToggleSosBar: () -> Unit = {},
    onSetFallSeconds: (Int) -> Unit = {},
    onToggleHomeLock: () -> Unit = {},
    onArrangeHome: () -> Unit = {},
    onToggleTalkingClock: () -> Unit = {},
    onToggleHistory: () -> Unit = {},
    onSetPin: suspend (String) -> Unit = {},
    /** "Keep the ring volume" is kept by VolumeGuard, not in AppSettings: its receiver needs it at once. */
    volumeGuard: com.seniorenlauncher.util.VolumeGuard.State = com.seniorenlauncher.util.VolumeGuard.State(),
    onToggleVolumeGuard: () -> Unit = {},
    /** False for the moment before the settings are read from storage: whether there is a PIN isn't known yet. */
    loaded: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    
    var showPinScreen by remember { mutableStateOf(false) }
    var enteredPin by remember { mutableStateOf("") }
    var pinMessage by remember { mutableStateOf<String?>(null) }
    var pinChange by remember { mutableStateOf<PinChange?>(null) }
    var pinChangedDone by remember { mutableStateOf(false) }

    // Too many wrong PINs: the keypad shows the seconds left and clears the message when the wait is over.
    var lockedUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lockedUntil) {
        while (true) {
            now = System.currentTimeMillis()
            if (now >= lockedUntil) break
            delay(1000)
        }
    }
    val lockSeconds = ((lockedUntil - now + 999) / 1000).toInt()
    val lockMessage = if (lockSeconds > 0) i18n(R.string.pin_locked_wait, lockSeconds) else null

    /** Checks a typed PIN; [onOk] runs when it is right, otherwise the keypad says why not. */
    fun verifyTyped(typed: String, onOk: () -> Unit) {
        scope.launch {
            when (val r = onVerifyPin(typed)) {
                SettingsRepository.PinCheck.Ok -> { pinMessage = null; onOk() }
                SettingsRepository.PinCheck.Wrong -> pinMessage = i18n(R.string.rc_pin_wrong)
                is SettingsRepository.PinCheck.Locked -> {
                    pinMessage = null
                    lockedUntil = System.currentTimeMillis() + r.seconds * 1000L
                }
            }
            enteredPin = ""
        }
    }

    /** One key of the PIN keypad; [onComplete] gets the 4 digits. */
    fun pinKey(key: String, onComplete: (String) -> Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (key == "⌫") {
            if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
        } else if (enteredPin.length < 4) {
            if (enteredPin.isEmpty()) pinMessage = null
            enteredPin += key
            if (enteredPin.length == 4) onComplete(enteredPin)
        }
    }

    // Update status
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<String?>(null) }

    if (settings.settingsLocked && !showPinScreen) {
        LockedSettingsScreen(
            onBack = onBack,
            onUnlockClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showPinScreen = true
            }
        )
        return
    }

    if (showPinScreen) {
        val cancelUnlock = {
            showPinScreen = false
            enteredPin = ""
            pinMessage = null
        }
        BackHandler { cancelUnlock() }
        PinEntryScreen(
            pin = enteredPin,
            message = lockMessage ?: pinMessage,
            onPinChange = { key ->
                pinKey(key) { typed ->
                    verifyTyped(typed) {
                        onUnlockSettings()
                        showPinScreen = false
                    }
                }
            },
            onCancel = cancelUnlock
        )
        return
    }

    // The factory PIN is no secret: whoever gets in with it, here or from Home, first chooses their own.
    val firstPin = loaded && !settings.pinIsSet && !pinChangedDone
    val change = pinChange ?: if (firstPin) PinChange.start().currentAccepted(SettingsRepository.DEFAULT_PIN) else null
    if (change != null) {
        val cancelChange = {
            pinChange = null
            enteredPin = ""
            pinMessage = null
            if (firstPin) onBack()
        }
        // Back goes one step back: from "repeat" to "new PIN", otherwise out of the PIN change.
        BackHandler {
            if (change.step == PinChange.Step.CONFIRM) {
                pinChange = change.back()
                enteredPin = ""
            } else cancelChange()
        }
        PinEntryScreen(
            title = i18n(when (change.step) {
                PinChange.Step.CURRENT -> R.string.pin_current
                PinChange.Step.CONFIRM -> R.string.pin_repeat
                else -> R.string.pin_new
            }),
            pin = enteredPin,
            message = lockMessage ?: pinMessage ?: when (change.problem) {
                PinChange.Problem.MISMATCH -> i18n(R.string.pin_mismatch)
                PinChange.Problem.WEAK -> i18n(R.string.pin_weak)
                PinChange.Problem.SAME_AS_CURRENT -> i18n(R.string.pin_same)
                null -> null
            },
            hint = if (firstPin) i18n(R.string.pin_choose_own) else null,
            onPinChange = { key ->
                pinKey(key) { typed ->
                    if (change.step == PinChange.Step.CURRENT) {
                        verifyTyped(typed) { pinChange = change.currentAccepted(typed) }
                    } else {
                        val next = change.entered(typed)
                        enteredPin = ""
                        if (next.step == PinChange.Step.DONE) {
                            scope.launch {
                                onSetPin(next.newPin)
                                pinChangedDone = true
                                pinChange = null
                            }
                        } else pinChange = next
                    }
                }
            },
            onCancel = cancelChange
        )
        return
    }

    if (pinChangedDone) {
        AlertDialog(
            onDismissRequest = { pinChangedDone = false },
            title = { Text(i18n(R.string.rc_pin_changed), fontWeight = FontWeight.Black) },
            text = { Text(i18n(R.string.pin_changed_nanny), fontSize = 18.sp) },
            confirmButton = {
                Button(onClick = { pinChangedDone = false }) { Text(i18n(R.string.begrepen), fontWeight = FontWeight.Bold) }
            }
        )
    }

    // The whole page at once froze the phone for a third of a second after the PIN: the first group now, the rest
    // one per frame. Saveable: back from SOS contacts everything is there, and so is the place on the page.
    var groups by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(1) }
    LaunchedEffect(Unit) { while (groups < SettingsSection.entries.size) { withFrameNanos { }; groups++ } }

    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val miui = rememberMiuiState()

    // Every setting; the compiler complains when one is missing.
    val row: @Composable (Setting) -> Unit = { setting ->
        when (setting) {
            Setting.THEME -> {
                Text(i18n(R.string.kleurthema), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTheme.entries.forEach { t ->
                        val selected = settings.theme == t
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (selected) Color(0xFF60A5FA).copy(alpha = 0.2f) else Color(0xFF1E293B),
                                    RoundedCornerShape(20.dp)
                                )
                                .border(
                                    1.dp, 
                                    if (selected) Color(0xFF60A5FA) else Color.White.copy(alpha = 0.1f),
                                    RoundedCornerShape(20.dp)
                                )
                                .clickable { 
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onUpdateTheme(t) 
                                }
                                .padding(horizontal = 4.dp, vertical = 12.dp), // narrow sides: room for long words ("Классическая")
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(Modifier.size(24.dp).background(if (t == AppTheme.LIGHT) Color.Black else Color.White, CircleShape))
                            com.seniorenlauncher.ui.components.FittedWord(
                                when(t){ 
                                    AppTheme.CLASSIC -> i18n(R.string.klassiek)
                                    AppTheme.HIGH_CONTRAST -> i18n(R.string.contrast)
                                    AppTheme.LIGHT -> i18n(R.string.licht) 
                                },
                                maxSize = 14f,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Setting.LAYOUT -> {
                Text(i18n(R.string.knoppen_indeling), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(LayoutType.GRID_2x3 to i18n(R.string.groot), LayoutType.GRID_3x4 to i18n(R.string.compact), LayoutType.GRID_1x1 to i18n(R.string.enorm)).forEach { (type, label) ->
                        val selected = settings.layout == type
                        Button(
                            onClick = { 
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onUpdateLayout(type) 
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                            contentPadding = PaddingValues(4.dp) // longer words ("Compacto") stay whole
                        ) {
                            com.seniorenlauncher.ui.components.FittedWord(label, maxSize = 14f, color = LocalContentColor.current, weight = FontWeight.Medium)
                        }
                    }
                }
            }
            Setting.TEXT_SIZE -> {
                Text(i18n(R.string.tekstgrootte), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("A", fontSize = 16.sp)
                    val screen = androidx.compose.ui.platform.LocalConfiguration.current
                    val largest = com.seniorenlauncher.ui.theme.TextSizeScale.largest(screen.screenWidthDp, screen.screenHeightDp).toFloat()
                    Slider(
                        value = settings.fontSize.toFloat().coerceAtMost(largest), 
                        onValueChange = { onUpdateFontSize(it.toInt()) }, 
                        valueRange = 16f..largest, 
                        modifier = Modifier.weight(1f)
                    )
                    Text("A", fontSize = 32.sp, fontWeight = FontWeight.Bold)
                }
            }
            Setting.NIGHT_MODE -> {
                SettToggle(i18n(R.string.automatische_nachtmodus), settings.nightModeAuto) { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleNightMode() 
                }
            }
            Setting.TALKING_CLOCK -> {
                SettToggle(i18n(R.string.clock_talks), settings.talkingClock) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleTalkingClock()
                }
                SettHint(i18n(R.string.clock_talks_hint))
            }
            Setting.LANGUAGE -> {
                Text(i18n(R.string.taal), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                val perRow = if (isTight()) 2 else 3
                // The same languages as in the setup, in rows of three so the buttons stay readable on small screens.
                com.seniorenlauncher.util.LocaleHelper.SUPPORTED.toList().chunked(perRow).forEach { rowLanguages ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowLanguages.forEach { (code, name) ->
                        val selected = settings.language == code
                        Button(
                            onClick = { 
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                com.seniorenlauncher.util.LocaleHelper.save(context, code)
                                com.seniorenlauncher.util.Str.refresh(context)
                                onUpdateLanguage(code)
                                (context as? android.app.Activity)?.recreate()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            FittedWord(name, 14f, LocalContentColor.current)
                        }
                    }
                    repeat(perRow - rowLanguages.size) { Spacer(Modifier.weight(1f)) }
                }
                }
            }
            Setting.HOME_LOCK -> {
                SettToggle(i18n(R.string.home_lock), settings.homeLocked) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleHomeLock()
                }
                SettHint(i18n(R.string.home_lock_hint))
            }
            Setting.ARRANGE_HOME -> {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onArrangeHome()
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp).heightIn(min = 64.dp),
                    shape = RoundedCornerShape(32.dp),
                    contentPadding = PaddingValues(12.dp)
                ) { com.seniorenlauncher.ui.components.WholeWordsText(i18n(R.string.home_arrange), 18f, LocalContentColor.current, weight = FontWeight.Black) }
            }
            Setting.VISIBLE_APPS -> {
                Text(i18n(R.string.zichtbare_apps), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                SettingsSearch.apps(query).forEach { app ->
                    SettToggle("${app.emoji} ${app.name}", app.id in settings.visibleApps) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (app.id == SOS_TILE_ID && !settings.sosBarVisible && app.id in settings.visibleApps) {
                            Toast.makeText(context, i18n(R.string.set_sos_tile_kept), Toast.LENGTH_LONG).show()
                        } else onToggleAppVisibility(app.id)
                    }
                }
            }
            Setting.MEDICAL -> {
                SettRow(i18n(R.string.medische_noodinfo_bewerken)) { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigate("emergency") 
                }
            }
            Setting.SOS_CONTACTS -> {
                SettRow(i18n(R.string.sos_contacten_instellen)) { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigate("sos_settings")
                }
            }
            Setting.SOS_BAR -> {
                SettToggle(i18n(R.string.set_sos_bar), settings.sosBarVisible) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleSosBar()
                }
                WholeWordsText(i18n(R.string.set_sos_bar_hint), 14f, MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Setting.ANTI_SCAM -> {
                SettToggle(i18n(R.string.anti_scam_filter), settings.scamProtectionEnabled) { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleScamProtection() 
                }
            }
            Setting.FALL_DETECTION -> {
                SettToggle(i18n(R.string.valdetectie), settings.fallDetectionEnabled) { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleFallDetection() 
                }
                if (settings.fallDetectionEnabled) {
                    Text(i18n(R.string.fall_seconds), fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 120).forEach { seconds ->
                            Button(
                                onClick = { onSetFallSeconds(seconds) },
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = RoundedCornerShape(20.dp),
                                colors = if (settings.fallSeconds == seconds) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                                contentPadding = PaddingValues(4.dp)
                            ) { com.seniorenlauncher.ui.components.FittedWord(i18n(R.string.fall_seconds_value, seconds), 16f, LocalContentColor.current) }
                        }
                    }
                }
            }
            Setting.BATTERY_SMS -> {
                SettToggle(i18n(R.string.batterij_sms_15), settings.batteryAlertEnabled) { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleBatteryAlert() 
                }
            }
            Setting.CHARGING -> {
                SettToggle(i18n(R.string.oplaadherinnering_22_00), settings.chargingReminderEnabled) { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleChargingReminder() 
                }
            }
            Setting.XIAOMI -> {
                MiuiPermissionRows(miui, isSenior = false, onlyMissing = true)
            }
            Setting.TELEGRAM_ALL -> {
                SettToggle(i18n(R.string.calls_telegram_all), settings.telegramCallsAll) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleTelegramCallsAll()
                }
            }
            Setting.TELEGRAM_ABROAD -> {
                SettToggle(i18n(R.string.calls_telegram_international), settings.telegramCallsAll || settings.telegramCallsInternational) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (!settings.telegramCallsAll) onToggleTelegramCallsInternational()
                }
                WholeWordsText(i18n(R.string.calls_telegram_hint), 14f, MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Setting.AUTO_ANSWER -> {
                SettToggle(i18n(R.string.set_auto_answer), settings.autoAnswerStarred) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleAutoAnswerStarred()
                }
                WholeWordsText(i18n(R.string.set_auto_answer_hint), 14f, MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Setting.RING_VOLUME -> {
                SettToggle(i18n(R.string.set_volume_guard), volumeGuard.on) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleVolumeGuard()
                }
                WholeWordsText(if (volumeGuard.on) i18n(R.string.set_volume_guard_hint_on, volumeGuard.level, volumeGuard.max)
                    else i18n(R.string.set_volume_guard_hint), 14f, MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Setting.TELEGRAM_PHOTOS -> {
                SettToggle(i18n(R.string.set_tg_photos), settings.telegramPhotos) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleTelegramPhotos()
                }
                WholeWordsText(i18n(R.string.set_tg_photos_hint), 14f, MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Setting.TIDY -> {
                TidySettingsContent(
                    settings = settings,
                    onToggleTidy = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onToggleTidy() },
                    onSetKeepOpenApps = onSetKeepOpenApps
                )
            }
            Setting.REMOTE_SUPPORT -> {
                SettRow(i18n(R.string.hulp_op_afstand_web)) { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigate("remote_support") 
                }
            }
            Setting.ADVANCED -> {
                SettRow(i18n(R.string.geavanceerde_instellingen)) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigate("advanced")
                }
            }
            Setting.CHANGE_PIN -> {
                SettRow(i18n(R.string.pin_change)) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pinChange = PinChange.start()
                }
            }
            Setting.SETTINGS_FILE -> {
                SettingsFileRows()
            }
            Setting.HISTORY -> {
                SettToggle(i18n(R.string.history_setting), settings.notificationHistory) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleHistory()
                }
                SettHint(i18n(R.string.history_hint))
            }
            Setting.NANNIES -> {
                ConnectedNannies()
            }
            Setting.RESTART_SETUP -> {
                SettToggle(i18n(R.string.restart_setup_on_reboot), settings.restartSetupOnReboot) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleRestartSetupOnReboot()
                }
                WholeWordsText(i18n(R.string.restart_setup_on_reboot_hint), 14f, if (settings.restartSetupOnReboot) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Setting.LOCK -> {
                Button(
                    onClick = { 
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLockSettings() 
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp.orTight(60.dp)),
                    contentPadding = PaddingValues(horizontal = 16.dp.orTight(8.dp), vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(40.dp)
                ) {
                    Icon(Icons.Default.Lock, null)
                    Spacer(Modifier.width(12.dp))
                    WholeWordsText(i18n(R.string.menu_vergrendelen), 18f, modifier = Modifier.weight(1f, fill = false), weight = FontWeight.Black, textAlign = TextAlign.Center)
                }
            }
            Setting.UPDATE -> {
                WholeWordsText(i18n(R.string.app_name) + " " + com.seniorenlauncher.BuildConfig.VERSION_NAME, 20f, weight = FontWeight.Black)
                Text(
                    i18n(R.string.versie, "${com.seniorenlauncher.BuildConfig.VERSION_NAME} (${com.seniorenlauncher.BuildConfig.VERSION_CODE})"),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                // Version and "check for updates" (straight from the GitHub releases)
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                isCheckingUpdate = true
                                val updateManager = UpdateManager(context)
                                val release = updateManager.checkForUpdates()
                                if (release != null) {
                                    // Downloads (spinner keeps turning), then Android installs it and restarts the launcher.
                                    updateResult = i18n(R.string.nieuwe_versie_gevonden)
                                    if (!updateManager.downloadAndInstall(release)) updateResult = i18n(R.string.upd_failed)
                                } else {
                                    updateResult = i18n(R.string.u_heeft_de_nieuwste_versie)
                                }
                                isCheckingUpdate = false
                            }
                        },
                        enabled = !isCheckingUpdate,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp.orTight(60.dp)),
                        contentPadding = PaddingValues(horizontal = 16.dp.orTight(8.dp), vertical = 4.dp),
                        shape = RoundedCornerShape(40.dp)
                    ) {
                        if (isCheckingUpdate) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White)
                        else Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SystemUpdate, null)
                            Spacer(Modifier.width(12.dp))
                            WholeWordsText(i18n(R.string.controleer_op_updates), 18f, modifier = Modifier.weight(1f, fill = false), weight = FontWeight.Black, textAlign = TextAlign.Center)
                        }
                    }
                    updateResult?.let { Text(it, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp)) }
                }
            }
            Setting.PRIVACY -> {
                WholeWordsText(i18n(R.string.senioren_launcher_is_een_open), 16f, MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                SettRow(i18n(R.string.privacy_avg_details)) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigate("privacy")
                }
            }
            Setting.SUPPORT -> {
                WholeWordsText(i18n(R.string.dit_is_een_open_source), 16f, MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.paypal.com/ncp/payment/U42MC9YY623QA"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp.orTight(60.dp)),
                    contentPadding = PaddingValues(horizontal = 16.dp.orTight(8.dp), vertical = 4.dp),
                    shape = RoundedCornerShape(40.dp),
                    colors = ButtonDefaults.filledTonalButtonColors()
                ) {
                    Icon(Icons.Default.VolunteerActivism, null) // VolunteerActivism acts as a nice "heart in hand" icon
                    Spacer(Modifier.width(12.dp))
                    WholeWordsText(i18n(R.string.steun_het_project), 16f, modifier = Modifier.weight(1f, fill = false), weight = FontWeight.Black, textAlign = TextAlign.Center)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0F172A)).padding(horizontal = 16.dp.orTight(8.dp), vertical = 8.dp)) {
        ScreenHeader(title = i18n(R.string.beheer_instellingen), onBack = onBack)
        
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()), 
            verticalArrangement = Arrangement.spacedBy(20.dp.orTight(12.dp))
        ) {
            SearchField(query) { query = it }
            val searching = query.isNotBlank()
            val shown = Setting.entries.filter { (it != Setting.XIAOMI || !miui.ok) && (!searching || SettingsSearch.matches(it, query)) }
            SettingsSection.entries.forEachIndexed { i, section ->
                val rows = shown.filter { it.section == section }
                if (rows.isNotEmpty() && (searching || i < groups)) SettingsGroup(section.title(), section.icon) {
                    rows.forEachIndexed { n, setting ->
                        if (n > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
                        // Its own state (an open dialog) stays with a row while others come and go around it.
                        key(setting) { row(setting) }
                    }
                }
            }
            if (searching && shown.isEmpty()) {
                WholeWordsText(i18n(R.string.find_nothing, query.trim()), 20f, Color.White, Modifier.fillMaxWidth().padding(16.dp), FontWeight.Bold, TextAlign.Center)
                Button(onClick = { query = "" }, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp), shape = RoundedCornerShape(32.dp)) {
                    WholeWordsText(i18n(R.string.find_show_all), 18f, LocalContentColor.current, weight = FontWeight.Black, textAlign = TextAlign.Center)
                }
            }

            Spacer(Modifier.height(60.dp))
        }
    }
}

/** "Find a setting", on top of the page. */
@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) = OutlinedTextField(
    value = query,
    onValueChange = onChange,
    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
    placeholder = { FittedWord(i18n(R.string.find_hint), 18f, Color.White.copy(alpha = 0.7f), weight = FontWeight.Medium) },
    leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
    trailingIcon = if (query.isEmpty()) null else ({
        IconButton(onClick = { onChange("") }, modifier = Modifier.size(56.dp)) { Icon(Icons.Default.Close, i18n(R.string.find_clear), tint = Color.White) }
    }),
    textStyle = LocalTextStyle.current.copy(fontSize = 20.sp),
    singleLine = true,
    shape = RoundedCornerShape(32.dp),
    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
)

@Composable
fun SettingsGroup(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(), 
        shape = RoundedCornerShape(40.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Column(Modifier.padding(20.dp.orTight(12.dp))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp.orTight(8.dp)))
                WholeWordsText(title, 20f, MaterialTheme.colorScheme.primary, Modifier.weight(1f), FontWeight.Black)
            }
            Spacer(Modifier.height(20.dp.orTight(12.dp)))
            content()
        }
    }
}

/** The caregivers' Nanny apps that send encrypted commands, with the code to compare and a button to end it. */
@Composable
private fun ConnectedNannies() {
    val context = LocalContext.current
    var connections by remember { mutableStateOf(com.seniorenlauncher.remote.SecureChannel.connections(context)) }
    var asking by remember { mutableStateOf<String?>(null) }
    Text(i18n(R.string.nanny_links), fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(top = 8.dp))
    Text(
        i18n(if (connections.isEmpty()) R.string.nanny_links_none else R.string.nanny_links_hint),
        fontSize = 14.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp)
    )
    connections.forEach { c ->
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text("🔒 " + c.number, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(i18n(R.string.nanny_link_code, c.code), fontSize = 16.sp, lineHeight = 22.sp)
            OutlinedButton(onClick = { asking = c.id }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 56.dp)) {
                Text(i18n(R.string.nanny_link_remove), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    asking?.let { id ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(i18n(R.string.nanny_link_remove), fontWeight = FontWeight.Black) },
            text = { Text(i18n(R.string.nanny_link_remove_text), fontSize = 18.sp) },
            confirmButton = {
                Button(onClick = {
                    com.seniorenlauncher.remote.SecureChannel.remove(context, id)
                    connections = com.seniorenlauncher.remote.SecureChannel.connections(context)
                    asking = null
                }) { Text(i18n(R.string.nanny_link_remove), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(i18n(R.string.annuleren)) } }
        )
    }
}

@Composable
fun SettToggle(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onToggle() }.padding(vertical = 12.dp), 
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        WholeWordsText(label, 18f, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f), FontWeight.Medium)
        // Drawn 1.2 times larger, over the edges of its own place: hence the room on both sides.
        val tight = isTight()
        Spacer(Modifier.width(if (tight) 8.dp else 14.dp))
        Switch(checked = checked, onCheckedChange = { onToggle() }, modifier = Modifier.padding(end = if (tight) 0.dp else 6.dp), scale = if (tight) 1f else 1.2f)
    }
}

/** One line of explanation under a setting. */
@Composable
private fun SettHint(text: String) = WholeWordsText(text, 14f, MaterialTheme.colorScheme.onSurfaceVariant)

/** A row that opens something. With [enabled] = false it is greyed out and ignores taps. */
@Composable
fun SettRow(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onClick() }.padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        WholeWordsText(label, 18f, if (enabled) Color.White else Color.White.copy(alpha = 0.38f), Modifier.weight(1f, fill = false), FontWeight.Black)
        Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = if (enabled) 0.3f else 0.12f), modifier = Modifier.size(28.dp))
    }
}

@Composable
fun LockedSettingsScreen(onBack: () -> Unit, onUnlockClick: () -> Unit) {
    // Box + scrolling Column: centred when it fits, scrollable on small screens / large text
    // (otherwise the bottom buttons fall off the screen and cannot be reached).
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0F172A)),
        contentAlignment = Alignment.Center
    ) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Lock, null, modifier = Modifier.size(120.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(32.dp))
        com.seniorenlauncher.ui.components.FittedTitle(i18n(R.string.instellingen_vergrendeld), textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Text(
            i18n(R.string.dit_menu_is_beveiligd_om), 
            fontSize = 20.sp, 
            textAlign = TextAlign.Center,
            color = Color.White.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(48.dp))
        Button(
            onClick = onUnlockClick,
            shape = RoundedCornerShape(40.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp)
        ) {
            Text(i18n(R.string.pincode_invoeren), fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        }
        TextButton(onClick = onBack, modifier = Modifier.padding(top = 24.dp)) {
            Text(i18n(R.string.terug_naar_start), fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, color = Color.White.copy(alpha = 0.7f))
        }
    }
    }
}

@Composable
fun PinEntryScreen(
    pin: String,
    onPinChange: (String) -> Unit,
    onCancel: () -> Unit,
    message: String? = null,
    title: String = i18n(R.string.beheerders_pin),
    hint: String? = null
) {
    // Centred when it fits, scrollable on small screens / large text (otherwise the bottom buttons
    // fall off the screen and cannot be reached).
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0xFF0F172A)),
        contentAlignment = Alignment.Center
    ) {
    // The keys shrink to the space there is: three of 80dp are wider than a small screen with large text.
    val roomy = maxWidth >= 336.dp
    val sidePadding = if (roomy) 32.dp else 16.dp
    val keyGap = if (roomy) 16.dp else 8.dp
    val keyByWidth = (maxWidth - sidePadding * 2 - keyGap * 2) / 3
    // 300dp: everything on this screen but the keys.
    val keyByHeight = ((maxHeight - 300.dp - keyGap * 3) / 4).coerceAtLeast(56.dp)
    val keySize = minOf(80.dp, keyByWidth, keyByHeight)
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = sidePadding, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        com.seniorenlauncher.ui.components.FittedTitle(title, textAlign = TextAlign.Center)
        if (message != null) {
            Spacer(Modifier.height(16.dp))
            Text(message, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444), textAlign = TextAlign.Center)
        }
        if (hint != null) {
            Spacer(Modifier.height(16.dp))
            Text(hint, fontSize = 18.sp, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
            repeat(4) { i ->
                Box(
                    Modifier
                        .size(28.dp)
                        .background(
                            if (pin.length > i) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.1f),
                            CircleShape
                        )
                )
            }
        }
        Spacer(Modifier.height(48.dp))
        Column(verticalArrangement = Arrangement.spacedBy(keyGap)) {
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "⌫")
            )
            keys.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                    row.forEach { key ->
                        if (key.isEmpty()) {
                            Spacer(Modifier.size(keySize))
                        } else {
                            Surface(
                                onClick = { onPinChange(key) },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier.size(keySize)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(key, fontSize = with(LocalDensity.current) { (keySize * 0.4f).toSp() }, fontWeight = FontWeight.Black, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
        TextButton(onClick = onCancel) {
            Text(i18n(R.string.annuleren), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFFEF4444))
        }
    }
    }
}

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    enabled: Boolean = true
) {
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.scale(scale),
        enabled = enabled
    )
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    SeniorenLauncherTheme {
        SettingsScreenContent(
            settings = AppSettings(pinIsSet = true),
            onNavigate = {},
            onBack = {},
            onVerifyPin = { SettingsRepository.PinCheck.Ok },
            onUnlockSettings = {},
            onUpdateTheme = {},
            onUpdateLayout = {},
            onUpdateFontSize = {},
            onToggleNightMode = {},
            onUpdateLanguage = {},
            onToggleAppVisibility = {},
            onToggleScamProtection = {},
            onToggleFallDetection = {},
            onToggleBatteryAlert = {},
            onToggleChargingReminder = {},
            onLockSettings = {}
        )
    }
}
