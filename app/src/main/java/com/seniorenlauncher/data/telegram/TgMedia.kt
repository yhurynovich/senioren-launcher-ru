package com.seniorenlauncher.data.telegram

import org.json.JSONArray
import org.json.JSONObject

/**
 * Finds the picture in a Telegram message. Family sends pictures in many ways: as a photo, as a file
 * ("without compression"), as a sticker, a GIF or a video; of the last two we show a still.
 */
internal object TgMedia {
    enum class Kind { PHOTO, STICKER, VIDEO }

    /** [file] is TDLib's file object to download and show. */
    class Picture(val kind: Kind, val file: JSONObject, val caption: String, val emoji: String = "")

    /** Larger files (camera originals) are shown by their small preview. */
    private const val MAX_BYTES = 20L * 1024 * 1024
    private val IMAGE_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif", "image/bmp", "image/heic", "image/heif")
    private val STILL_FORMATS = setOf("thumbnailFormatJpeg", "thumbnailFormatPng", "thumbnailFormatWebp", "thumbnailFormatGif")

    /** The picture to show for a message's content, or null when it has none. */
    fun pictureOf(content: JSONObject?): Picture? {
        if (content == null) return null
        val caption = content.optJSONObject("caption")?.optString("text").orEmpty()
        return when (content.optString("@type")) {
            "messagePhoto" -> photo(content.optJSONObject("photo"))?.let { Picture(Kind.PHOTO, it, caption) }
            "messageDocument" -> {
                val d = content.optJSONObject("document") ?: return null
                if (!d.optString("mime_type").startsWith("image/")) return null
                val file = d.optJSONObject("document")
                val showable = file != null && d.optString("mime_type") in IMAGE_MIMES &&
                    maxOf(file.optLong("size"), file.optLong("expected_size")) <= MAX_BYTES
                (if (showable) file else still(d))?.let { Picture(Kind.PHOTO, it, caption) }
            }
            "messageSticker" -> {
                val s = content.optJSONObject("sticker") ?: return null
                // Moving stickers (TGS, WebM): only their still preview can be shown.
                val file = if (s.optJSONObject("format")?.optString("@type") == "stickerFormatWebp") s.optJSONObject("sticker") else still(s)
                file?.let { Picture(Kind.STICKER, it, "", s.optString("emoji")) }
            }
            "messageAnimation" -> still(content.optJSONObject("animation"))?.let { Picture(Kind.VIDEO, it, caption) }
            "messageVideo" -> (photo(content.optJSONObject("cover")) ?: still(content.optJSONObject("video")))?.let { Picture(Kind.VIDEO, it, caption) }
            "messageVideoNote" -> still(content.optJSONObject("video_note"))?.let { Picture(Kind.VIDEO, it, "") }
            else -> null
        }
    }

    /** A size of about the screen's width. */
    private fun photo(photo: JSONObject?): JSONObject? {
        val sizes: JSONArray = photo?.optJSONArray("sizes") ?: return null
        val all = (0 until sizes.length()).mapNotNull { sizes.optJSONObject(it) }
        return (all.firstOrNull { it.optInt("width") in 600..1600 } ?: all.lastOrNull())?.optJSONObject("photo")
    }

    private fun still(media: JSONObject?): JSONObject? {
        val t = media?.optJSONObject("thumbnail") ?: return null
        return if (t.optJSONObject("format")?.optString("@type") in STILL_FORMATS) t.optJSONObject("file") else null
    }

    /** The file's path once it is completely on the phone. */
    fun localPath(file: JSONObject): String? =
        file.optJSONObject("local")?.takeIf { it.optBoolean("is_downloading_completed") }?.optString("path")?.takeIf { it.isNotBlank() }
}
