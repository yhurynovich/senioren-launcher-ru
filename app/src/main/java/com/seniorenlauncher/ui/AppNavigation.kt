package com.seniorenlauncher.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.seniorenlauncher.ui.components.LocalOpenedFromScreen
import com.seniorenlauncher.ui.components.tapGuard
import com.seniorenlauncher.ui.screens.*

/** Navigation's own fade takes 700 ms: every screen seemed slow to open. */
private const val SCREEN_FADE_MS = 150

@Composable
fun AppNavigation(
    settingsVm: SettingsViewModel,
    radioVm: RadioViewModel,
    initialSmsAddress: String? = null,
    initialIncomingCall: Boolean = false,
    initialWeatherNav: Boolean = false,
    onNavigatedToSms: () -> Unit = {},
    onNavigatedToCall: () -> Unit = {},
    onNavigatedToWeather: () -> Unit = {},
    onRouteChanged: (String?) -> Unit = {}
) {
    val navController = rememberNavController()

    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collect { entry ->
            onRouteChanged(entry.destination.route)
        }
    }

    LaunchedEffect(initialSmsAddress) {
        initialSmsAddress?.let {
            navController.navigate("sms_detail/$it")
            onNavigatedToSms()
        }
    }

    LaunchedEffect(initialIncomingCall) {
        if (initialIncomingCall) {
            navController.navigate("incoming_call") { launchSingleTop = true }
            onNavigatedToCall()
        }
    }

    LaunchedEffect(initialWeatherNav) {
        if (initialWeatherNav) {
            navController.navigate("weather")
            onNavigatedToWeather()
        }
    }

    val goHome: () -> Unit = {
        // Already there (a second tap while the screen is still closing): nothing to do.
        if (navController.currentDestination?.route != "home" &&
            !navController.popBackStack("home", inclusive = false)
        ) navController.navigate("home")
    }
    // Screen off for a while: back to the home screen (not during SOS or a ringing call).
    LaunchedEffect(navController) {
        com.seniorenlauncher.util.Tidy.goHome.collect {
            val route = navController.currentDestination?.route
            if (route != null && route !in com.seniorenlauncher.util.Tidy.KEEP_ROUTES) goHome()
        }
    }
    // Home button: back to the home screen, like other launchers (not during SOS or a ringing call).
    LaunchedEffect(navController) {
        com.seniorenlauncher.util.HomeButton.navigate.collect {
            val route = navController.currentDestination?.route
            if (route != null && route !in com.seniorenlauncher.util.Tidy.KEEP_ROUTES) goHome()
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(com.seniorenlauncher.ui.components.LocalGoHome provides goHome) {
    NavHost(
        navController = navController,
        startDestination = "home",
        enterTransition = { fadeIn(tween(SCREEN_FADE_MS)) },
        exitTransition = { fadeOut(tween(SCREEN_FADE_MS)) },
    ) {
        composable("home") {
            HomeScreen(
                onNavigate = { route -> navController.navigate(route) },
                settingsVm = settingsVm
            )
        }
        screen(navController, "phone") { back ->
            PhoneScreen(
                onNavigate = { route -> navController.navigate(route) },
                onBack = back
            ) 
        }
        screen(navController, "sms") { back -> MessagesScreen(onBack = back) }
        screen(
            navController,
            "sms_detail/{address}",
            arguments = listOf(navArgument("address") { type = NavType.StringType })
        ) { back ->
            MessagesScreen(onBack = back, initialAddress = arguments?.getString("address"))
        }
        composable("camera") { /* Handled in HomeScreen via AppLauncher */ }
        screen(navController, "photos") { back -> PhotosScreen(onBack = back) }
        screen(navController, "alarm") { back -> AlarmScreen(onBack = back) }
        screen(navController, "calendar") { back -> CalendarScreen(onBack = back) }
        screen(navController, "meds") { back -> MedicationScreen(onBack = back) }
        screen(navController, "weather") { back -> WeatherScreen(onBack = back) }
        screen(navController, "flashlight") { back -> FlashlightScreen(onBack = back) }
        screen(navController, "magnifier") { back -> MagnifierScreen(onBack = back) }
        screen(navController, "notes") { back -> NotesScreen(onBack = back) }
        screen(navController, "radio") { back ->
            RadioScreen(
                onBack = back,
                radioVm = radioVm
            ) 
        }
        screen(navController, "steps") { back -> StepsScreen(onBack = back) }
        screen(navController, "emergency") { back -> EmergencyInfoScreen(onBack = back) }
        screen(navController, "sos") { back -> SOSScreen(onBack = back) }
        screen(navController, "sos_settings") { back -> SosContactSettingsScreen(onBack = back) }
        screen(navController, "remote_support") { back -> RemoteSupportScreen(onBack = back) }
        screen(navController, "privacy") { back -> PrivacyScreen(onBack = back) }
        // Settings → Advanced: live status of the system permissions (same rows as setup step 2).
        composable("advanced") {
            Box(Modifier.tapGuard(), propagateMinConstraints = true) {
                SystemPermissionsSetupScreen(onNext = { navController.popBackStack() }, advanced = true)
            }
        }
        screen(navController, "all_apps") { back -> AllAppsScreen(onBack = back) }
        screen(navController, "settings") { back ->
            SettingsScreen(
                vm = settingsVm, 
                onNavigate = { route -> navController.navigate(route) },
                onBack = back
            ) 
        }
        screen(navController, "notifications") { back ->
            NotificationsScreen(
                onBack = back,
                onNavigate = { route -> navController.navigate(route) }
            ) 
        }
        screen(navController, "notification_history") { back ->
            NotificationHistoryScreen(onBack = back, onNavigate = { route -> navController.navigate(route) })
        }
        composable("incoming_call") { 
            IncomingCallScreen(onEnd = { navController.popBackStack() }) 
        }
    }
    }
}

/**
 * A screen with a [com.seniorenlauncher.ui.components.ScreenHeader]. It tells the header whether another
 * screen than Home opened it (Settings → SOS contacts), so the header offers Back next to Home, and gives
 * the screen a `back` that only works while it is the current screen: a second tap while it is closing
 * would otherwise also close the screen below it, and in the end Home itself. Taps on the screen itself count
 * only when it has been there for a moment ([tapGuard]).
 */
private fun NavGraphBuilder.screen(
    navController: NavHostController,
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable NavBackStackEntry.(back: () -> Unit) -> Unit
) = composable(route, arguments) { entry ->
    val current by navController.currentBackStackEntryAsState()
    var openedBy by remember { mutableStateOf<String?>(null) }
    // Only while this screen is on top: during the back gesture and the closing animation the screen
    // before the current one is another screen's.
    if (current?.id == entry.id) openedBy = navController.previousBackStackEntry?.destination?.route
    CompositionLocalProvider(LocalOpenedFromScreen provides (openedBy != null && openedBy != "home")) {
        Box(Modifier.tapGuard(), propagateMinConstraints = true) {
            entry.content {
                if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack()
            }
        }
    }
}
