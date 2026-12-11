package com.seniorenlauncher.ui.screens

import com.seniorenlauncher.ui.screens.PinChange.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinChangeTest {

    @Test fun aChosenPinIsAskedFirst() {
        assertEquals(Step.CURRENT, PinChange.start(pinIsSet = true).step)
    }

    @Test fun withoutAChosenPinTheNewOneIsAskedRightAway() {
        assertEquals(Step.NEW, PinChange.start(pinIsSet = false).step)
    }

    @Test fun theNewPinTypedTwiceIsDone() {
        val done = PinChange.start(pinIsSet = true).currentAccepted().entered("5678").entered("5678")
        assertEquals(Step.DONE, done.step)
        assertEquals("5678", done.newPin)
    }

    @Test fun aDifferentRepeatStartsOverAtTheNewPin() {
        val again = PinChange.start(pinIsSet = false).entered("5678").entered("5679")
        assertEquals(Step.NEW, again.step)
        assertTrue(again.mismatch)
        assertEquals("", again.newPin)
        assertFalse(again.entered("1111").mismatch)
    }

    @Test fun typingBeforeTheCurrentPinIsCheckedChangesNothing() {
        val start = PinChange.start(pinIsSet = true)
        assertEquals(start, start.entered("5678"))
    }
}
