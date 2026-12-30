package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.model.*
import com.seniorenlauncher.service.NotificationListener
import com.seniorenlauncher.service.SOSService
import com.seniorenlauncher.ui.components.*
import com.seniorenlauncher.ui.screens.home.*
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.AppLauncher
import com.seniorenlauncher.util.ContactTile
import com.seniorenlauncher.util.HomeEdit
import kotlin.math.ceil
import kotlin.math.max

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(onNavigate: (String) -> Unit, settingsVm: SettingsViewModel) {
    val context = LocalContext.current
    val homeVm: HomeViewModel = viewModel()
    val uiState by homeVm.state.collectAsState()
    
    val activeNotifications by NotificationListener.activeNotificationsFlow.collectAsState()
    val badgeCounts by NotificationListener.notifications.collectAsState()
    
    val weatherVm: WeatherViewModel = viewModel()
    val weatherData by weatherVm.currentWeather.collectAsState()
    
    // Sync weather data to homeViewModel
    LaunchedEffect(weatherData) {
        homeVm.setWeatherData(weatherData)
    }

    // While Home is locked its tiles stay as they are, except after "Arrange Home" in Settings.
    val arranging by HomeEdit.on.collectAsState()
    var showAddChoice by remember { mutableStateOf(false) }
    var showContactPicker by remember { mutableStateOf(false) }
    var showAppPickerFor by remember { mutableStateOf<String?>(null) }
    var showTileOptionsFor by remember { mutableStateOf<String?>(null) }
    var showPinDialogForSettings by remember { mutableStateOf(false) }
    var showWifiDialog by remember { mutableStateOf(false) }
    var showBluetoothDialog by remember { mutableStateOf(false) }
    var showSOSCountdown by remember { mutableStateOf(false) }

    HomeScreenContent(
        settings = uiState.settings,
        allVisibleApps = uiState.allVisibleApps,
        activeNotificationsCount = activeNotifications.size,
        badgeCounts = badgeCounts,
        pendingMedsCount = uiState.pendingMedsCount,
        onNavigate = onNavigate,
        onAddApp = { showAddChoice = true },
        onAppLongClick = { id ->
            if (arranging || !uiState.settings.homeLocked) showTileOptionsFor = id
            else Toast.makeText(context, i18n(R.string.home_locked), Toast.LENGTH_LONG).show()
        },
        arranging = arranging,
        onArranged = { HomeEdit.stop() },
        onCallPerson = { makeDirectCall(context, it.number) },
        onSettingsClick = { showPinDialogForSettings = true },
        onWifiClick = { showWifiDialog = true },
        onBluetoothClick = { showBluetoothDialog = true },
        onSOSClick = { showSOSCountdown = true },
        weather = weatherData
    )

    // Touches in these dialogs don't reach the activity (MainActivity.onUserInteraction).
    LaunchedEffect(uiState.settings, showAddChoice, showContactPicker, showAppPickerFor, showTileOptionsFor) { HomeEdit.touched() }

    if (showAddChoice) AddTileDialog(
        onApp = { showAddChoice = false; showAppPickerFor = "new" },
        onPerson = { showAddChoice = false; showContactPicker = true },
        onDismiss = { showAddChoice = false }
    )

    if (showContactPicker) ContactPickerDialog(
        onPicked = {
            settingsVm.addAppMappingsBulk(mapOf(ContactTile.newId() to it.encode()))
            showContactPicker = false
        },
        onDismiss = { showContactPicker = false }
    )

    showTileOptionsFor?.let { tileId ->
        val ids = uiState.allVisibleApps.map { it.id }
        val idx = ids.indexOf(tileId)
        if (idx < 0) {
            showTileOptionsFor = null
        } else {
            TileOptionsDialog(
                appName = uiState.allVisibleApps[idx].name,
                position = idx + 1,
                total = ids.size,
                onMoveEarlier = { settingsVm.moveApp(tileId, -1, ids) },
                onMoveLater = { settingsVm.moveApp(tileId, 1, ids) },
                // de vaste tegel Instellingen kan niet verwijderd worden;
                // de SOS-tegel ook niet zolang de SOS-balk verborgen is
                showMore = tileId != "settings" && !ContactTile.isId(tileId) &&
                    !(tileId == SOS_TILE_ID && !uiState.settings.sosBarVisible),
                canRemove = tileId != "settings" && !(tileId == SOS_TILE_ID && !uiState.settings.sosBarVisible),
                onMore = {
                    showTileOptionsFor = null
                    showAppPickerFor = tileId
                },
                onRemove = {
                    settingsVm.updateVisibleApps(uiState.settings.visibleApps - tileId)
                    showTileOptionsFor = null
                },
                onDismiss = { showTileOptionsFor = null }
            )
        }
    }

    if (showAppPickerFor != null) {
        val pickerAppId = showAppPickerFor!!
        AppPickerDialog(
            appId = pickerAppId,
            onDismiss = { showAppPickerFor = null },
            onAppsSelected = { pkgs: List<String> ->
                val newMappings = mutableMapOf<String, String>()
                pkgs.forEach { pkg ->
                    val newId = "mapped_${System.currentTimeMillis()}_${pkg.hashCode()}"
                    newMappings[newId] = pkg
                }
                settingsVm.addAppMappingsBulk(newMappings)
                showAppPickerFor = null
            },
            onRemove = {
                settingsVm.updateVisibleApps(uiState.settings.visibleApps - pickerAppId)
                showAppPickerFor = null
            }
        )
    }
    
    if (showPinDialogForSettings) {
        PinDialog(
            onDismiss = { showPinDialogForSettings = false },
            onSuccess = { 
                showPinDialogForSettings = false
                onNavigate("settings")
            }
        )
    }

    if (showWifiDialog) {
        WifiDialog(onDismiss = { showWifiDialog = false })
    }

    if (showBluetoothDialog) {
        BluetoothDialog(onDismiss = { showBluetoothDialog = false })
    }

    if (showSOSCountdown) {
        SOSCountdownDialog(
            onDismiss = { showSOSCountdown = false },
            onConfirm = {
                showSOSCountdown = false
                SOSService.start(context)
                // The SOS screen shows the progress and the "I'm safe" button.
                onNavigate("sos")
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreenContent(
    settings: AppSettings,
    allVisibleApps: List<HomeApp>,
    activeNotificationsCount: Int,
    badgeCounts: Map<String, Int>,
    pendingMedsCount: Int,
    onNavigate: (String) -> Unit,
    onAddApp: () -> Unit,
    onAppLongClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onSOSClick: () -> Unit,
    /** "Arrange Home" in Settings: a tap on a tile opens its options, and "Done" ends it. */
    arranging: Boolean = false,
    onArranged: () -> Unit = {},
    onCallPerson: (ContactTile) -> Unit = {},
    weather: WeatherData? = null
) {
    val context = LocalContext.current
    
    // --- Dynamic Layout Logic ---
    val cols = when (settings.layout) {
        LayoutType.GRID_1x1 -> 1
        LayoutType.GRID_2x3 -> 2
        LayoutType.GRID_3x4 -> 3
    }
    
    val layoutRows = when (settings.layout) {
        LayoutType.GRID_1x1 -> 1
        LayoutType.GRID_2x3 -> 3
        LayoutType.GRID_3x4 -> 4
    }

    // Totaal aantal items inclusief de i18n(R.string.toevoegen) knop
    val canAdd = arranging || !settings.homeLocked
    val totalItemsCount = allVisibleApps.size + if (canAdd) 1 else 0
    // A second tap while the first call is being placed would call twice.
    var calledAt by remember { mutableLongStateOf(Long.MIN_VALUE / 2) }

    // Everything on Home but SOS: that must work at once, always.
    val tapGuard = rememberTapGuard()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // Fixed SOS Button at bottom (the helper can hide it in Settings)
            if (arranging || settings.sosBarVisible) Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (arranging) Button(
                    onClick = onArranged,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = RoundedCornerShape(32.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857), contentColor = Color.White)
                ) { Text(i18n(R.string.tile_done) + " ✓", fontSize = 22.sp, fontWeight = FontWeight.Black) }
                if (settings.sosBarVisible) HomeSOSButton(onClick = onSOSClick)
            }
        }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Bar: Clock, Battery & Notifications
            Box(Modifier.tapGuard(tapGuard)) {
                HomeTopBar(
                    notificationCount = activeNotificationsCount,
                    onNotificationsClick = { onNavigate("notifications") },
                    talkingClock = settings.talkingClock,
                    weather = weather
                )
            }

            SosPermissionCard()

            // Status Card: Alleen nog voor Medicijnen
            if (pendingMedsCount > 0) Box(Modifier.tapGuard(tapGuard)) {
                HomeStatusCard(
                    pendingMedsCount = pendingMedsCount,
                    onMedsClick = { onNavigate("meds") }
                )
            }

            // App Grid Pager: het aantal rijen volgt de beschikbare ruimte (schermhoogte, tekstgrootte)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val gap = 12.dp
            val dotsH = 24.dp
            val pagerPad = 8.dp
            val availH = maxHeight - dotsH - pagerPad * 2
            val minTile = 100.dp
            val origH = if (settings.layout == LayoutType.GRID_3x4) 120.dp else 168.dp
            val fitRows = ((availH + gap) / (minTile + gap)).toInt().coerceAtLeast(1)
            val rows = minOf(layoutRows, fitRows)
            val tileH = ((availH - gap * (rows - 1)) / rows).coerceIn(64.dp, origH)
            // Tiles are capped at origH, so on tall screens there is space left over: split it
            // above and below. Based on the full grid, so every page (also a part-filled last
            // page) keeps its tiles in the same place.
            val gridH = tileH * rows + gap * (rows - 1)
            val centerPad = ((availH - gridH) / 2).coerceAtLeast(0.dp)
            val appsPerPage = rows * cols
            val pageCount = max(1, ceil(totalItemsCount.toDouble() / appsPerPage.toDouble()).toInt())
            // Home button: page 1, also when Home comes back from another screen (nothing to restore under a new key).
            val homePresses by com.seniorenlauncher.util.HomeButton.presses.collectAsState()
            val pagerState = key(homePresses) { rememberPagerState(pageCount = { pageCount }) }
            val pagerScope = rememberCoroutineScope()
            // Back on page 2 or later goes to page 1 (on page 1 it does nothing: MainActivity keeps the launcher open).
            BackHandler(enabled = pagerState.currentPage > 0) {
                pagerScope.launch { pagerState.animateScrollToPage(0) }
            }

            Column(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = pagerPad),
                pageSpacing = 32.dp
            ) { pageIndex ->
            val startIdx = pageIndex * appsPerPage
            
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = centerPad),
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalArrangement = Arrangement.spacedBy(gap),
                userScrollEnabled = false
            ) {
                // Apps voor deze pagina
                val endIdx = Math.min(startIdx + appsPerPage, allVisibleApps.size)
                if (startIdx < allVisibleApps.size) {
                    val pageApps = allVisibleApps.subList(startIdx, endIdx)
                    items(pageApps) { app ->
                        BigButton(
                            emoji = app.emoji,
                            icon = app.icon,
                            vectorIcon = app.vectorIcon,
                            label = app.name,
                            color = app.color,
                            small = settings.layout == LayoutType.GRID_3x4,
                            badge = if (app.id == "sms" || app.id == "phone") {
                               NotificationListener.getBadgeCountByAppId(app.id, settings.appMappings, badgeCounts)
                            } else 0,
                            weatherText = app.weatherOverlay,
                            person = app.person,
                            heightOverride = tileH,
                            modifier = if (app.id == SOS_TILE_ID) Modifier else Modifier.tapGuard(tapGuard),
                            onClick = {
                                when {
                                    arranging && app.id != SOS_TILE_ID -> onAppLongClick(app.id)
                                    app.person != null -> {
                                        val now = android.os.SystemClock.elapsedRealtime()
                                        if (now - calledAt > 3_000) { calledAt = now; onCallPerson(app.person) }
                                    }
                                    app.id == "camera" -> AppLauncher.openSystemCamera(context)
                                    // Same as the SOS bar: a 5-second countdown that can be cancelled
                                    app.id == SOS_TILE_ID -> onSOSClick()
                                    app.id == "wifi" -> onWifiClick()
                                    app.id == "bluetooth" -> onBluetoothClick()
                                    app.id == "remote_support" -> onNavigate("remote_support")
                                    app.id == "settings" -> onSettingsClick()
                                    app.id.startsWith("mapped_") -> {
                                        val pkg = settings.appMappings[app.id]
                                        if (pkg != null) AppLauncher.launchApp(context, pkg)
                                    }
                                    else -> onNavigate(app.id)
                                }
                            },
                            onLongClick = { onAppLongClick(app.id) }
                        )
                    }
                }
                
                // Voeg de i18n(R.string.toevoegen) knop toe als we op de juiste pagina zijn
                val addBtnIdx = allVisibleApps.size
                val start = startIdx
                val limit = startIdx + appsPerPage
                
                if (canAdd && addBtnIdx in start until limit) {
                    item {
                        BigButton(
                            emoji = "➕",
                            label = i18n(R.string.toevoegen),
                            color = Color(0xFF718096),
                            small = settings.layout == LayoutType.GRID_3x4,
                            heightOverride = tileH,
                            modifier = Modifier.tapGuard(tapGuard),
                            onClick = onAddApp
                        )
                    }
                }
            }
        }
        if (pageCount > 1) {
            Row(
                Modifier.fillMaxWidth().height(dotsH),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (active) 12.dp else 8.dp)
                            .background(if (active) Color.White else Color.White.copy(alpha = 0.3f), androidx.compose.foundation.shape.CircleShape)
                    )
                }
            }
        }
        }
        }
    }
}
}

@Preview(showSystemUi = true)
@Composable
fun PreviewHomeScreen() {
    SeniorenLauncherTheme {
        HomeScreenContent(
            settings = AppSettings(
                layout = LayoutType.GRID_2x3,
                visibleApps = setOf("phone", "sms", "camera", "photos", "meds", "weather", "wifi")
            ),
            allVisibleApps = emptyList(),
            activeNotificationsCount = 2,
            badgeCounts = mapOf("sms" to 1),
            pendingMedsCount = 1,
            onNavigate = {},
            onAddApp = {},
            onAppLongClick = {},
            onSettingsClick = {},
            onWifiClick = {},
            onBluetoothClick = {},
            onSOSClick = {}
        )
    }
}
