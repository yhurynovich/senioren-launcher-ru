package com.seniorenlauncher.service

import android.telecom.Call

/** How a phone call ended: answered or not, talk time, and Telecom's DisconnectCause code (LOCAL = we hung up). */
data class CallEnd(val answered: Boolean, val activeMs: Long, val cause: Int, val endedAt: Long)

/**
 * The phone calls going on now. There can be two: a second caller while the senior is talking. The one on
 * screen is the one that rings, else the one being talked to (or dialled), else the one on hold; when it
 * ends, the other one takes its place.
 */
class CallTracker<C : Any>(private val now: () -> Long = System::currentTimeMillis) {
    private class Entry<C>(val call: C, var state: Int, var activeSince: Long = 0L)

    private val entries = mutableListOf<Entry<C>>()

    val isEmpty: Boolean get() = entries.isEmpty()
    private val shown: Entry<C>? get() = entries.withIndex().maxWithOrNull(compareBy({ rank(it.value.state) }, { it.index }))?.value
    val current: C? get() = shown?.call
    /** Telecom's state of the call on screen; DISCONNECTED when there is none. */
    val state: Int get() = shown?.state ?: Call.STATE_DISCONNECTED

    private fun rank(state: Int) = when (state) {
        Call.STATE_RINGING -> 3
        Call.STATE_HOLDING -> 1
        Call.STATE_DISCONNECTED -> 0
        else -> 2
    }

    fun add(call: C, state: Int) {
        if (entries.none { it.call == call }) entries += Entry(call, state)
        update(call, state)
    }

    /** Takes over a call's new state. Returns how it ended when it just did. */
    fun update(call: C, state: Int, cause: () -> Int = { 0 }): CallEnd? {
        val e = entries.firstOrNull { it.call == call } ?: return null
        val justEnded = state == Call.STATE_DISCONNECTED && e.state != Call.STATE_DISCONNECTED
        e.state = state
        val t = now()
        if (state == Call.STATE_ACTIVE && e.activeSince == 0L) e.activeSince = t
        if (!justEnded) return null
        return CallEnd(e.activeSince > 0, if (e.activeSince > 0) t - e.activeSince else 0, cause(), t)
    }

    /** Returns false for a call that was never tracked (one that was rejected as unknown or blocked). */
    fun remove(call: C): Boolean = entries.removeAll { it.call == call }

    fun clear() = entries.clear()
}
