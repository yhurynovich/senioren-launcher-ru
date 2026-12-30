package com.seniorenlauncher.util

import android.content.Intent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The Home button while the launcher is the Home app: Android sends MainActivity the HOME intent again. Like
 * other launchers, that goes back to the home screen and its first page (not away from SOS or a ringing call,
 * see [Tidy.KEEP_ROUTES]).
 */
object HomeButton {
    private val _navigate = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** For AppNavigation: back to the home route. */
    val navigate: SharedFlow<Unit> = _navigate

    private val _presses = MutableStateFlow(0)
    /**
     * For the home grid: every press starts it afresh on page 1. Scrolling there instead was not enough: coming
     * from another screen, Home puts back the page it was on after that.
     */
    val presses: StateFlow<Int> = _presses

    fun pressed() {
        _presses.value++
        _navigate.tryEmit(Unit)
    }

    /** The intent of a Home button press, not one of the app's own navigation intents (those carry NAVIGATE_TO). */
    fun isHomePress(intent: Intent): Boolean =
        intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME) &&
            intent.getStringExtra("NAVIGATE_TO") == null
}
