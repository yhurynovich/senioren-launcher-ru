package com.seniorenlauncher.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSizeScaleTest {
    @Test fun aLargeScreenGetsTheWholeSize() {
        val tablet = TextSizeScale(36, 800, 1280)
        assertEquals(2f, tablet.layout, 0.01f)
        assertEquals(4f, tablet.text, 0.01f)
        assertEquals(36, TextSizeScale.largest(800, 1280))
    }

    @Test fun aSmallPhoneKeepsRoomForButtonsAndWords() {
        val small = TextSizeScale(36, 360, 720)
        assertEquals(1.5f, small.layout, 0.01f)
        assertEquals(2.25f, small.text, 0.01f)
        assertEquals("the sizes up to there are as they were", 1.78f, TextSizeScale(24, 360, 720).text, 0.01f)
        assertEquals(27, TextSizeScale.largest(360, 720))
    }

    @Test fun normalSizeChangesNothingEvenOnATinyScreen() {
        assertEquals(1f, TextSizeScale(18, 240, 320).layout, 0f)
        assertEquals("the phone's own font size counts too", 1.3f, TextSizeScale(18, 360, 720, 1.3f).text, 0.01f)
    }

    @Test fun aLargerSettingNeverMakesAnythingSmaller() {
        for ((w, h) in listOf(320 to 533, 360 to 640, 360 to 720, 393 to 851, 600 to 960))
            for (size in 16..35) {
                val a = TextSizeScale(size, w, h); val b = TextSizeScale(size + 1, w, h)
                assertTrue("$w x $h, $size", b.layout >= a.layout && b.text >= a.text)
            }
    }
}
