package com.seniorenlauncher.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlin.math.abs

/** How long a screen that just opened ignores taps. */
const val TAP_GUARD_MS = 700L

/**
 * Ignores taps on a screen that just opened. A senior who taps twice, or keeps tapping, would otherwise press
 * whatever appears under the finger: hang up a call, or stop an alarm that has just begun.
 *
 * Only presses are ignored: scrolling, the volume buttons and TalkBack work at once. Never use it for what must
 * work immediately: SOS on Home, Answer and Decline, the PIN pads.
 */
class TapGuard internal constructor(private val enabled: Boolean) {
    /** When the screen's first frame was drawn, on the same clock as the touches; null until then. */
    internal var openedAt: Long? = null
    internal var openings by mutableIntStateOf(0)

    internal fun ignores(tappedAt: Long): Boolean = enabled && (openedAt?.let { abs(tappedAt - it) < TAP_GUARD_MS } ?: true)
}

/**
 * A guard that starts now, again for every other [key] (the next step or level of the same screen), and again
 * when the launcher comes back in front: closing a call or an app also puts something new under the finger.
 */
@Composable
fun rememberTapGuard(key: Any? = Unit, enabled: Boolean = true): TapGuard {
    val guard = remember(key, enabled) { TapGuard(enabled) }
    val activity = LocalActivity.current as? LifecycleOwner
    DisposableEffect(guard, activity) {
        var away = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) away = true
            if (event == Lifecycle.Event.ON_RESUME && away) {
                away = false
                guard.openedAt = null
                guard.openings++
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(guard, guard.openings) { guard.openedAt = withFrameMillis { it } }
    return guard
}

/** Everything inside ignores taps while [guard] says so. */
fun Modifier.tapGuard(guard: TapGuard): Modifier = pointerInput(guard) {
    awaitPointerEventScope {
        while (true) {
            // Initial: before the buttons inside see it.
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach {
                if (it.changedToDownIgnoreConsumed() && guard.ignores(it.uptimeMillis)) it.consume()
            }
        }
    }
}

@Composable
fun Modifier.tapGuard(key: Any? = Unit, enabled: Boolean = true): Modifier = tapGuard(rememberTapGuard(key, enabled))
