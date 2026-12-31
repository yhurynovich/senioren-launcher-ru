package com.seniorenlauncher.data.telegram

import org.json.JSONArray
import org.json.JSONObject

/**
 * Finds the picture in a Telegram message. Family sends pictures in many ways: as a photo, as a file
 * ("without compression"), as a sticker, a GIF or a video; of the last two we show a still, and the video
 * itself when it is tapped.
 */
internal object TgMedia {
    enum class Kind { PHOTO, STICKER, VIDEO }

    /**
     * [file] is TDLib's file object to download and show; [video] the one to play. A video can come without a
     * still, everything else always has a [file].
     */
    class Picture(val kind: Kind, val file: JSONObject?, val caption: String, val emoji: String = "", val video: JSONObject? = null)

    /** Larger files (camera originals) are shown by their small preview. */
    private const val MAX_BYTES = 20L * 1024 * 1024
    private val IMAGE_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif", "image/bmp", "image/heic", "image/heif")
    private val STILL_FORMATS = setOf("thumbnailFormatJpeg", "thumbnailFormatPng", "thumbnailFormatWebp", "thumbnailFormatGif")

    /** A photo to send, from a local file. TDLib wants the file inside an inputPhoto, or it refuses the message. */
    fun photoMessage(path: String): JSONObject {
        fun obj(type: String) = JSONObject().put("@type", type)
        return obj("inputMessagePhoto")
            .put("photo", obj("inputPhoto").put("photo", obj("inputFileLocal").put("path", path)).put("width", 0).put("height", 0))
            .put("caption", obj("formattedText").put("text", ""))
    }

    /** The picture to show for a message's content, or null when it has none. */
    fun pictureOf(content: JSONObject?): Picture? {
        if (content == null) return null
        val caption = content.optJSONObject("caption")?.optString("text").orEmpty()
        return when (content.optString("@type")) {
            "messagePhoto" -> photo(content.optJSONObject("photo"))?.let { Picture(Kind.PHOTO, it, caption) }
            "messageDocument" -> {
                val d = content.optJSONObject("document") ?: return null
                val file = d.optJSONObject("document")
                if (d.optString("mime_type").startsWith("video/")) return video(still(d), file, caption)
                if (!d.optString("mime_type").startsWith("image/")) return null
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
            "messageAnimation" -> content.optJSONObject("animation")?.let { a ->
                // Nearly always sent as a video; a real GIF file can't be played.
                video(still(a), a.optJSONObject("animation")?.takeIf { a.optString("mime_type").startsWith("video/") }, caption)
            }
            "messageVideo" -> content.optJSONObject("video")?.let { v ->
                video(photo(content.optJSONObject("cover")) ?: still(v), v.optJSONObject("video"), caption)
            }
            "messageVideoNote" -> content.optJSONObject("video_note")?.let { v -> video(still(v), v.optJSONObject("video"), "") }
            else -> null
        }
    }

    private fun video(still: JSONObject?, video: JSONObject?, caption: String): Picture? =
        if (still == null && video == null) null else Picture(Kind.VIDEO, still, caption, video = video)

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
