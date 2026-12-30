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

## Settings

### Save and load the settings as a file

For a new phone, or to set up a second one the same way: save all settings to a
file, and load them again.

- Android's own file picker (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`), so
  no storage permission. JSON with a version number.
- Ask before replacing the current settings.
- Never put the PIN in the file. Leave out what belongs to one phone (its own
  number, the Telegram sign-in).
- Afterwards, list what could not be restored, such as an app on Home that isn't
  installed here.
- Decide whether contacts, medication and alarms go along: useful, but private.
- From SeniorPhone.

### Search in the settings

Settings is one long page with nine groups and about 25 rows. A helper who looks
for one of them has to scroll past all of it, on a phone with very large text.

- A search field at the top of Settings: type a word, and only the rows that
  match stay, still under their group's title. Clearing it shows everything again.
- Search the row's name, its group and the explanation under it, without looking
  at capitals or accents ("telefono" finds "teléfono").
- Extra search words per setting, in all languages, because people use other
  words than the label: "font" or "letters" for the text size, "spam" for the
  anti-scam filter, "ringtone" for the ring volume.
- Also find what is one step further: SOS contacts, medical info, Advanced
  settings, changing the PIN.
- The rows are written straight into `SettingsScreen.kt` now. They first have to
  become a list with a name, search words and content per setting; then a test can
  check that every setting can be found in every language.
- Nothing found: say so, and offer to show all settings.

## Notifications

### Notification history

Keep a list of the notifications that came in, so the senior (or a helper)
can see later what they missed, also after a notification was swiped away
by accident or cleared with `#NOTIFICATIES_WEG`.

- Something to start from: `service/NotificationListener.kt` already sees
  every notification posted and removed, but only counts them (for the
  badges on the home tiles); nothing is kept.
- Show it as a simple screen: newest first, app name, sender, time, and a
  big "Open" button that does what the notification would have done.
- Keep it short (a few days, or the last 50) and on the phone only. Message
  texts are private: decide whether to keep the text, or only "a message
  from X".
- Android has its own notification history (Settings > Notifications), but
  it is hard to find and off by default.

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

### The number pad suggests the contact

While a number is typed, show whose it is as soon as only one contact fits (from 4
digits on). A tap fills in the rest.

- Today the pad names only favourites, and only for a complete number
  (`matchedContact` in `PhoneScreen.kt`).
- Compare the number with and without the country code (`util/PhoneMatch.kt`).
- From SeniorPhone.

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

## Nanny (caregiver app)

### Several seniors' phones (profiles)

The Nanny app looks after one phone: `SeniorState` has one `phoneNumber`, one
`pin`, one `channel` (SMS or Telegram) and the last status (battery, volume,
location...). A helper who looks after both parents, or two grandparents, has
to change the number and PIN every time.

- A profile for each senior's phone: a name (and photo), its own number, PIN,
  channel and last status.
- A switcher at the top of every screen ("Mum" / "Dad"), with the current one
  always shown, so a command never goes to the wrong phone.
- Replies: find the profile by the sender's number (SMS) or Telegram chat and
  update that one, also when another one is on screen. Notifications (🆘, PIN
  changed) name the senior.
- On update, the current settings become the first profile.
- Maybe an overview of all phones: battery and when each last answered.

### Contacts tab: manage the senior's lists from a distance

A tab in Nanny with what is on the senior's phone, to change without visiting:

- Contacts: see, add, change, remove and reorder them, choose who gets the SOS,
  and set a photo.
- Alarms: see and remove them (today they can only be added and listed).
- Blocked numbers: see them and unblock (today a number can only be blocked).

Needs new launcher commands. Today there are `#CONTACT` (add) and
`#VERWIJDER_CONTACT` (remove), `#BLOKKEER`, `#WEKKER` and `#WEKKERS_LIJST`.

- Lists need a reply that Nanny can read in any language, with an id for each
  entry: two contacts can share a name or a number.
- A long list takes several SMS, and the launcher runs at most 20 commands an
  hour. Photos can't go by SMS at all, so they need Telegram.
- Removing something, or changing who gets the SOS, should ask first.
- From the Darkaxt fork of Nanny (branch `cover-and-voice`), which does this
  through its own server.
