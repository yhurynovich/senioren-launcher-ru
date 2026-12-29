package com.seniorenlauncher.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.SmsMessage
import com.seniorenlauncher.data.telegram.VideoLoad
import com.seniorenlauncher.ui.screens.ChatMedia
import com.seniorenlauncher.ui.screens.MessageBubble
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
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

    private fun png(name: String, width: Int, height: Int) = File(rule.activity.cacheDir, name).also { f ->
        val b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF22AA44.toInt()) }
        f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }.path

    @Test fun aPictureIsShownWholeInItsOwnShape() {
        show(message(png("wide.png", 600, 200)), message(png("tall.png", 200, 500)))
        fun shapes() = rule.onAllNodesWithContentDescription(i18n(R.string.tg_photo_caption_none), useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.size.width.toFloat() / it.size.height }
        rule.waitUntil(10_000) { shapes().let { it.size == 2 && it[0] > 2 && it[1] < 1 } }
        shot("chat-picture-shapes")
        assertEquals(3f, shapes()[0], 0.05f)
        assertEquals(0.4f, shapes()[1], 0.02f)
    }

    @Test fun aVideoIsDownloadedWhenItIsTapped() {
        lang("en")
        val load = MutableStateFlow<VideoLoad>(VideoLoad.Loading(0))
        val asked = mutableListOf<Int>()
        val video = message(null).copy(videoFileId = 7)
        rule.setContent { SeniorenLauncherTheme { ChatMedia(video, {}) { asked += it; load } } }
        rule.waitForIdle()
        assertEquals("not before the tap", emptyList<Int>(), asked)
        rule.onNodeWithContentDescription(i18n(R.string.tg_play_video), useUnmergedTree = true).performClick()
        rule.onNodeWithText(i18n(R.string.tg_video_loading, 0)).assertExists()
        assertEquals(listOf(7), asked)
        load.value = VideoLoad.Loading(40)
        rule.onNodeWithText(i18n(R.string.tg_video_loading, 40)).assertExists()
        load.value = VideoLoad.Failed
        rule.onNodeWithText(i18n(R.string.tg_video_failed)).assertExists()
        rule.onNodeWithText(i18n(R.string.sluiten)).performClick()
        rule.onNodeWithText(i18n(R.string.tg_video_failed)).assertDoesNotExist()
    }

    @Test fun aFileThatIsNoPictureSaysSo() {
        val bad = File(rule.activity.cacheDir, "bad.jpg").apply { writeText("not a picture") }
        show(message(bad.path, body = "Look!"))
        rule.waitUntil(10_000) { rule.onAllNodesWithContentDescription(i18n(R.string.tg_photo_caption_none)).fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Look! " + i18n(R.string.tg_media)).assertExists()
        assertTrue(bad.exists())
    }
}
