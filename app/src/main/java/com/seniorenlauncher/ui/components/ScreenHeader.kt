package com.seniorenlauncher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

/** "Go to the home screen", provided by AppNavigation: straight home, however deep the senior is. */
val LocalGoHome = staticCompositionLocalOf<(() -> Unit)?> { null }

/** True when another screen than Home opened this one (Settings → SOS contacts). Provided by AppNavigation. */
val LocalOpenedFromScreen = compositionLocalOf { false }

private val BUTTON = 64.dp
private val GAP = 12.dp

/** With less room than this next to the buttons, the title goes on its own line below them. */
private val MIN_TITLE_WIDTH = 120.dp

/**
 * The top of a screen: Home, Back and the title.
 *
 * Home is always the first button, so it never moves. Back goes one level up and is only there when that is
 * another place than Home: inside a sub-level of the screen ([inner]: a chat, a photo folder) or when another
 * screen opened this one ([LocalOpenedFromScreen]). A screen with sub-levels also needs a
 * `BackHandler(enabled = inner)` with the same action, so the phone's own Back does the same.
 */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, inner: Boolean = false) {
    val goHome = LocalGoHome.current ?: onBack
    val showBack = inner || LocalOpenedFromScreen.current
    // The status bar is hidden; drop the buttons just below a camera hole on the left or in the middle.
    val cutout = rememberTopCutout()
    val topPad = if (cutout.left > 0.dp || cutout.center > 0.dp) cutout.height else 8.dp

    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 16.dp, top = topPad)) {
        val buttonsWidth = if (showBack) BUTTON * 2 + GAP else BUTTON
        val titleBelow = maxWidth - buttonsWidth - GAP < MIN_TITLE_WIDTH

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GAP)
            ) {
                HeaderButton(Icons.Default.Home, i18n(R.string.terug_naar_start), goHome)
                if (showBack) HeaderButton(Icons.AutoMirrored.Filled.ArrowBack, i18n(R.string.terug), onBack)
                if (!titleBelow) FittedTitle(title, Modifier.weight(1f))
            }
            if (titleBelow) FittedTitle(title, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun HeaderButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(BUTTON),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF1E293B), // Slate 800
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(44.dp), tint = Color.White)
        }
    }
}

/**
 * The title as large as fits on two lines without breaking a word in the middle. Long titles may take a third
 * line before the text gets smaller than [MIN_TITLE]; only a word that is wider than the screen (very large
 * text on a small phone) makes it smaller still.
 */
@Composable
fun FittedTitle(title: String, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Start) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val base = LocalTextStyle.current.merge(TextStyle(fontWeight = FontWeight.Black))
        val width = constraints.maxWidth
        val density = LocalDensity.current
        val size = remember(title, width, density, base) {
            fun style(sp: Float) = base.copy(fontSize = sp.sp, lineHeight = (sp * LINE_HEIGHT).sp)
            val whole = TITLE_SIZES.filter { sp ->
                title.split(' ').all { measurer.measure(it, style(sp)).size.width <= width }
            }
            whole.firstOrNull { sp ->
                sp >= MIN_TITLE &&
                    measurer.measure(title, style(sp), constraints = Constraints(maxWidth = width)).lineCount <= 2
            } ?: whole.firstOrNull { it <= MIN_TITLE } ?: TITLE_SIZES.last()
        }
        Text(
            title,
            fontSize = size.sp,
            lineHeight = (size * LINE_HEIGHT).sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            textAlign = textAlign,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = if (textAlign == TextAlign.Start) Modifier else Modifier.fillMaxWidth()
        )
    }
}

/** One word on one line: smaller when it doesn't fit, never broken in the middle ("Классичес-кая"). */
@Composable
fun FittedWord(word: String, maxSize: Float, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.SemiBold) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val base = LocalTextStyle.current.merge(TextStyle(fontWeight = weight))
        val width = constraints.maxWidth
        val size = remember(word, width, LocalDensity.current, base) {
            generateSequence(maxSize) { it - 0.5f }.takeWhile { it > 7f }
                .firstOrNull { measurer.measure(word, base.copy(fontSize = it.sp), softWrap = false).size.width <= width } ?: 7f
        }
        Text(word, fontSize = size.sp, fontWeight = weight, color = color, maxLines = 1, softWrap = false)
    }
}

/** Text over several lines, a little smaller when its longest word would otherwise be broken. */
@Composable
fun WholeWordsText(text: String, maxSize: Float, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Normal) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val base = LocalTextStyle.current.merge(TextStyle(fontWeight = weight))
        val width = constraints.maxWidth
        val size = remember(text, width, LocalDensity.current, base) {
            val words = text.split(' ')
            generateSequence(maxSize) { it - 0.5f }.takeWhile { it > 7f }
                .firstOrNull { s -> words.all { measurer.measure(it, base.copy(fontSize = s.sp), softWrap = false).size.width <= width } } ?: 7f
        }
        Text(text, fontSize = size.sp, lineHeight = (size * LINE_HEIGHT).sp, fontWeight = weight, color = color)
    }
}

private val TITLE_SIZES = listOf(26f, 24f, 22f, 20f, 18f, 16f, 14f, 12f, 10f, 8f)
private const val MIN_TITLE = 18f
private const val LINE_HEIGHT = 1.23f
