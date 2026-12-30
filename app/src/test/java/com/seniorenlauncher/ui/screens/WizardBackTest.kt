package com.seniorenlauncher.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WizardBackTest {

    @Test fun theSeniorWithoutACaregiverGoesBackThroughEveryStep() {
        // 1 welcome, 2 permissions, 3 default apps, 4 extras, 5 reading, 6 colours, 7 emergency
        assertEquals(6, seniorStepBefore(7, seniorDirect = true))
        assertEquals(5, seniorStepBefore(6, seniorDirect = true))
        assertEquals(4, seniorStepBefore(5, seniorDirect = true))
        assertEquals(3, seniorStepBefore(4, seniorDirect = true))
        assertEquals(2, seniorStepBefore(3, seniorDirect = true))
        assertEquals(1, seniorStepBefore(2, seniorDirect = true))
        assertNull(seniorStepBefore(1, seniorDirect = true))
    }

    @Test fun afterTheCaregiverTheSkippedStepsAreSkippedBackToo() {
        // The caregiver already did permissions and default apps: welcome is followed by reading (5).
        assertEquals(1, seniorStepBefore(5, seniorDirect = false))
        assertNull(seniorStepBefore(1, seniorDirect = false))
    }
}
