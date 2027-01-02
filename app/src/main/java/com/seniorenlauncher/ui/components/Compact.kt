package com.seniorenlauncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Little room on the screen: a small phone, or large text, which scales the whole layout (Theme.kt). It goes by the
 * room there is, never by the phone's model, so a large phone keeps its big buttons.
 */
@Composable
fun isTight(): Boolean {
    val screen = LocalConfiguration.current
    val scale = LocalDensity.current.density / LocalResources.current.displayMetrics.density
    return screen.screenWidthDp / scale < 300 || screen.screenHeightDp / scale < 600
}

/** This size, or [small] where there is little room. */
@Composable
fun Dp.orTight(small: Dp): Dp = if (isTight()) small else this
