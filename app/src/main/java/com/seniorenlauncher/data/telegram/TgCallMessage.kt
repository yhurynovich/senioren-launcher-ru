package com.seniorenlauncher.data.telegram

import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n
import org.json.JSONObject

/** Telegram puts a message in the chat for every call; this says in words what became of it. */
internal object TgCallMessage {
    /** "📞 Outgoing call, 0:07", "📞 Missed call"... for the content of a "messageCall". */
    fun text(content: JSONObject, outgoing: Boolean): String {
        val icon = if (content.optBoolean("is_video")) "📹 " else "📞 "
        val seconds = content.optInt("duration")
        return icon + when (content.optJSONObject("discard_reason")?.optString("@type")) {
            // The same words as on the call screen.
            "callDiscardReasonMissed" -> i18n(if (outgoing) R.string.tgc_no_answer else R.string.tg_call_missed)
            "callDiscardReasonDeclined" -> i18n(if (outgoing) R.string.tgc_busy else R.string.tgc_declined)
            else -> i18n(if (outgoing) R.string.tg_call_outgoing else R.string.tg_call_incoming) +
                if (seconds > 0) ", %d:%02d".format(seconds / 60, seconds % 60) else ""
        }
    }
}
