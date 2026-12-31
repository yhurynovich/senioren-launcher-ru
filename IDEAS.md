# Ideas

Feature requests and ideas that are not built yet.

## Home screen

### Battery in words

Say how the battery is instead of a small icon only: "Please charge" in red (20%
or less), "Charging" in blue with a bolt, "Full" in green. Someone who doesn't
know the icon still knows what to do.

- Today: `BatteryGauge` in `home/HomeComponents.kt`, a coloured icon without text.
- The header is narrow, and at text size 36 it has two rows: show the words only
  when there is something to say (low, charging, full).
- From SeniorPhone (github.com/SeniorPhoneKit, Apache 2.0).

## Touch

### Touch settings for trembling hands

For hands that shake or slide: a tap that moves a little is lost, and a brush
against the screen counts as a tap.

- "Ignore sliding": a finger that slides over a button still presses it.
- "Shortest press": 0 to 1000 ms, starting at about 100 to 150 ms; anything
  shorter is ignored.
- A test field in Settings that shows how long the last press took, so the helper
  can find the right value together with the senior.
- Not on the call screen. The number pad and the PIN pad only ignore sliding: they
  need fast taps.
- From SeniorPhone.

## Speech

### Voice commands

"Call Anna", "What time is it?": spoken to the phone and understood on the
phone itself (`SpeechRecognizer.createOnDeviceSpeechRecognizer`, Android 12+),
so no account and no internet are needed.

Notes from the Darkaxt fork, which did this in Spanish:

- The on-device recogniser gives the words only as partial results, then ends
  with an empty final result and `ERROR_NO_MATCH`. Keep the last non-empty
  partial (with `android.speech.extra.UNSTABLE_TEXT`) and act on it: an app that
  reads only `onResults` never hears anything.
- It ignores the `EXTRA_SPEECH_INPUT_*` silence lengths (it stopped 0.9 s after
  the speech began).
- Needs `RECORD_AUDIO` (already there for Telegram calls) and a `<queries>`
  entry for `android.speech.RecognitionService`.
- Don't listen while the phone is speaking its prompt: open the microphone when
  text-to-speech reports it is done, with a fallback after a few seconds.
- Show and say every answer, with a colour for each state (listening, acting,
  failed). Match names against the launcher's contacts with a pure, tested
  parser.
- Code on that branch: `voice/VoiceListener.kt`, `voice/VoiceCommand.kt`,
  `VoiceCommandParserTest.kt`.

## Calls

### WhatsApp video call button

For families who use WhatsApp rather than Telegram: a "Video call" button on a
contact that starts a WhatsApp video call.

- WhatsApp adds rows to the phone's contacts for each number it knows (mimetype
  `vnd.android.cursor.item/vnd.com.whatsapp.video.call`, and `...voip.call` for
  voice). `ACTION_VIEW` on that row, addressed to WhatsApp, places the call.
- Show the button only when such a row exists, or dimmed with a short reason,
  so a tap never does nothing.
- Works like `util/TelegramCalls.kt`, which uses Telegram's contact rows.
- From the Darkaxt fork (`util/WhatsAppActions.kt` on `cover-and-voice`).
