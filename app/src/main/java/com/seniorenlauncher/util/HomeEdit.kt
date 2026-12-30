package com.seniorenlauncher.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * "Arrange Home" in Settings: the tiles of a locked Home can be added, moved and removed. The PIN was typed to open
 * Settings, so nothing asks for it here. It ends with Done, when the launcher leaves the screen (also when that turns
 * off) or [IDLE_MS] after the last touch, so the senior never finds Home in this state.
 */
object HomeEdit {
    const val IDLE_MS = 2 * 60_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var timeout: Job? = null
    private val _on = MutableStateFlow(false)
    val on: StateFlow<Boolean> = _on

    fun start() {
        _on.value = true
        touched()
    }

    fun stop() {
        timeout?.cancel()
        _on.value = false
    }

    fun touched() {
        if (!_on.value) return
        timeout?.cancel()
        timeout = scope.launch { delay(IDLE_MS); _on.value = false }
    }
}
