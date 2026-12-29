# Ideas

Feature requests and ideas that are not built yet.

## Home screen

### Lock the home screen

Add an option to lock the home screen so that no tiles can be added, removed or
moved. It should be protected by a password or PIN, so the senior (or someone
else) cannot change the layout by accident. Unlocking it would ask for the PIN.

Today, long-pressing a tile (move, replace, remove) and the "+" tile work without
the PIN, so the senior can put any app on Home, including Android's settings.

PR #6 (rejected) asked for the PIN on every long-press and on "+". Things to avoid,
learned from it:

- An accidental long-press put the senior in front of a PIN dialog titled
  "Protected settings".
- The wrong-PIN counter is shared with the settings tile. After 5 wrong tries the
  keypad waits 30 s, doubling up to 15 minutes, so a senior poking at the dialog
  could lock the helper out of Settings.
- Every tile touched needed the PIN again.
- Phones still on the factory PIN got no protection.
- The "+" tile stayed visible, though it only led to a PIN prompt.

Options:

**A. A "Lock Home" switch.**
- A setting in Settings, also switchable from Nanny with a command such as
  `#HOME_SLOT ON/OFF` (like `#SOS_BALK`).
- While locked: "+" is hidden, long-press does nothing (or shows "Your helper
  locked Home"), and the layout is changed only in Settings.
- Good: the senior never sees a PIN prompt, there's no lockout risk, and the
  helper can lock or unlock remotely.
- Cost: Settings needs "add app" and "reorder" (today it only has visibility
  toggles); also Nanny, 8 locales and the admin docs.

**B. Edit mode with one PIN.**
- Long-press asks for the PIN once. Home then enters an edit mode: "+" appears,
  with a "Done ✓" bar at the bottom.
- Edit mode ends on Done, when the screen turns off, or after 2 minutes
  without a touch.
- Good: one PIN for a whole rearrangement, and "+" shows only while editing.
- Bad: an accidental long-press still shows the PIN prompt.

**C. A + B together (preferred).**
- The lock switch decides whether long-press does anything at all.
- Settings gets an "Arrange Home" button that returns to Home in edit mode.
  The PIN was already typed to open Settings, so it isn't asked again.
- While Home is unlocked, it behaves as it does today.

None of these is a full kiosk lock: the senior can still pull down the
notification shade and reach Android's settings from the quick-settings gear.
Blocking that needs device-owner or lock-task mode, a much larger step.

### Contacts as tiles on a page

Allow placing contacts directly on one of the home screen pages. Tapping a
contact tile starts a call to that person right away, with no extra screens.

### Battery in words

Say how the battery is instead of a small icon only: "Please charge" in red (20%
or less), "Charging" in blue with a bolt, "Full" in green. Someone who doesn't
know the icon still knows what to do.

- Today: `BatteryGauge` in `home/HomeComponents.kt`, a coloured icon without text.
- The header is narrow, and at text size 36 it has two rows: show the words only
  when there is something to say (low, charging, full).
- From SeniorPhone (github.com/SeniorPhoneKit, Apache 2.0).

## Touch

### Ignore taps on a screen that just opened

A senior who taps twice, or keeps tapping, hits whatever appears under the
finger: hanging up a call, or stopping an alarm that has just begun. Ignore taps
for the first 0.7 s of a new screen.

- Most useful on the alarm, call and fall screens. The Answer and Decline buttons
  should always take a normal tap.
- The volume buttons still work at once on an alarm.
- From SeniorPhone (`Ui.TOUCH_GUARD_MS`).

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

### Time and date the way the region writes them

Times and dates should look the way people write them where the senior lives:
"2:05 PM, Tuesday, December 29" in Canada and the US, "14:05, dinsdag 29
december" in the Netherlands.

- Done already: the clock on the launcher's screens follows the phone's
  12/24-hour setting, which by default goes by the region (`util/Clock.kt`).
- Dates always put the day first (`"EEEE d MMMM"` on Home, in the calendar and
  in the medication log): "TUESDAY 29 DECEMBER" also in the US.
  `DateFormat.getBestDateTimePattern` gives the right order per language and
  region.
- Replies to remote commands (`#WEKKER`, `#AGENDA_VANDAAG`) are always 24-hour,
  and Nanny asks for "HH:MM" and "DD-MM". Nanny could show and ask for times its
  own phone's way and still send 24-hour: the commands themselves must not
  change, and Nanny recognises agenda lines by their "14:00:".
- The region can differ from the language: English in Canada, Russian in Germany.
  Offer a choice in Settings only if following the phone is not enough.

## Small screens

### Compact layouts for small phones

Planned next. On a small phone (reported in discussion #9: Honor A7, 720x1440, Android 8)
many screens are too big or cut off: titles on three lines, buttons with one letter per
line, Settings switches that cover their text. Home, the screen headers and the PIN
screens already adapt.

- Go screen by screen, starting with the ones the senior uses most: Phone (dialer,
  recents, contacts), Messages, then Settings, Weather, Medication, Calendar, Alarm, Notes.
- Compact only when space is short: decide from the available width and height
  (`BoxWithConstraints`), not from the phone model. Large text counts too, since the
  text-size setting scales the whole layout. Large phones keep their big buttons.
- Buttons stay at least 56dp, and a label never breaks in the middle of a word.
- Settings: the text of a row in `weight(1f)`, the switch next to it, never over it.
- The studioimmaginario-ship-it fork has compact versions to learn from (branches
  `feature/contacts-screen` and `feature/compact-screens`). They are always compact and
  depend on that fork's other changes, so take the ideas rather than the commits.
- Check at 360x720dp with the text size at 18, 24 and 36, and in German and Russian
  (long words).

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

### Missed calls: "New", and one row per person

The senior should see at a glance who called and hasn't been called back.

- Mark missed calls that haven't been looked at yet as "New".
- One row per person with the number of calls, not a row for every call, and only
  the last 30 days.
- Tapping a row opens the person, with a big Call button. Today a tap in Recents
  calls at once, so a wrong tap calls someone.
- Today: `fetchCallLog` and `CallLogItem` in `PhoneScreen.kt`.
- From SeniorPhone.

## Safety

### Switch the battery SMS from a distance

The SOS contacts now get a message when the battery is low (`util/BatteryCare.kt`),
but only Settings on the phone itself can turn that on or off. A command such as
`#ACCU ON/OFF`, and a switch for it in Nanny, would save a visit.

## Speech

### Talking clock

Tap the clock on the home screen to hear the time, today's missed calls ("two
missed calls, the last from Anna twenty minutes ago") and a one-line forecast.
For someone who sees poorly.

- Tapping the clock now opens the big clock (`BigClockDialog` in
  `home/HomeComponents.kt`): it could speak when it opens, or have a button.
- Text-to-speech is already used in `AlarmTriggerScreen`, `WeatherScreen` and
  `CalendarScreen`, in the app language (`LocaleHelper.ttsTag`). Say the time
  the phone's way (12/24-hour, `util/Clock.kt`).
- Missed calls: only `CallLog.Calls.TYPE == MISSED_TYPE` from the last day. The
  Darkaxt fork first read the newest call-log row, which is often a call the
  senior made, and announced it as one they had received.
- Say "no missed calls" out loud too: silence can't be told apart from a tap
  that did nothing.
- From the Darkaxt fork, branch `cover-and-voice` (`util/Speaker.kt`,
  `service/MissedCalls.kt`, `weather/WeatherToday.kt`).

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

### A "Louder" button during a call

The call screen has only Speaker and Hang up. For someone hard of hearing, a big
"Louder" button that raises the call volume a step with each tap, and says when it
is at its loudest.

- `AudioManager.adjustStreamVolume(STREAM_VOICE_CALL, ...)`; also on the Telegram
  call screen.
- The buttons must still fit without scrolling on a small phone.
- From SeniorPhone.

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

### Fall detection settings

Turn fall detection on or off from Nanny, and set how long the senior has to
say "I'm fine" before the SOS contacts are told.

- The launcher has fall detection (`service/FallDetectionService.kt`, setting
  `fallDetectionEnabled`), but no remote command for it. It needs one, for
  example `#VAL ON/OFF` and `#VAL 30` for the seconds.
- Report in `#STATUS` whether it is on and really running: without its
  permissions the service stops by itself.
- Until the phone has reported it, show "unknown" in Nanny, never "off".
- From the Darkaxt fork of Nanny (`ui/SafetyScreen.kt` on `cover-and-voice`).

### A dash for media volume and brightness

Nanny's settings screen always starts with media volume "0/10" and brightness
"5/10" (`SeniorState`: `mediaVolumeLevel = 0`, `brightnessLevel = 5`). The
senior's phone never reports either, so a caregiver reads made-up values.

- Show "—" until the value is known, as battery and ring volume do.
- `#STATUS` only has the ring volume. To show real values, the launcher would
  have to report these two as well, and Nanny read them.
- The text size slider has the same problem: it always starts at 3.
