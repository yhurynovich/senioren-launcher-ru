# 📖 Guide for Caregivers & Family

**🌐 Language:** **English** · [Русский](DOCS_ADMIN_RU.md) · [Nederlands](DOCS_BEHEERDER_NL.md) · [Español](DOCS_ADMIN_ES.md)

Welcome to the Senioren Launcher. This guide is meant for family members, caregivers and administrators. The launcher is fully prepared for **Android 16 (Baklava)** and complies with strict European privacy legislation (**GDPR**).

---

## 🛠️ 0. First installation (setup wizard)
1.  **Choose the language:** the very first screen asks for the language (Русский, Nederlands, ...). Russian is the default. You can change it later in *Settings*.
2.  **Accept the privacy statement.**
3.  **Choose a role:** *I am the caregiver* (technical setup) or *I am the user* (the senior's personal choices). Both buttons set up this same launcher; your own phone needs the separate [Senioren Launcher Nanny](https://github.com/yhurynovich/senioren-launcher-nanny) app.
4.  **Caregiver steps:** permissions (including the microphone, for Telegram calls), system permissions, **Tidy up**, default apps (Home, Phone, SMS), **extras** (optional, see below), main contacts (up to 4, they become favourites and SOS contacts), fall detection, PIN code and remote support.
5.  **Hand the phone to the senior,** who chooses the text size and the colours.

**System permissions (step 2)** — turn every row green; tapping a row opens the right Android page:
- notification access, **Allow notifications**, appear on top, full-screen notifications, alarms, **install unknown apps** (for updates);
- **Run in the background:** under Battery saver choose **"No restrictions"**, so calls, SOS and alarms work with the screen off;
- **Xiaomi / Redmi / POCO only:** **Autostart** and, under *Other permissions*, **"Display pop-up windows while running in the background"** and **"Show on Lock screen"**. Without Autostart, Xiaomi stops the launcher and Telegram calls only ring in the official Telegram app.

**Extras (optional)** — the phone works without these; *Next* skips them:
- **Brightness and screen timeout:** needed for `#HELDER` and `#SCHERM_TIJD` and for the same controls in the Nanny app. Tap **Allow** and switch on **"Modify system settings"** (the name differs per phone) for the launcher. Automatic brightness stays as it is: when it is on, the phone can change the brightness again by itself. Later: *Settings* → System → **Advanced Settings**.
- **Telegram:** opens the Telegram app in the store. The launcher has Telegram built in, but the phone number needs an account first, and that is made in the Telegram app. Then [connect the launcher](#-telegram-messages-and-calls).

> **Tip:** every setup screen scrolls and scales to the screen, and the *Next* button stays at the bottom, above the navigation buttons, also at the largest text size.
>
> **Check later:** *Settings* → System → **Advanced Settings** shows the same rows with their current state (green = OK), plus shortcuts to the launcher's App info and the Android settings. Below them, a row opens the phone's device-owner app (such as OwnDroid, which can block changes to Wi-Fi or installing apps); it is greyed out when the phone has none. A missing Xiaomi permission is also shown at the top of *Settings* → Calls.

---

## 🔐 1. Authorization: Setting yourself up as an Administrator
To manage the phone remotely, your number must be recognised as an authorised SOS contact.

### Step-by-step:
1.  **Open Contacts:** on the senior's screen, tap the **"Contacts"** button.
2.  **Add a contact:** add yourself (or edit your existing contact).
3.  **Star marking:** make sure you are marked as a **Favourite / SOS contact** (usually by tapping the star next to the name). The star of an SOS contact can't be tapped away by accident: change it under Settings or from a distance.
4.  **Number recognition:** enter your number. Local and international ways of writing the same number are recognised, but the **whole** number must match (not just the last digits):
    *   Local: `0487123456` (a number from the country of the senior's SIM card)
    *   International: `+32487123456` or `0032487123456` (always use this for a number from another country)
5.  **Test:** send an SMS with the text `#PING` from your phone to the senior. If you see a confirmation on their screen, the link works.

---

## 🏠 2. Arranging the home screen
- **Layout and text size:** *Settings* (PIN protected) → choose 1x1, 2x3 or 3x4 and the text size. The number of tile rows adapts to the screen, so nothing is cut off. Extra tiles go to pages you can swipe through (page dots under the grid).
- **Changing the order of the tiles:** long-press a tile, then use **"◀ Earlier"** or **"Later ▶"** as often as you like and tap **DONE**. The dialog shows the position, for example "Calls: place 2 of 8".
- **Replacing or removing an app:** in the same dialog, tap **"Replace or remove"** (not available for Settings). To bring back a removed Wi-Fi or Bluetooth tile, switch it on in *Settings* → Visible apps.
- **A person as a tile:** tap **"+"** → **"Person to call"** and choose a contact. One tap on the tile then calls that person. The tile keeps the number it was made with: if the number changes, remove the tile and add the person again.
- **Lock Home:** *Settings* → **"Lock Home"**: tiles can't be added, moved or removed by accident any more, and "+" is hidden. To change something yourself, use **"Arrange Home"** in the same place: tap a tile to move or remove it, and **DONE** when you are ready (it also ends when the screen goes off or after 2 minutes). Remotely: `#1234 #HOME_SLOT ON` / `OFF`.
- **Language:** *Settings* → Language. The app restarts and shows the new language.
- **Big clock:** tap the time at the top of the home screen to see the time and date in very large type. Tap anywhere to close it.
- **Talking clock:** the phone also says the time, today's missed calls and the weather when the clock is tapped (on by default; *Settings* → **"Talking clock"**).
- **12- or 24-hour time:** the launcher shows times the way the phone does ("2:05 PM" or "14:05"): on the home screen, alarms, reminders, messages and calls. Change it in the phone's own *Settings* → Date & time → **24-hour format**.
- **Dates** follow the phone's region: "Tuesday, December 29" in Canada and the US, "Tuesday 29 December" in the UK.
- **Small phones:** when there is little room (a small screen, or very large text), screens use smaller titles and less empty space. On a small phone the letters stop growing before words no longer fit on the screen, so the text-size slider ends earlier there.

### 🔑 Settings PIN
- **The setup wizard asks for a 4-digit PIN** (caregiver steps); it can't be skipped. On phones set up with an older version, `1234` opens the settings only to choose your own PIN first, and SMS commands that change something are refused until then.
- The PIN is stored only as a salted hash. **After 5 wrong PINs** the keypad waits 30 seconds, then longer after each further wrong try (up to 15 minutes).
- **Locking:** the menu only asks for the PIN after you tap **"Lock menu"** at the bottom of *Settings*.
- **Changing it on the phone:** *Settings* → System & management → **🔑 Change PIN**: the current PIN, then the new PIN twice. Easy PINs (`0000`, `1234`, `4321`…) and the current PIN are refused. **If you use the Nanny app, enter the new PIN there too** (Settings → Helper PIN), or its commands are refused. All SOS contacts get a 🔐 message that the PIN was changed (without the PIN); the Nanny app then shows a notification and marks its PIN as out of date.
- **Changing it remotely:** send an SMS `#1234 #PIN 5678` from an SOS contact: the current PIN first, then the new one (see [COMMANDS.md](COMMANDS.md)).
- **Forgotten PIN:** it can't be reset by SMS any more (that would let anyone faking your number take over). Clear the app's data or reinstall it (this clears all settings) and run the setup wizard again.

### 💬 Telegram (messages and calls)
The launcher has Telegram built in, so the senior doesn't need to learn the Telegram app. Telegram chats appear in **Messages** next to the SMS conversations, and Telegram calls use the launcher's own large call screen.

**Connecting (once):**
1. Open **Messages** → **"Connect Telegram"**.
2. Check the phone number and tap **"Send code"**. The code arrives by SMS and is **filled in automatically**. If Telegram sends the code to another device where the senior is already signed in, type it in.
3. If the account has a Telegram password (two-step verification), enter it.
- **Easier with a helper:** tap **"Let a helper scan a code"**. On your own phone, open Telegram → *Settings* → *Devices* → **Link Desktop Device** and scan the code on the senior's phone.
- The phone number must already have a Telegram account. If not, create one in the Telegram app first; the setup wizard has a button to install it (step *Extras*).
- If the button is missing, this build of the app was made without Telegram (see [TELEGRAM.md](TELEGRAM.md)).

**Calling:**
- Open a Telegram chat and tap the big green **"Call"** button under the name, or the blue **camera** button next to it for a **video call**. Calling a contact from the **Contacts** screen also uses Telegram when the settings prefer it (see below). The first time, Android asks for the microphone (and camera): allow it, or the other person can't hear or see the senior.
- During a call: **Speaker**, **Microphone** (mute), **Turn on camera** and **Hang up**. The screen turns off when the phone is held to the ear.
- **Video calls:** the other person fills the screen; the senior's own picture is small in a corner and can be dragged anywhere. Buttons: **Camera on/off**, **Switch camera** (front/back), **Speaker**, **Microphone**, **Hang up**. The button panel folds away with the handle above it (or by tapping the video); **Hang up** always stays visible. Video calls start on the speaker.
- **Incoming Telegram calls** ring with the normal ringtone and open a full-screen **Answer / Decline** screen, also on the lock screen. The launcher keeps Telegram connected in the background (a small silent "Telegram is connected" notification), so calls arrive with the screen off.
- **Keep the ring volume:** *Settings* → Calls → **"Keep the ring volume"** (off by default). If the ring volume is turned down on the phone (a pocket press, the wrong button), or the phone is put on silent or vibrate, the launcher sets it back after a second and shows a short message, so calls are heard. It keeps the level the phone has when you switch it on: set the volume first. Turning it up is fine. While a call rings or is going on it waits, so a volume button can still silence that one call; when a call comes in, the volume is set right first. Do Not Disturb is not changed. From afar: `#1234 #VOLUME_VAST ON` / `OFF`; `#VOLUME n` changes the level kept, and `#STIL ON` or `#VOLUME 0` still silence the phone on purpose.
- **Auto-answer for starred contacts:** *Settings* → Calls → **"Auto-answer Telegram calls from starred contacts"** (off by default). When a starred contact (star in the phone's Contacts app) calls over Telegram, the call is answered after 5 seconds on the speaker; the screen counts down. Handy when the senior can't reach the phone. The caller is recognised only by the phone number Telegram reports (or by looking up the starred numbers in Telegram), never by name. A video call is answered with the senior's **camera off**; they can switch it on.
- **Call history:** Telegram calls appear in the Phone screen's history next to normal calls; a missed Telegram call shows a **"Missed Telegram call"** notification with **CALL BACK**.
- **Recents:** one row per person with the number of calls. **NEW** marks someone who called and hasn't been looked at or called back. A tap opens the person with a big **Call** button, so a wrong tap calls nobody.
- **Louder:** a button on the call screen raises the call volume a step with every tap, and says when it is at its loudest. It is there for phone and Telegram calls.
- Telegram calls are real calls for Android: a Bluetooth headset or car kit can answer and hang up, and music pauses.
- Telegram encrypts calls end-to-end.

**Automatic Telegram for normal calls:** *Settings* → **Calls**: **"Prefer Telegram for international calls"** (on by default) and **"Prefer Telegram for all calls"**. When the senior calls a number from the Phone screen, it goes over Telegram (in the launcher) if that contact has Telegram; if not, the official Telegram app is tried, and otherwise a normal call is made. Emergency and other short numbers always go over the phone network.

**No SIM card:** calls from the Phone screen automatically go over Telegram. If the contact is not on Telegram, a message says the call can't be made. Emergency numbers (112/911) still work without a SIM.

**Group chats and photos:** group chats appear in Messages too. Photos and videos from family are shown in the chat (tap one to see it full screen; a video then plays), and the senior can send a photo from the camera or gallery; switch this off in *Settings* → **"Photos in Telegram chats"**. Voice messages and files still show as "[Photo or file]".

**Disconnecting:** Messages → Telegram → **"Disconnect Telegram"**. This signs out and deletes the Telegram data stored on the phone.

### 🆘 SOS: making sure help comes
When the senior presses SOS (or a fall is detected):
0. **Countdown:** the red SOS bar at the bottom of Home and the 🆘 tile do the same thing: a 5-second countdown with beeps that can be cancelled, then the SOS screen with the progress and **"I'm safe"**.
   - **Hiding the SOS bar:** *Settings* → Safety & emergency help → **🆘 SOS bar on the home screen**. Useful when someone is always nearby and the bar gets pressed by accident. While the bar is hidden, the 🆘 tile is put on Home and can't be removed. Fall detection and `#SOS_NU` keep working. Remotely: `#1234 #SOS_BALK OFF` / `ON`.
   - **Fall detection:** *Settings* → Safety & emergency help. After a hard fall the phone asks if everything is all right; without an answer it starts the SOS alarm. You choose how long it waits (10 to 120 seconds, 30 at first). Remotely: `#1234 #VAL ON` / `OFF`, `#1234 #VAL 45`; `#STATUS` says whether it really works.
1. **Messages:** every SOS contact gets an SMS with the location. The phone looks for its location for at most 10 seconds; without a fix by then it sends the last known location if it is at most 15 minutes old, otherwise the message goes without a map link. Contacts the SMS can't reach (no SIM card, or the SMS failed) get the same message over **Telegram**. The screen shows "Alarm sent: X by SMS, Y by Telegram".
2. **Calls:** the phone calls the SOS contacts one after another, on the speaker, until someone talks with the senior for about 25 seconds (at most 3 rounds). Without a SIM card these are Telegram calls. Tapping **"I'm safe"** stops it. From a distance: `#1234 #SOS_STOP`, or **Stop the SOS** on the Safety tab of the Nanny app; everyone who got the alarm, and the senior, are told who stopped it.
3. **Silent mode is ignored:** during an emergency the phone switches off silent mode and Do Not Disturb and sets ring, call and alarm volume to maximum, so the call-back is heard. The old settings come back after **"I'm safe"** or after 30 minutes. This also happens when the senior dials an emergency number.
4. **If nothing got through** (no SIM, no internet, no SOS contacts…), a red screen says **"HELP IS NOT COMING"** with the reason and a big button to call **112/911**, which works even without a SIM card.
5. **Missing permissions never hold up the alarm.** SOS and fall detection always go off and use what is allowed: without the SMS or call permission the message and the calls go over Telegram, without the location permission there is no map link. While something is missing, Home shows an amber card **"SOS doesn't work fully"**; tap it to allow it.

**For the SOS contacts (caregivers): make sure the senior gets through when your phone is on silent.**
- **iPhone:** Contacts → the senior → Edit → Ringtone → turn on **Emergency Bypass** (do the same for Text Tone).
- **Android:** star the senior's contact, then in Do Not Disturb allow calls and messages from **starred contacts** and turn on **repeat callers**. The SOS calls you again within minutes, so "repeat callers" lets it ring through.
- **Caregiver alarm:** install Senioren Launcher on your own phone too (you don't have to use it as your home screen; just open it once and allow SMS). Every SOS message starts with 🆘; when one arrives, your phone sounds a **loud alarm**, even on silent, with **Call back**, **Open map** and **Stop alarm**. **Save the senior's number in your contacts** (international format if it is foreign): 🆘 messages from numbers that aren't saved are ignored, and at most 5 alarms an hour sound.

**Permissions for all of this** (the setup wizard asks for most): Do Not Disturb access (*Settings → Apps → Special app access → Do Not Disturb access → Senioren Launcher*), notification access, and on **Xiaomi/Redmi/POCO** phones **Autostart** for the launcher (*Settings → Apps → Manage apps → Senioren Launcher → Autostart*). Without Autostart, MIUI blocks the notification service: then "Clear all" and hiding the Telegram app's call banner don't work.

### 👆 Double taps
A screen that has just opened ignores taps for 0.7 seconds, so a second tap doesn't hang up a call, stop an alarm or press a tile by accident. If a button doesn't react, tap it again. SOS on Home, Answer and Decline always work at once.

### 💊 Medicines and alarms
- **Medicine reminder:** full screen, with sound. The senior taps "taken" or "remind me in 15 minutes".
- **Not taken:** the SOS contacts get a message after 5 minutes when the reminder on the screen gets no answer, or after an hour when it was only shown as a notification. By SMS, or over Telegram without a SIM card. It is also in the medicine's history.
- **Alarm clock:** rings on every day that is chosen. Without any day it rings once and then switches itself off ("Once").

### 🔋 Battery
Both are in *Settings* → Safety & emergency help, and on by default:
- **Battery SMS (<15%):** when the battery drops below 15%, every SOS contact gets one SMS ("🔋 14% The battery is almost empty…"), or a Telegram message where the SMS doesn't arrive. The next one comes only after the phone was charged. It doesn't sound the caregiver alarm. Remotely: `#1234 #ACCU ON` / `OFF`.
- **Charging reminder (22:00):** a notification for the senior at 22:00 when the phone isn't charging and the battery is below 80%.

### 🔔 Notifications and the back button
- **"Clear all"** in the notifications screen also marks chats in Telegram, WhatsApp and similar apps as read, so they don't come back immediately.
- The **house** at the top left of every screen goes straight to the home screen. The **back arrow** next to it goes one step back, for example from a chat to the list of conversations; it only appears when there is a step to go back to.
- **Back button / gesture:** goes one screen back. On the senior's phone (Senioren Launcher is the Home app), Back on the home screen goes to page 1 and then does nothing, so the senior can't leave the launcher by accident. On a helper's phone it closes the app as usual.
- **Home button:** always returns to the home screen, page 1, also from inside the launcher (except during an SOS or a ringing call).
- **During a call** (phone or Telegram) Back does nothing, so the button to hang up stays on the screen. When a second phone call comes in, the first one waits and comes back by itself.
- **Setup wizard:** Back goes to the previous step.

### 🧹 Tidy up
*Settings* → **Tidy up** (also a setup step): after the screen has been off for 10 minutes, the launcher returns to the home screen and closes apps the senior no longer uses. Apps that play sound, navigate or are in a call stay open, as do the most-used apps and the apps you choose under **"Apps to keep open"**.
- It needs **"Allow closing other apps"**: in Android's Accessibility settings choose **"Senior Launcher: tidy up"** (on Xiaomi under *Downloaded apps*) and turn it on. If the switch is greyed out: App info of the launcher → ⋮ → **"Allow restricted settings"**, then try again.
- On phones with **Gemini Nano** the choice is made by Nano on the phone (nothing goes to the internet); elsewhere simple rules decide.

### 🔎 Settings: search, save and load
- **Search:** type in the field on top of *Settings*, for example "font", "ringtone" or "spam". It finds a setting by its name and by the words people use for it, in the language of the phone.
- **Save to a file:** *Settings* → System & management → **💾 Save the settings to a file**. Handy for a new phone, or for a second senior who should get the same launcher. You choose whether contacts, medicines, alarms, blocked numbers and medical details go along. The PIN, Telegram and photos never do. **The file isn't encrypted:** with the contacts and medicines in it, keep it somewhere safe and delete it when you are done.
- **Load from a file:** in the same place, **📂 Load the settings from a file**. The settings are replaced; contacts, medicines and alarms are only added, nothing of the senior is removed. Afterwards the launcher lists what you still have to do yourself, such as apps that aren't installed on this phone and permissions.

### 🕒 Earlier notifications
- A notification that was cleared by accident: *Notifications* → **🕒 Earlier notifications**. It shows who or what it was from and when, for the last 3 days, with a button that opens the app. The text of the messages is never stored, and the list stays on the phone. It can be switched off: *Settings* → **Remember earlier notifications**.

### 🔢 Number pad
- When a number is typed that belongs to one contact, the name appears after 4 digits. A tap on it fills in the rest of the number; the call only starts with the green button.

### 🔄 Handing the phone to a new owner
- *Settings* → System → **"Restart setup after reboot"**. Right after the next reboot (as soon as the launcher starts) the setup wizard starts again, and the setting switches itself off, so it happens only once. The saved own phone number is cleared; contacts, medication and alarms stay. Disconnect Telegram yourself in Messages if needed.

---

## 📱 3. Privacy & Safety (Android 16 Ready)
The app uses **Privacy by Design**. This means:
*   **Privacy Labels:** on screens where sensitive data is used (such as Location or Contacts), the senior now sees a blue privacy icon with an explicit explanation of why the data is needed.
*   **Secure Updates:** the launcher checks GitHub for a new version when it starts and once a day, downloads it over HTTPS, checks that it is the same app signed with the same key, and installs it (never during a call or an SOS). The first update asks for one tap on **"Update"**; after that, on Android 12 and newer, updates install by themselves. **Xiaomi/Redmi/POCO** phones always show their installer screen: tap **"Update"** each time (the screen opens by itself, or tap the notification). *Install unknown apps* must be allowed (setup step 2). To check by hand: *Settings* → **About & Privacy** shows the version and a **CHECK FOR UPDATES** button.
*   **Scam Protection:** *Settings* → Safety & emergency help → **Anti-Scam Filter** (off by default; remotely `#VEILIG ON`) rejects calls from numbers that aren't in the contacts, and from hidden numbers. It doesn't matter how a number was saved (`(202) 555-0143` or `+12025550143`). For 30 minutes after an SOS or a call to an emergency number everyone gets through, so the emergency service can call back. Numbers blocked with `#BLOKKEER` are always rejected. **Telegram calls** follow the same rules; a caller who hides their number gets through when they are in the senior's Telegram contacts, or when a contact's number belongs to that Telegram account.

---

## 🎮 4. Remote Control via SMS (Full List)
Send an SMS to the senior with one of the following codes. The app reacts immediately. The codes are always Dutch, whatever language the app is set to (see [COMMANDS.md](COMMANDS.md) for the complete list with explanations).

| Category | Code | Action |
|:----------|:-----|:------|
| **Wellbeing** | `#WAAR` | Receive the GPS location via Google Maps. |
| | `#STATUS` | Check battery, signal strength and volume. |
| | `#PING` | Show "ALLES GOED?" (are you okay?) in large letters on the screen. |
| | `#BEL_TERUG` | The phone calls you back immediately. |
| **Help** | `#LAMP AAN` / `#LAMP UIT` | Switch the flashlight remotely. |
| | `#KNIPPER` | Make the flashlight blink 10 times (to find the phone). |
| | `#ALARM [text]` | Trigger a loud alarm with a message. |
| **Settings** | `#VOLUME [0-10]` | Adjust the ringtone volume (e.g. `#VOLUME 8`). |
| | `#VOLUME_VAST AAN` / `#VOLUME_VAST UIT` | Keep the ring volume (see Calls above): turning it down on the phone is undone. |
| | `#HELDER [1-10]` | Adjust the screen brightness. Has to be allowed on the phone once (*Extras* in the setup wizard, or *Settings* → **Advanced Settings**). |
| | `#VAL AAN` / `#VAL UIT` / `#VAL [10-120]` | Fall detection on or off, and the seconds to answer. |
| | `#ACCU AAN` / `#ACCU UIT` | The SMS when the battery is low. |
| | `#HOME_SLOT AAN` / `#HOME_SLOT UIT` | Lock the home screen (see Arranging the home screen). |
| | `#WIFI AAN` / `#WIFI UIT` | Manage the internet connection. Android 10 and later does not let apps switch Wi-Fi: the reply then says so. |
| | `#STIL AAN` / `#STIL UIT` | Switch silent mode (Do Not Disturb). Needs Do Not Disturb access for the launcher, otherwise the reply says it is missing. |
| **Management** | `#PRIVACY` | Receive an overview of the privacy settings. |
| | `#UPGRADE` | Install the newest version now (PIN needed); you get a reply when it is done. `#UPDATE_CHECK` does the same. Commands also work as a Telegram message; see [COMMANDS.md](COMMANDS.md). |
| | `#RESTART` | Restart the launcher app. |
| | `#THEMA [1, 2 or 3]` | Change the theme (1=Classic, 2=High Contrast, 3=Light). |
| **Lists** | `#CONTACTEN`, `#CONTACT_WIJZIG`, `#CONTACT_WEG`, `#CONTACT_SOS`, `#WEKKER_WEG`, `#DEBLOKKEER`… | See and change the contacts, alarms and blocked numbers, and choose who gets the SOS: easiest in the **Contacts** tab of the Nanny app. All of them are in [COMMANDS.md](COMMANDS.md). |

---

## ❓ Frequently Asked Questions (FAQ)

**Q: Why does the phone not respond to my SMS?**
*   Check that your number is in the contact list with a star (SOS).
*   Make sure the senior has credit to send the reply SMS.

**Q: Can I set up multiple administrators?**
*Yes, every contact marked as SOS/Favourite can use the commands.*

**Q: Is the location accurate?**
*The app uses GPS. If the senior is indoors, the accuracy may vary. The SMS always contains the estimated deviation in metres.*

**Q: The text is too large and I cannot find a button.**
*Screens scroll, and the home screen shows fewer rows when the text is larger; swipe sideways for more tiles. If the text is still too large, lower the text size in Settings or send `#LETTER 3`.*

---

## 📬 Contact for Administrators
For technical support when setting up multiple devices or specific Android 16 questions: [amine.chtaiti@gmail.com](mailto:amine.chtaiti@gmail.com).
