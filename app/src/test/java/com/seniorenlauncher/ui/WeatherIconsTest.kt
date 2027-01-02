package com.seniorenlauncher.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.seniorenlauncher.ui.screens.ClothingIcons
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The three icons for cold weather once wrapped, with the gloves drawn over the coat. */
class WeatherIconsTest : UiTest() {
    private val cold = "🧥 🧣 🧤"

    private fun fits(textSize: Int, lines: Int) {
        // The margins of the weather screen (20) and of the card (32)
        rule.setContent { SeniorenLauncherTheme(fontSize = textSize) { Box(Modifier.padding(52.dp)) { ClothingIcons(cold) } } }
        shot("clothing_$textSize")
        val icons = rule.onNodeWithText(cold).assertIsDisplayed()
        assertWordsWhole(icons)
        assertInWidth(icons)
        val results = mutableListOf<TextLayoutResult>()
        icons.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        val layout = results.first()
        assertEquals(lines, layout.lineCount)
        val fontPx = with(layout.layoutInput.density) { layout.layoutInput.style.fontSize.toPx() }
        for (line in 0 until lines) assertTrue("lines overlap", layout.getLineBottom(line) - layout.getLineTop(line) >= fontPx)
    }

    @Test fun normalText() = fits(18, lines = 1)
    @Test fun largeText() = fits(24, lines = 1)
    @Test fun largestText() = fits(36, lines = 1) // the text-size setting stops growing before the icons need more lines
}
