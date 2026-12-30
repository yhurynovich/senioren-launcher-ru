package com.seniorenlauncher.ui

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelProvider
import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.service.RadioService
import com.seniorenlauncher.ui.components.TAP_GUARD_MS
import com.seniorenlauncher.ui.screens.RadioViewModel
import com.seniorenlauncher.ui.screens.SettingsViewModel
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.Str
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Base for the screen tests: real screens on a simulated small phone (360x720 dp, Android 14), no
 * device needed. They run with the unit tests: `gradlew :app:testDebugUnitTest`.
 * [shot] saves what a screen looks like to `app/build/ui-shots`.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xhdpi")
abstract class UiTest(context: CoroutineContext = EmptyCoroutineContext) {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<ComponentActivity>(context)

    protected fun lang(code: String) {
        LocaleHelper.save(LauncherApp.instance, code)
        Str.refresh(LauncherApp.instance)
    }

    protected fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) } // captureToImage() hangs here
        val dir = File(System.getProperty("uiShots") ?: return).apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Taps like a person: a screen that just opened ignores taps for a moment (see TapGuard). */
    protected fun SemanticsNodeInteraction.tap() {
        aMoment()
        performClick()
    }

    protected fun aMoment() = rule.mainClock.advanceTimeBy(TAP_GUARD_MS)

    protected fun homeButton() = rule.onNodeWithContentDescription(i18n(R.string.terug_naar_start))
    protected fun backButtons() = rule.onAllNodesWithContentDescription(i18n(R.string.terug))
    protected fun backCount() = backButtons().fetchSemanticsNodes().size

    /** Android's own Back (button or gesture). */
    protected fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    /** Services that can't start here; without this, binding returns null and Media3 and Room crash. */
    protected fun noServices() {
        val app = LauncherApp.instance
        shadowOf(app).declareComponentUnbindable(ComponentName(app, RadioService::class.java))
        shadowOf(app).declareComponentUnbindable(ComponentName(app, "androidx.room.MultiInstanceInvalidationService"))
    }

    /**
     * The settings as on a new phone. Their file outlives a test, so without this a test could find Home empty
     * because of the one before it; which one that is differs per computer.
     */
    protected fun freshSettings() {
        noServices()
        kotlinx.coroutines.runBlocking {
            val r = LauncherApp.instance.settingsRepository
            val new = com.seniorenlauncher.data.model.AppSettings()
            r.updateSettings { new.copy(language = it.language) }
            r.setAppMappings(emptyMap())
        }
    }

    /** The whole launcher, from Home; with [sms] it opens on the chat with that number. */
    protected fun launcher(sms: String? = null) {
        lang("en")
        freshSettings()
        val models = ViewModelProvider(rule.activity)
        val settings = models[SettingsViewModel::class.java]
        val radio = models[RadioViewModel::class.java]
        val address = mutableStateOf(sms)
        rule.setContent {
            SeniorenLauncherTheme {
                AppNavigation(settings, radio, initialSmsAddress = address.value, onNavigatedToSms = { address.value = null })
            }
        }
        rule.waitForIdle()
    }

    protected fun onHome() = rule.onAllNodesWithText("SOS HELP NEEDED").fetchSemanticsNodes().isNotEmpty() &&
        rule.onAllNodesWithContentDescription(i18n(R.string.terug_naar_start)).fetchSemanticsNodes().isEmpty()

    /** Lines end between words, and nothing is cut off. */
    protected fun assertWordsWhole(node: SemanticsNodeInteraction) {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        val layout = results.first()
        val text = layout.layoutInput.text.text
        for (line in 0 until layout.lineCount - 1) {
            val end = layout.getLineEnd(line)
            assertTrue("\"$text\" breaks inside a word at $end", text[end - 1].isWhitespace())
        }
        // Measured here, because hasVisualOverflow is also true for text that fits (rounding, short lines).
        val last = layout.lineCount - 1
        val widest = (0..last).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
        val cut = widest > layout.layoutInput.constraints.maxWidth || layout.isLineEllipsized(last) || layout.multiParagraph.didExceedMaxLines
        assertFalse("\"$text\" is cut off", cut || layout.getLineEnd(last) < text.length)
    }

    /** Entirely inside the screen's width. */
    protected fun assertInWidth(node: SemanticsNodeInteraction) {
        val b = node.fetchSemanticsNode().boundsInRoot
        val width = rule.activity.window.decorView.width
        assertTrue("$b in 0..$width", b.left >= 0 && b.right <= width && b.width > 0)
    }
}
