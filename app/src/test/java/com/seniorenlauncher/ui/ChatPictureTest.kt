package com.seniorenlauncher.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.SmsMessage
import com.seniorenlauncher.ui.screens.MessageBubble
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** A picture in a chat: downloading, shown, and not readable. */
class ChatPictureTest : UiTest() {
    private fun message(path: String?, loading: Boolean = false, body: String = "") =
        SmsMessage(1, "tg-1", body, 0, isSent = false, isRead = true, imagePath = path, imageLoading = loading)

    private fun show(vararg m: SmsMessage) {
        lang("en")
        rule.setContent { SeniorenLauncherTheme { Column { m.forEach { MessageBubble(it, 1f) } } } }
        rule.waitForIdle()
    }

    @Test fun aDownloadedPictureIsShownAndOneOnItsWayHasAPlaceholder() {
        val png = File(rule.activity.cacheDir, "p.png")
        val bitmap = Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF22AA44.toInt()) }
        png.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        show(message(png.path), message(null, loading = true))
        fun heights() = rule.onAllNodesWithContentDescription(i18n(R.string.tg_photo_caption_none)).fetchSemanticsNodes().map { it.size.height }
        rule.waitUntil(10_000) { heights().size == 2 && heights().all { it > 0 } }
        shot("chat-pictures")
        rule.onNodeWithText(i18n(R.string.tg_media)).assertDoesNotExist()
    }

    @Test fun aFileThatIsNoPictureSaysSo() {
        val bad = File(rule.activity.cacheDir, "bad.jpg").apply { writeText("not a picture") }
        show(message(bad.path, body = "Look!"))
        rule.waitUntil(10_000) { rule.onAllNodesWithContentDescription(i18n(R.string.tg_photo_caption_none)).fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Look! " + i18n(R.string.tg_media)).assertExists()
        assertTrue(bad.exists())
    }
}
