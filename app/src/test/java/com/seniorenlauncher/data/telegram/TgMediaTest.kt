package com.seniorenlauncher.data.telegram

import com.seniorenlauncher.CloseDatabase
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Which file is shown for the ways a picture arrives. Messages as TDLib 1.8.65 describes them (td_api.tl). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TgMediaTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()

    private fun file(id: Int, size: Long = 1000) = """{"@type":"file","id":$id,"size":$size,"expected_size":$size,"local":{"@type":"localFile","path":"","is_downloading_completed":false}}"""
    private fun thumb(id: Int, format: String = "Jpeg") = """"thumbnail":{"@type":"thumbnail","format":{"@type":"thumbnailFormat$format"},"width":320,"height":240,"file":${file(id)}}"""
    private fun photo(vararg widths: Int) = """{"@type":"photo","sizes":[${widths.withIndex().joinToString(",") { (i, w) -> """{"@type":"photoSize","type":"x","width":$w,"height":$w,"photo":${file(10 + i)}}""" }}]}"""
    private val caption = """"caption":{"@type":"formattedText","text":"Hello"}"""

    private fun picture(json: String) = TgMedia.pictureOf(JSONObject(json))
    private fun check(kind: TgMedia.Kind, fileId: Int, json: String) {
        val p = picture(json)!!
        assertEquals(kind, p.kind)
        assertEquals(fileId, p.file!!.getInt("id"))
    }

    @Test fun aPhotoInAboutTheScreensWidth() {
        check(TgMedia.Kind.PHOTO, 11, """{"@type":"messagePhoto","photo":${photo(320, 800, 2560)},$caption}""")
        check(TgMedia.Kind.PHOTO, 10, """{"@type":"messagePhoto","photo":${photo(90)},$caption}""")
        assertEquals("Hello", picture("""{"@type":"messagePhoto","photo":${photo(800)},$caption}""")!!.caption)
    }

    @Test fun aPictureSentAsAFile() {
        fun document(mime: String, size: Long, thumb: String = thumb(2)) =
            """{"@type":"messageDocument",$caption,"document":{"@type":"document","file_name":"a","mime_type":"$mime",$thumb,"document":${file(1, size)}}}"""
        check(TgMedia.Kind.PHOTO, 1, document("image/jpeg", 3_000_000))
        check(TgMedia.Kind.PHOTO, 1, document("image/heic", 3_000_000))
        check(TgMedia.Kind.PHOTO, 2, document("image/png", 60_000_000))
        check(TgMedia.Kind.PHOTO, 2, document("image/tiff", 1000))
        assertNull("no preview", picture(document("image/tiff", 1000, """"x":0""")))
        assertNull("not a picture", picture(document("application/pdf", 1000)))
    }

    @Test fun stickersGifsAndVideosShowAStill() {
        fun sticker(format: String, thumb: String) = """{"@type":"messageSticker","sticker":{"@type":"sticker","emoji":"👍","format":{"@type":"stickerFormat$format"},$thumb,"sticker":${file(1)}}}"""
        check(TgMedia.Kind.STICKER, 1, sticker("Webp", thumb(2, "Webp")))
        check(TgMedia.Kind.STICKER, 2, sticker("Tgs", thumb(2, "Webp")))
        assertNull("a moving preview", picture(sticker("Webm", thumb(2, "Webm"))))
        check(TgMedia.Kind.VIDEO, 2, """{"@type":"messageAnimation","animation":{"@type":"animation",${thumb(2)},"animation":${file(1)}},$caption}""")
        check(TgMedia.Kind.VIDEO, 2, """{"@type":"messageVideo","video":{"@type":"video",${thumb(2)},"video":${file(1)}},$caption}""")
        check(TgMedia.Kind.VIDEO, 10, """{"@type":"messageVideo","cover":${photo(800)},"video":{"@type":"video",${thumb(2)},"video":${file(1)}},$caption}""")
        check(TgMedia.Kind.VIDEO, 2, """{"@type":"messageVideoNote","video_note":{"@type":"videoNote",${thumb(2)},"video":${file(1)}}}""")
    }

    @Test fun videosCanBePlayed() {
        fun video(json: String) = picture(json)!!.video?.getInt("id")
        assertEquals(1, video("""{"@type":"messageVideo","video":{"@type":"video",${thumb(2)},"video":${file(1)}},$caption}"""))
        assertEquals(1, video("""{"@type":"messageVideoNote","video_note":{"@type":"videoNote",${thumb(2)},"video":${file(1)}}}"""))
        fun animation(mime: String) = """{"@type":"messageAnimation","animation":{"@type":"animation","mime_type":"$mime",${thumb(2)},"animation":${file(1)}},$caption}"""
        assertEquals(1, video(animation("video/mp4")))
        assertNull("a real GIF file", video(animation("image/gif")))
        assertEquals("sent as a file", 1, video("""{"@type":"messageDocument",$caption,"document":{"@type":"document","mime_type":"video/mp4","document":${file(1)}}}"""))
        val noStill = picture("""{"@type":"messageVideo","video":{"@type":"video","video":${file(1)}},$caption}""")!!
        assertNull(noStill.file)
        assertEquals(1, noStill.video!!.getInt("id"))
        assertNull("a photo", video("""{"@type":"messagePhoto","photo":${photo(800)},$caption}"""))
    }

    @Test fun messagesWithoutAPicture() {
        assertNull(TgMedia.pictureOf(null))
        assertNull(picture("""{"@type":"messageVoiceNote"}"""))
        assertNull(picture("""{"@type":"messageVideo","video":{"@type":"video"},$caption}"""))
        assertNull(picture("""{"@type":"messagePhoto",$caption}"""))
    }

    @Test fun onlyACompleteFileHasAPath() {
        fun f(path: String, done: Boolean) = JSONObject("""{"id":1,"local":{"path":"$path","is_downloading_completed":$done}}""")
        assertEquals("/a.jpg", TgMedia.localPath(f("/a.jpg", true)))
        assertNull(TgMedia.localPath(f("/a.jpg", false)))
        assertNull(TgMedia.localPath(f("", true)))
        assertNull(TgMedia.localPath(JSONObject("""{"@type":"error","message":"x"}""")))
    }

    /** inputMessagePhoto photo:inputPhoto; inputPhoto photo:InputFile. Anything else: "InputFile is not specified". */
    @Test fun aPhotoIsSentAsTdlibWantsIt() {
        val photo = TgMedia.photoMessage("/a.jpg").getJSONObject("photo")
        assertEquals("inputPhoto", photo.getString("@type"))
        assertEquals("inputFileLocal", photo.getJSONObject("photo").getString("@type"))
        assertEquals("/a.jpg", photo.getJSONObject("photo").getString("path"))
    }
}
