package com.seniorenlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Test

class BrightnessTest {
    @Test
    fun `ten is as bright as the phone goes`() {
        assertEquals(255, Brightness.value(10, 255))
        assertEquals(2047, Brightness.value(10, 2047))
    }

    @Test
    fun `what was set is what is reported`() {
        for (max in listOf(255, 1023, 2047, 4095)) for (level in 1..10) {
            assertEquals("$level of 10 on a scale to $max", level, Brightness.level(Brightness.value(level, max), max))
        }
    }

    @Test
    fun `a dim Xiaomi screen is not reported as the brightest`() {
        assertEquals(2, Brightness.level(329, 2047))
        assertEquals(1, Brightness.level(0, 2047))
    }
}
