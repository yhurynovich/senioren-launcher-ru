package com.seniorenlauncher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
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
 *
 * [extra] ([extraWidth] wide) stands at the end of the row of buttons; the title then goes below them when it has
 * too little room left. With very large text, where it doesn't fit there either, it gets a row of its own.
 */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, inner: Boolean = false, extraWidth: Dp = 0.dp, extra: (@Composable () -> Unit)? = null) {
    val goHome = LocalGoHome.current ?: onBack
    val showBack = inner || LocalOpenedFromScreen.current
    // The status bar is hidden; drop the buttons just below a camera hole on the left or in the middle.
    val cutout = rememberTopCutout()
    val topPad = if (cutout.left > 0.dp || cutout.center > 0.dp) cutout.height else 8.dp

    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 16.dp, top = topPad)) {
        val buttonsWidth = if (showBack) BUTTON * 2 + GAP else BUTTON
        val extraInRow = extra != null && maxWidth - buttonsWidth - GAP >= extraWidth
        val extraTakes = if (extraInRow) extraWidth + GAP else 0.dp
        val titleRoom = maxWidth - buttonsWidth - extraTakes - GAP
        // Next to [extra] a short name ("Dad") stays in the row all the same.
        val titleBelow = titleRoom < MIN_TITLE_WIDTH && !(extraInRow && fitsReadably(title, titleRoom))

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GAP)
            ) {
                HeaderButton(Icons.Default.Home, i18n(R.string.terug_naar_start), goHome)
                if (showBack) HeaderButton(Icons.AutoMirrored.Filled.ArrowBack, i18n(R.string.terug), onBack)
                if (!titleBelow) FittedTitle(title, Modifier.weight(1f))
                else if (extraInRow) Spacer(Modifier.weight(1f))
                if (extraInRow) extra?.invoke()
            }
            if (titleBelow) FittedTitle(title, Modifier.fillMaxWidth())
            if (!extraInRow && extra != null) Box(Modifier.align(Alignment.End)) { extra() }
        }
    }
}

/** On two lines at most, without breaking a word, in letters no smaller than [MIN_TITLE]. */
@Composable
private fun fitsReadably(title: String, room: Dp): Boolean {
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.merge(TextStyle(fontWeight = FontWeight.Black, fontSize = MIN_TITLE.sp))
    val width = with(LocalDensity.current) { room.roundToPx() }
    if (width <= 0) return false
    return title.split(' ').all { measurer.measure(it, style).size.width <= width } &&
        measurer.measure(title, style, constraints = Constraints(maxWidth = width)).lineCount <= 2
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
fun FittedTitle(title: String, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Start, maxSize: Float = 26f) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val base = LocalTextStyle.current.merge(TextStyle(fontWeight = FontWeight.Black))
        val width = constraints.maxWidth
        val density = LocalDensity.current
        val size = remember(title, width, density, base, maxSize) {
            fun style(sp: Float) = base.copy(fontSize = sp.sp, lineHeight = (sp * LINE_HEIGHT).sp)
            val whole = TITLE_SIZES.filter { sp ->
                sp <= maxSize && title.split(' ').all { measurer.measure(it, style(sp)).size.width <= width }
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

/** The smallest text worth showing, [MIN_READABLE] sp on the screen itself, in the sp of the enlarged layout. */
@Composable
private fun smallestText(maxSize: Float): Float {
    val grown = with(LocalDensity.current) { 1.sp.toPx() } / LocalResources.current.displayMetrics.density
    return minOf(MIN_READABLE / grown, maxSize)
}

/** One word on one line: smaller when it doesn't fit, never broken in the middle ("Классичес-кая"). */
@Composable
fun FittedWord(word: String, maxSize: Float, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.SemiBold) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val smallest = smallestText(maxSize)
        val base = LocalTextStyle.current.merge(TextStyle(fontWeight = weight))
        val width = constraints.maxWidth
        val size = remember(word, width, LocalDensity.current, base) {
            generateSequence(maxSize) { it - 0.5f }.takeWhile { it > smallest }
                .firstOrNull { measurer.measure(word, base.copy(fontSize = it.sp), softWrap = false).size.width <= width } ?: smallest
        }
        Text(word, fontSize = size.sp, fontWeight = weight, color = color, maxLines = 1, softWrap = false)
    }
}

/**
 * Text over several lines, smaller when its longest word would otherwise be broken or when it is too high for its place.
 * With [maxLines], text that is too long even then ends in "…" (names).
 */
@Composable
fun WholeWordsText(
    text: String, maxSize: Float, color: Color = LocalContentColor.current, modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal, textAlign: TextAlign = TextAlign.Start, maxLines: Int = Int.MAX_VALUE
) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val smallest = smallestText(maxSize)
        val base = LocalTextStyle.current.merge(TextStyle(fontWeight = weight))
        val width = constraints.maxWidth
        val height = constraints.maxHeight // "infinite" on a page that scrolls
        val size = remember(text, width, height, maxLines, LocalDensity.current, base) {
            val words = text.split(' ')
            generateSequence(maxSize) { it - 0.5f }.takeWhile { it > smallest }
                .firstOrNull { s ->
                    val style = base.copy(fontSize = s.sp, lineHeight = (s * LINE_HEIGHT).sp)
                    words.all { measurer.measure(it, style, softWrap = false).size.width <= width } &&
                        measurer.measure(text, style, constraints = Constraints(maxWidth = width)).let { it.size.height <= height && it.lineCount <= maxLines }
                } ?: smallest
        }
        Text(text, fontSize = size.sp, lineHeight = (size * LINE_HEIGHT).sp, fontWeight = weight, color = color, textAlign = textAlign, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

private val TITLE_SIZES = listOf(45f, 40f, 36f, 32f, 28f, 26f, 24f, 22f, 20f, 18f, 16f, 14f, 12f, 10f, 8f)
private const val MIN_TITLE = 18f
private const val MIN_READABLE = 9f
private const val LINE_HEIGHT = 1.23f
