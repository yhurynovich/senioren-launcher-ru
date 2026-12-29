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

## Safety

### Tell the SOS contacts when the battery is low

`receiver/BatteryReceiver.kt` is registered for `BATTERY_LOW` but does
nothing yet (a placeholder: `/* SMS versturen naar SOS-contacten */`, the same
in the original app). A phone that dies unnoticed can't send an SOS or ring.

- Android 8+ may never deliver `BATTERY_LOW` to a receiver declared in the
  manifest. Check the level from something that already runs (the Telegram
  keep-alive or step counter service, or a periodic WorkManager job) instead.
- Send once per discharge (for example at 15%), and again only after the
  phone was charged. Say the level and that the phone needs charging.
- SMS, or Telegram without a SIM, as for SOS, but without the 🆘 marker: it
  must not sound the caregiver alarm.
- Make it a setting (on by default?) and maybe a `#ACCU AAN/UIT` command.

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

## Languages

### Spanish

The app has Dutch (default), English, Russian, German, French, Turkish,
Arabic and Italian. Two forks of the original app have Spanish: Darkaxt (Spain; its
`values/strings.xml` is Spanish) and amarocardenasm (Chile). Both translated
the original app's much smaller set of texts, so their files can't be copied
in, but they show the wording.

- Add `values-es` for every `strings*.xml` file.
- Add Spanish to the language list (`LocaleHelper`, Settings, setup wizard).
- Spanish names for the remote commands in `remote/CommandAliases.kt`, as there
  are English and French ones (`#DONDE` for `#WAAR`...), and in the command lists.
- The docs: at least COMMANDS and the caregiver guide.
- Emergency numbers: `emergencyNumber()` gives 911 in North America and 112
  elsewhere. Spain is 112; Latin America differs (Chile: 131 ambulance,
  133 police).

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
