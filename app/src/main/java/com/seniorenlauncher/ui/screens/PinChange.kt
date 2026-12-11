package com.seniorenlauncher.ui.screens

/** Changing the PIN in Settings: the current PIN (once one was chosen), then the new PIN twice. */
data class PinChange(val step: Step, val newPin: String = "", val mismatch: Boolean = false) {
    enum class Step { CURRENT, NEW, CONFIRM, DONE }

    /** The current PIN was checked (with the usual lockout after wrong tries). */
    fun currentAccepted() = if (step == Step.CURRENT) copy(step = Step.NEW) else this

    /** A complete PIN typed on the NEW or CONFIRM step; a different repeat starts over at NEW. */
    fun entered(pin: String): PinChange = when (step) {
        Step.NEW -> PinChange(Step.CONFIRM, newPin = pin)
        Step.CONFIRM -> if (pin == newPin) copy(step = Step.DONE) else PinChange(Step.NEW, mismatch = true)
        else -> this
    }

    companion object {
        fun start(pinIsSet: Boolean) = PinChange(if (pinIsSet) Step.CURRENT else Step.NEW)
    }
}
