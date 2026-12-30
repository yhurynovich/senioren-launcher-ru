# Phone tests

Tests the launcher together with the caregiver app (Senioren Launcher Nanny) on two real phones: the computer
presses the buttons, reads both screens, and the messages really go over Telegram.

| File | What it does |
|---|---|
| `src/` (`Driver.kt`) | A small app for both phones. It reads the screen and presses buttons through Android's accessibility functions, because Xiaomi phones refuse taps that come from ADB. It has no icon and only runs while the computer uses it. |
| `phone.py` | Talks to that app: find, press, type, scroll, take a picture. Refuses to press SOS, emergency numbers and "Upgrade" unless a test asks for it by name. |
| `run.py` | The tests, in parts: `python run.py commands`, `python run.py chat`, ... |
| `keys.py` | Makes the key that lets this computer, and no other, use the app. |
| `coverage.py` | Prints the coverage per package from a JaCoCo report. |

## Who can use the app

- Only over ADB, so only from a computer that was allowed on the phone ("Allow USB debugging").
- Only with the private key of this computer. The app sends a new random challenge for every connection and
  checks the signature with the public key that was built into it.
- The private key is in `~/.senioren-phonetest`, outside the repo, readable by one user. **Never commit or copy it.**
  The app holds only the public half. Built without a key, it refuses every connection.
- The app stops when the connection ends, or after 30 seconds without a valid key.

The key protects this app, not ADB itself: someone at a computer that is allowed to debug the phone can use
ADB's own tools. After testing, uninstall the app and tap *Developer options → Revoke USB debugging authorizations*.

## Setting up

1. `python keys.py` (once per computer).
2. `./gradlew :phonetest:assembleDebug`, and install `build/outputs/apk/debug/phonetest-debug.apk` on both phones.
   Xiaomi may refuse to install it over USB; then copy it to Downloads and install it on the phone.
3. For coverage: `./gradlew :app:assembleCoverage -PphoneCoverage`, and install it over the launcher on the senior's
   phone. It keeps the data. It is debuggable, so never publish it, and put the normal release back afterwards.
4. On the phones: Nanny signed in to Telegram with the channel set to Telegram and the helper PIN saved; its account
   is an SOS contact on the launcher; the screen timeout at 10 minutes or more.
5. Which phones and accounts: `~/.senioren-phonetest/phones.json`, next to the key and never in the repo:
   `{"senior_serial": "...", "nanny_serial": "...", "caregiver_in_launcher": "...", "senior_in_telegram": "...",
   "launcher_pin": "..."}`
   (serials from `adb devices`; the names as the other side's contact list shows them).

With two phones, `ADB_LIBUSB=1` can help when one of them stays "offline".

## The parts

| Part | What it tests | Leaves behind |
|---|---|---|
| `screen_on` | Screen timeout to 30 minutes, through Nanny. Run it first; needs "Modify system settings" for the launcher | the timeout |
| `commands`, `questions`, `pin1`, `pin2` | Nanny's buttons without and with the PIN | `pin2`: a medicine and an alarm called TEST |
| `ring` | An alarm and a medicine for two minutes ahead really go off, loudly, and the alarm is set for the next day | an alarm and a medicine called TEST |
| `video`, `chat` | Texts and pictures both ways, playing a video. Needs `phonetest.jpg` and `phonetest.gif` (any test pictures) in `Pictures/phonetest` on the caregiver's phone; `video` makes the third file | test messages in the chat |
| `calls`, `calls_out`, `calls_video` | Telegram calls in both directions | |
| `screens`, `more_screens`, `languages` | Every screen, a note, all languages | a note called TEST |
| `cleanup` | Deletes the TEST entries | |
| `sos` | **A real alarm** to every SOS contact, then "false alarm". Ask them first. Refuses to run with a SIM card | messages to the SOS contacts |

`launcher_pin` in `phones.json` opens the launcher's Settings: use a PIN made for testing.

## Rules for new tests

- Only the chat between the two test accounts is ever opened. Test texts start with `TEST`.
- The launcher ignores more than 20 command messages an hour; `run.py` counts them and stops in time.
- Not on the phones: calls to emergency numbers, the fall alarm, a low battery.
- Pictures go to `app/build/device-check/phonetest` (git-ignored): they can show names, numbers and places.

## Coverage

`run.py` saves what the phone recorded in `app/build/phone-coverage`. This runs the tests on the computer and makes one
report of both:

    ./gradlew :app:createDebugUnitTestCoverageReport :app:allCoverageReport -PunitCoverage
    python phonetest/coverage.py app/build/reports/coverage/all/report.xml remote telegram

The words at the end show those packages file by file. A recording only counts for classes that have not changed since
the phone's build: after changing the launcher, build and install the coverage build again and delete the old `.ec` files.
