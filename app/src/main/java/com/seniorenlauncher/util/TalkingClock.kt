package com.seniorenlauncher.util

import android.content.Context
import android.provider.CallLog
import android.speech.tts.TextToSpeech
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.WeatherData
import java.util.Date

/** What the phone says when the clock on Home is tapped: the time, the missed calls of the last day and the weather. */
object TalkingClock {
    /** [calls]: of the last day, the newest first; null when the launcher may not read them. */
    fun text(now: Date, calls: List<CallLogEntry>?, weather: WeatherData?): String {
        val said = mutableListOf(i18n(R.string.clock_say_time, Clock.format(now)))
        if (calls != null) {
            // Only calls that were really missed: the newest row is often a call the senior made.
            val missed = calls.filter { it.type == CallLog.Calls.MISSED_TYPE }
            said += missed.firstOrNull()?.let { last ->
                val who = last.name?.takeIf { it.isNotBlank() } ?: i18n(R.string.call_hidden_number)
                i18n(R.string.clock_say_missed, missed.size, who, Dates.recent(last.date, now.time))
            } ?: i18n(R.string.clock_say_no_missed) // out loud too: silence is like a tap that did nothing
        }
        if (weather != null) {
            val max = maxOf(weather.forecast.firstOrNull()?.maxTemp ?: weather.temp, weather.temp)
            said += i18n(R.string.clock_say_weather, weather.condition, Math.round(weather.temp).toInt(), Math.round(max).toInt())
        }
        return said.joinToString(" ")
    }

    /** Reads the calls: not on the main thread. */
    fun text(context: Context, weather: WeatherData?): String {
        val now = Date()
        return text(now, CallHistory.read(context, now.time - CallHistory.DAY), weather)
    }

    /** Says [text] in the app's language as soon as the voice is ready. The caller shuts it down. */
    fun say(context: Context, text: String): TextToSpeech {
        lateinit var tts: TextToSpeech
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Str.locale()
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "clock")
            }
        }
        return tts
    }
}
