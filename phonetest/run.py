"""Tests the launcher and the Nanny app together on two real phones, over real Telegram. See README.md.

    python run.py commands chat     the parts to run; without a name it lists them
"""
import json
import re
import sys
import time
import traceback
from concurrent.futures import ThreadPoolExecutor

import keys
from phone import BACK, HOME, ROOT, SHOTS, NotFound, Phone, texts

# Serial numbers and account names are private: they stay with the key, outside the repo (README.md, "Setting up").
PRIVATE = json.loads((keys.FOLDER / "phones.json").read_text(encoding="utf-8"))
SENIOR, NANNY = PRIVATE["senior_serial"], PRIVATE["nanny_serial"]
LAUNCHER, CAREGIVER = "com.seniorenlauncher", "com.example.seniorenbeheerder"
CHAT = PRIVATE["caregiver_in_launcher"]  # the caregiver's test account in the launcher; no other chat is ever opened
LOWEST_BATTERY = 40     # below 15 % the launcher warns the SOS contacts for real

T = texts(ROOT / "app/src/main/res", "en")
N = texts(ROOT.parent / "senioren-launcher-nanny/app/src/main/res", "en")

results = []


def check(name, step):
    started = time.time()
    try:
        note = step() or ""
        ok = True
    except Exception as e:
        ok, note = False, f"{type(e).__name__}: {e}".splitlines()[0][:220]
        if not isinstance(e, AssertionError):
            traceback.print_exc()
        for p in (senior, nanny):
            try:
                p.picture("FAILED-" + re.sub(r"\W+", "-", name))
            except Exception:
                pass
    results.append(ok)
    print(f"{'ok  ' if ok else 'FAIL'} {time.time() - started:5.1f}s  {name}  {note}", flush=True)
    if results[-2:] == [False, False]:
        raise SystemExit("two failures in a row: stopping")


def private(text):
    """Phone numbers and coordinates don't belong in the output."""
    return re.sub(r"\d(?=[\d.-]{3})", "*", text)


# ---- Nanny

def nanny_tab(tab):
    if nanny.app() != CAREGIVER:
        nanny.shell(f"am start -n {CAREGIVER}/.MainActivity")
        time.sleep(1)
    n = nanny.wait(N[tab], pkg=CAREGIVER)
    try:
        nanny.act(n, "click")
    except RuntimeError:
        pass  # the tab that is already open can't be pressed
    time.sleep(0.4)


def senior_chat():
    """The chat with the caregiver on the launcher, where the replies to commands arrive."""
    if not (senior.app() == LAUNCHER and senior.find(CHAT) and senior.find(T["typ_een_bericht"], whole=False)):
        senior.go(HOME)
        senior.press(T["berichten"], pkg=LAUNCHER)
        senior.press(CHAT, pkg=LAUNCHER)  # not a notification of the official Telegram app with the same name
        senior.wait(T["typ_een_bericht"], whole=False)


def newest():
    """The newest message in the chat: the screen lists it first, under the call buttons."""
    return senior.words().split(T["tgc_video"] + "\n")[-1].split("Sionro Remote:")[1:2]


def commands_left():
    """The launcher ignores more than 20 command messages an hour, without an answer."""
    times = senior.shell(f"run-as {LAUNCHER} cat shared_prefs/remote_commands.xml")
    recent = [t for t in re.findall(r"\b\d{13}\b", times.split('name="times">')[-1].split("<")[0]) if time.time() * 1000 - int(t) < 3600_000]
    return 20 - len(recent)


def setting(name, space="system"):
    return senior.shell(f"settings get {space} {name}")


def expect(what, found, wanted):
    if found != wanted:
        raise AssertionError(f"{what} is {found}, should be {wanted}")


def command(tab, press, reply, screen=None, done=None):
    """Presses a button in Nanny, waits for [reply] in the launcher's chat; [screen] must show on the launcher first."""
    if commands_left() < 1:
        raise SystemExit("the launcher's limit of 20 commands an hour is used up: stopping")
    senior_chat()
    before = newest()
    nanny_tab(tab)
    if callable(press):
        press()
    else:
        nanny.press_far(press, pkg=CAREGIVER)
    sent = time.time()
    if screen:
        senior.wait(screen, whole=False, seconds=15)
        senior.picture("command-" + re.sub(r"\W+", "-", str(reply))[:30])
        senior.press(T["begrepen"])
        senior_chat()
    while time.time() - sent < 20:
        now = newest()
        if now != before and now and reply in now[0]:
            break
        time.sleep(0.3)
    else:
        raise AssertionError(f"no reply {reply!r}; newest: {private(str(newest()))}")
    took = time.time() - sent
    if done:
        done()
    return f"{took:.1f}s"


def nanny_shows(text):
    def look():
        nanny.scroll_to(text, whole=False, pkg=CAREGIVER)
    return look


def type_in(label, text):
    n = nanny.scroll_to(label, whole=False, pkg=CAREGIVER)
    l, t, r, b = n["box"]
    fields = [f for f in nanny.last if f["edit"]]
    field = min(fields, key=lambda f: abs((f["box"][1] + f["box"][3]) - (t + b)) + abs((f["box"][0] + f["box"][2]) - (l + r)) / 4)
    nanny.type(field, text)


def commands():
    """Nanny's buttons that need no PIN."""
    check("status", lambda: command("nav_dashboard", N["sync"], T["rc_status"], done=nanny_shows("%")))
    check("location", lambda: command("nav_dashboard", N["request_location"], T["rc_location"]))
    check("ring (find phone)", lambda: command("nav_dashboard", N["ring"], T["rc_search_started"], screen=T["zoeken"]))
    check("lamp on", lambda: command("nav_dashboard", N["on"], T["rc_flashlight"]))
    check("lamp off", lambda: command("nav_dashboard", N["off"], T["rc_flashlight"]))



def questions():
    """The rest of the buttons without a PIN: seven messages."""
    check("are you OK?", lambda: command("nav_safety", N["ask_ok"], T["rc_check_started"], screen=T["rc_ping_title"]))
    check("privacy", lambda: command("nav_safety", N["privacy_status"], T["rc_privacy"], done=nanny_shows(N["privacy_report"])))
    check("info", lambda: command("nav_safety", N["info_plus"], T["rc_info"], done=nanny_shows(N["system_info"])))
    check("last call", lambda: command("nav_safety", N["last_call_details"], T["rc_last_call"], done=nanny_shows(N["call_details_header"])))
    check("appointments today", lambda: command("nav_care", N["today"], T["rc_no_calendar_permission"]))
    check("alarms", lambda: command("nav_care", N["alarms"], "⏰"))
    check("app list", lambda: command("nav_settings", N["app_list"], T["rc_apps"]))


def screen_on():
    """The launcher's screen must stay on for the other tests: Nanny can arrange that."""
    check("screen timeout: MAX", lambda: command("nav_settings", N["timeout_max"], T["rc_screen_timeout_set"],
                                                 done=lambda: expect("timeout", setting("screen_off_timeout"), "1800000")))


def may_change_settings():
    """Whether the launcher has "Modify system settings" on the senior's phone."""
    return ": allow" in senior.shell(f"appops get {LAUNCHER} WRITE_SETTINGS")


def pin1():
    minutes = N["minutes_short"].replace("%1$s", "1")
    if may_change_settings():
        check("screen timeout: 1 minute", lambda: command("nav_settings", minutes, T["rc_screen_timeout_set"],
                                                          done=lambda: expect("timeout", setting("screen_off_timeout"), "60000")))
        screen_on()
    else:  # only the phone's owner can allow it; then at least the caregiver must hear why nothing changed
        before = setting("screen_off_timeout")
        check("screen timeout: not allowed, and Nanny hears it", lambda: command(
            "nav_settings", minutes, T["rc_no_write_settings"], done=lambda: expect("timeout", setting("screen_off_timeout"), before)))

    def message():
        type_in(N["screen_message_hint"], "TEST hello from the test")
        nanny.press(N["send"], pkg=CAREGIVER)
    check("message on the screen", lambda: command("nav_dashboard", message, T["rc_message_shown"], screen=T["bericht"]))
    print("commands left this hour:", commands_left())


# ---- The official Telegram app on the caregiver's phone

TELEGRAM = "org.telegram.messenger"
SENIOR_NAME = PRIVATE["senior_in_telegram"]  # the senior's account, as the caregiver's Telegram shows it
MEDIA = "/sdcard/Pictures/phonetest"


def close_busy():
    """After a refused call Telegram keeps showing "Line busy", also over the chat."""
    if nanny.app() == TELEGRAM and nanny.find("Line busy", pkg=TELEGRAM):
        nanny.go(BACK)
        time.sleep(1)


def telegram_chat():
    """Opens the chat with the senior by phone number, so the list with other chats never shows."""
    close_busy()
    if nanny.app() == TELEGRAM and nanny.find(SENIOR_NAME) and nanny.find("Attach media"):
        return
    nanny_tab("nav_dashboard")
    number = next(n["text"] for n in nanny.nodes() if re.match(r"\+\d", n["text"]))
    nanny.shell(f'am start -a android.intent.action.VIEW -d "tg://resolve?phone={re.sub(r"[^0-9]", "", number)}" -p {TELEGRAM}')
    nanny.wait(SENIOR_NAME, pkg=TELEGRAM)
    close_busy()
    nanny.wait("Attach media", pkg=TELEGRAM)


def telegram_send(text):
    telegram_chat()
    nanny.type(nanny.wait(lambda n: n["edit"] and n["pkg"] == TELEGRAM), text)
    nanny.press("Send", pkg=TELEGRAM)


def telegram_share(file, mime):
    """Sends a file through Telegram's direct share shortcut for this one chat."""
    shortcuts = re.split(r"(?=ShortcutInfo \{id=)", nanny.shell(f"dumpsys shortcut {TELEGRAM}"))
    ids = [re.match(r"ShortcutInfo \{id=(did3_\d+)", s) for s in shortcuts if f"longLabel={SENIOR_NAME}," in s]
    shortcut = next(m[1] for m in ids if m)
    row = nanny.shell("content query --uri content://media/external/file --projection _id "
                      f"--where \"_display_name='{file}'\"")
    kind = {"image": "images", "video": "video"}[mime.split("/")[0]]
    telegram_chat()
    nanny.shell(f"am start -a android.intent.action.SEND -t {mime} --eu android.intent.extra.STREAM "
                f"content://media/external/{kind}/media/{re.search(r'_id=(\d+)', row)[1]} "
                f"--es android.intent.extra.shortcut.ID {shortcut} --grant-read-uri-permission -p {TELEGRAM}")
    nanny.wait("Add a caption...", pkg=TELEGRAM)
    nanny.wait(SENIOR_NAME, pkg=TELEGRAM)
    nanny.press("Send", pkg=TELEGRAM)


def pictures():
    """The pictures in the launcher's chat, newest first."""
    return [n for n in senior.nodes() if n["desc"] == T["tg_photo_caption_none"]]


def video_plays():
    """The newest video: tap, wait until it plays, pause and go on with a tap, and close it."""
    sign = max((n for n in senior.nodes() if n["desc"] == T["tg_play_video"]), key=lambda n: n["box"][3])
    senior.shell("logcat -c -b main")
    senior.act(sign, "click")
    close = senior.wait(T["sluiten"], seconds=15)
    senior.wait(lambda n: n["cls"].endswith("SurfaceView") or "PlayerView" in n["cls"] or n["desc"] == T["tg_play_video"], seconds=15)
    if senior.find(T["tg_video_failed"]):
        raise AssertionError("the launcher says the video can't be played")
    senior.picture("video-playing")
    log = senior.shell("logcat -d -v brief | grep -cE 'MediaCodec.*(start|configure)|CCodec'")
    senior.wait(lambda n: n["desc"] == T["tg_play_video"], seconds=15)  # three seconds long: at the end it offers to play again
    senior.picture("video-ended")
    senior.go(BACK)
    senior.wait(T["typ_een_bericht"], whole=False)
    return f"decoder lines in the log: {log.splitlines()[-1]}"


def chat():
    stamp = time.strftime("%H%M%S")

    def to_caregiver():
        senior_chat()
        senior.type(senior.wait(lambda n: n["edit"]), f"TEST from the launcher {stamp}")
        send = max((n for n in senior.nodes() if n["click"] and not n["edit"]), key=lambda n: (n["box"][3], n["box"][0]))
        senior.act(send, "click")
        senior.wait(lambda n: stamp in n["text"] and not n["edit"])
        telegram_chat()
        nanny.wait(f"TEST from the launcher {stamp}", whole=False)
    check("text to the caregiver", to_caregiver)

    def to_senior():
        telegram_send(f"TEST from Telegram {stamp}")
        senior_chat()
        senior.wait(f"TEST from Telegram {stamp}", whole=False)
    check("text to the senior", to_senior)

    for file, mime in (("phonetest.jpg", "image/jpeg"), ("phonetest.mp4", "video/mp4"), ("phonetest.gif", "image/gif")):
        def picture():
            senior_chat()
            before = senior.words()
            telegram_share(file, mime)
            end = time.time() + 20
            while time.time() < end:
                now = senior.words()
                shown = [p["box"] for p in pictures()]
                # The chat scrolls to what is new: its picture is the lowest one, just above the text field.
                if now != before and shown and max(b[3] for b in shown) > 1500:
                    break
                time.sleep(0.4)
            else:
                raise AssertionError("no picture in the chat: " + private(senior.words().split(T["tgc_video"] + "\n")[-1][:120]))
            time.sleep(1)
            senior.picture("chat-" + file.split(".")[1])
        check(f"{file} shows as a picture", picture)
        if file.endswith("mp4"):
            check("the video plays when tapped", video_plays)

    def full_screen():
        senior.act(pictures()[0], "click")
        time.sleep(1)
        if senior.find(T["typ_een_bericht"], whole=False):
            raise AssertionError("the picture did not open full screen")
        senior.go(BACK)
        senior.wait(T["typ_een_bericht"], whole=False)
    check("picture full screen, Back closes it", full_screen)

    def back():
        senior.go(BACK)
        senior.wait(T["nieuw_bericht_schrijven"], whole=False)
        senior.go(BACK)
        senior.wait("SOS HELP NEEDED", whole=False)
    check("Back: chat, list, Home", back)


def record_video():
    """A new test video: three seconds of Nanny's Care tab, which shows nothing private."""
    nanny_tab("nav_care")
    time.sleep(1)
    nanny.shell(f"screenrecord --time-limit 3 --size 480x1072 {MEDIA}/phonetest.mp4")
    nanny.shell(f"am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://{MEDIA}/phonetest.mp4")
    time.sleep(1)


# ---- Telegram calls

def in_call():
    return senior.app() == LAUNCHER and bool(senior.find(T["ophangen"]))


def wait_until(test, what, seconds=20):
    end = time.time() + seconds
    while not test():
        if time.time() > end:
            raise AssertionError(what)
        time.sleep(0.4)


def call_senior(video=False):
    telegram_chat()
    if video:
        nanny.press("More options", pkg=TELEGRAM)
        nanny.press("Video Call", pkg=TELEGRAM)
    else:
        nanny.press("Call", pkg=TELEGRAM)
    senior.wait(T["tgc_incoming_video"] if video else T["tgc_incoming"], seconds=20)


def back_keeps(button):
    senior.go(BACK)
    time.sleep(1)
    if not senior.find(button):
        raise AssertionError("Back closed the call screen")


def call_over():
    wait_until(lambda: not senior.find(T["tgc_title"]) and not in_call(), "the launcher's call screen stayed")


def calls():
    def answered():
        call_senior()
        senior.picture("call-incoming")
        back_keeps(T["opnemen"])
        senior.press(T["opnemen"])
        wait_until(lambda: senior.find(lambda n: re.fullmatch(r"\d+:\d\d", n["text"]) is not None), "the call did not connect", 30)
        time.sleep(2)
        senior.picture("call-active")
        back_keeps(T["ophangen"])
        senior.press(T["tgc_mic_on"])
        senior.wait(T["tgc_mic_off"])
        senior.press(T["luidspreker_aan"])
        senior.wait(T["luidspreker_uit"])
        senior.press(T["ophangen"])
        call_over()
    check("incoming call: Back, answer, Back, mute, speaker, hang up", answered)

    def refused():
        call_senior()
        senior.press(T["weigeren"])
        call_over()
    check("incoming call: refuse", refused)


def talking(seconds=30):
    wait_until(lambda: senior.find(lambda n: re.fullmatch(r"\d+:\d\d", n["text"]) is not None), "the call did not connect", seconds)


def caregiver_hangs_up():
    """In Telegram's own call screen; what the button is called differs per version."""
    end = nanny.find(lambda n: n["pkg"] == TELEGRAM and re.search(r"end call|hang ?up|leave|decline", n["text"] + n["desc"], re.I) is not None)
    if not end:
        seen = [private(n["text"] or n["desc"])[:25] for n in nanny.last if n["pkg"] == TELEGRAM and (n["text"] or n["desc"])]
        raise AssertionError(f"no button to hang up in Telegram: {seen[:12]}")
    nanny.act(end, "click")


def calls_out():
    def outgoing():
        telegram_chat()
        senior_chat()
        senior.press(T["tgc_call"])
        senior.wait(T["tgc_ringing"], seconds=15)
        back_keeps(T["ophangen"])
        nanny.press("ANSWER", pkg=TELEGRAM)
        talking()
        time.sleep(2)
        nanny.picture("call-telegram")
        try:
            caregiver_hangs_up()
            call_over()
        finally:
            if senior.find(T["ophangen"]):
                senior.press(T["ophangen"])
    check("outgoing call: Back while ringing, answered, the other side hangs up", outgoing)

    def declined():
        telegram_chat()
        senior_chat()
        senior.press(T["tgc_call"])
        senior.wait(T["tgc_ringing"], seconds=15)
        nanny.press("DECLINE", pkg=TELEGRAM)
        senior.wait(T["tgc_busy"], seconds=8)  # deliberately not "declined": see TgCallManager
        call_over()
    check("outgoing call: declined by the other side", declined)


    def in_the_chat():
        senior_chat()
        # The newest is at the bottom; the declined call, and above it the answered one with its length.
        senior.wait("📞 " + T["tgc_busy"], seconds=5)
        senior.wait(lambda n: re.fullmatch("📞 " + re.escape(T["tg_call_outgoing"]) + r", \d+:\d\d", n["text"]) is not None, seconds=5)
        if T["tg_media"] in senior.words().split(T["tgc_video"] + "\n")[-1][:120]:
            raise AssertionError("a call shows as " + T["tg_media"])
        senior.picture("chat-calls")
    check("calls in the chat say what they were", in_the_chat)


def calls_video():
    def video():
        senior_chat()
        telegram_chat()
        senior.press(T["tgc_video"])
        senior.wait(T["ophangen"], seconds=15)
        nanny.press("ANSWER", pkg=TELEGRAM, seconds=20)
        time.sleep(6)
        senior.picture("call-video")
        for button in (T["tgc_switch_camera"], T["tgc_camera_on"]):
            senior.press(button)
            time.sleep(1.5)
        senior.wait(T["tgc_camera_off"])
        back_keeps(T["ophangen"])
        senior.press(T["ophangen"])
        call_over()
    check("video call: switch camera, camera off, Back, hang up", video)


# ---- The launcher's Settings

def open_settings():
    senior.go(HOME)
    for _ in range(4):
        if senior.find(T["instellingen_2"]):
            break
        senior.scroll()
        time.sleep(0.6)
    senior.press(T["instellingen_2"])
    for digit in PRIVATE["launcher_pin"]:
        senior.press(digit)
    if senior.find("OK"):
        senior.press("OK")
    senior.wait(T["scherm_stijl"], seconds=8)


def switches() -> dict:
    """Every switch in Settings and whether it is on, from top to bottom."""
    found = {}
    for _ in range(40):
        nodes = senior.nodes()
        for s in (n for n in nodes if n["switch"]):
            middle = (s["box"][1] + s["box"][3]) / 2
            row = [n for n in nodes if n["text"] and n["box"][1] <= middle <= n["box"][3] and n["box"][0] < s["box"][0]]
            if row:
                found[row[-1]["text"]] = s["on"]
        if not senior.scroll():
            break
        time.sleep(0.3)
    return found


def set_switch(label, on):
    """[label]: the row's text, or the end of it. Settings must be open."""
    row = senior.scroll_to(lambda n: n["text"].endswith(label))
    middle = (row["box"][1] + row["box"][3]) / 2
    switch = next(n for n in senior.last if n["switch"] and n["box"][1] <= middle <= n["box"][3])
    if switch["on"] != on:
        senior.act(row, "click")
        time.sleep(0.4)


def open_tile(name):
    """Opens a screen from Home, on whichever page its tile is."""
    senior.go(HOME)
    for _ in range(6):
        tile = senior.find(name)
        if tile:
            break
        senior.scroll()
        time.sleep(0.6)
    else:
        raise NotFound(f"no tile {name}")
    senior.act(tile, "click", danger=name == T["noodinfo"])  # "Emergency Info" only opens the medical card
    time.sleep(1.2)
    if senior.find("SOS HELP NEEDED"):
        raise AssertionError(f"{name} did not open")


# Not on Home on the test phone: they get a tile for the test.
EXTRA_TILES = ["weer", "zaklamp", "vergrootglas", "notities", "radio", "stappen"]


def visit_screens(keys):
    for key in keys:
        def visit():
            open_tile(T[key])
            senior.picture("screen-" + key)
            senior.scroll()
            senior.go(BACK)
            senior.wait("SOS HELP NEEDED")
        check(f"screen {T[key]}, Back to Home", visit)


def screens():
    visit_screens(["wekker", "agenda", "medicijnen_2", "noodinfo", "hulp_op_afstand"])


def more_screens():
    def tiles():
        open_settings()
        for t in EXTRA_TILES:
            set_switch(T[t], True)
    check("six more tiles on Home", tiles)
    try:
        visit_screens(EXTRA_TILES)

        def note():
            open_tile(T["notities"])
            senior.press(T["nieuwe_notitie"])
            title, text = [n for n in senior.nodes() if n["edit"]][:2]
            senior.type(title, "TEST title")
            senior.type([n for n in senior.nodes() if n["edit"]][1], "TEST text")
            senior.press(T["opslaan_2"])
            senior.press("TEST title")
            senior.picture("note")
        check("write a note and open it", note)

        def lamp():
            open_tile(T["zaklamp"])
            senior.press(T["zet_aan"])
            senior.wait(T["zet_uit"])
            senior.press(T["zet_uit"])
            senior.wait(T["zet_aan"])
        check("flashlight on and off", lamp)
    finally:
        def tiles_away():
            open_settings()
            for t in EXTRA_TILES:
                set_switch(T[t], False)
        check("the six tiles away again", tiles_away)


LANGUAGES = {"Nederlands": "nl", "Français": "fr", "Deutsch": "de", "Türkçe": "tr", "العربية": "ar", "Italiano": "it",
             "Русский": "ru", "Español": "es", "English": "en"}


def languages():
    """Every language from Settings; English again at the end."""
    open_settings()
    try:
        for name, code in LANGUAGES.items():
            def switch():
                senior.press_far(name)
                time.sleep(0.8)
                senior.scroll_to(texts(ROOT / "app/src/main/res", code)["scherm_stijl"])
                senior.picture("language-" + code)
            check(f"language {name}", switch)
    finally:
        senior.press_far("English")


def slide(title, value):
    """Moves the slider under [title] in Nanny's settings."""
    head = nanny.scroll_to(title, pkg=CAREGIVER)
    below = [n for n in nanny.last if n.get("range") and n["box"][1] >= head["box"][1]]
    if not below:
        nanny.scroll()
        head = nanny.wait(title, pkg=CAREGIVER)
        below = [n for n in nanny.last if n.get("range") and n["box"][1] >= head["box"][1]]
    if not nanny.act(min(below, key=lambda n: n["box"][1]), "progress", str(float(value))):
        raise AssertionError(f"slider {title} did not move")


def on_off(row, on):
    """The On or Off button next to [row] in Nanny."""
    label = nanny.scroll_to(row, pkg=CAREGIVER)
    middle = (label["box"][1] + label["box"][3]) / 2
    buttons = [n for n in nanny.last if n["text"] == N["on" if on else "off"]]
    nanny.act(min(buttons, key=lambda n: abs((n["box"][1] + n["box"][3]) / 2 - middle)), "click")


def ring_volume():
    return re.search(r"Volume: (\d+/\d+)", command_text(lambda: command("nav_dashboard", N["sync"], T["rc_status"])))[1]


def command_text(run_it):
    run_it()
    return newest()[0]


def pin2():
    """Commands that change something and are put back: 13 messages."""
    check("ring volume 5", lambda: command("nav_settings", lambda: slide(N["ringtone_volume"], 5), T["rc_volume_level"].replace("%1$d", "5")))
    check("ring volume 10", lambda: command("nav_settings", lambda: slide(N["ringtone_volume"], 10), T["rc_volume_level"].replace("%1$d", "10")))
    for name, row, tab, text in (("silent mode", N["silent_mode"], "nav_settings", T["rc_silent_mode"]),
                                 ("lock the settings", N["lock_settings"], "nav_safety", None)):
        for on in (True, False):
            reply = f"{text} {T['rc_on' if on else 'rc_off']}" if text else T["rc_settings_locked" if on else "rc_settings_open"]
            check(f"{name} {'on' if on else 'off'}", lambda: command(tab, lambda: on_off(row, on), reply))
    check("SOS bar away", lambda: command("nav_safety", N["sos_bar_hide"], T["rc_sos_bar"]))
    check("SOS bar back", lambda: command("nav_safety", N["sos_bar_show"], T["rc_sos_bar"]))

    def medicine():
        type_in(N["medication_name"], "TEST")
        nanny.press_far(N["remind"], pkg=CAREGIVER)
    check("add a medicine", lambda: command("nav_care", medicine, T["rc_med_added"]))

    def stock():
        type_in(N["stock_item_name"], "TEST")
        type_in(N["stock_amount"], "7")
        nanny.press_far(N["update"], pkg=CAREGIVER)
    check("its stock", lambda: command("nav_care", stock, T["rc_stock_updated"]))

    def alarm():
        type_in(N["alarm_label"], "TEST")
        nanny.press_far(N["set_alarm"], pkg=CAREGIVER)
    check("set an alarm", lambda: command("nav_care", alarm, T["rc_alarm_set"].split("%")[0]))
    print("commands left this hour:", commands_left())


def delete_entry(tile):
    """Deletes the TEST entries on a screen: the bin next to them, and the question after it."""
    if not senior.find(T["terug_naar_start"]) or not senior.find(T[tile]):
        open_tile(T[tile])
    for _ in range(6):
        entry = senior.find("TEST", whole=False)
        if not entry:
            return
        middle = (entry["box"][1] + entry["box"][3]) / 2
        bins = [n for n in senior.last if n["click"] and n["box"][0] > entry["box"][2] and n["box"][1] - 200 < middle < n["box"][3] + 200]
        if not bins:
            raise AssertionError("no bin next to TEST: " + private(senior.words())[-200:])
        senior.act(max(bins, key=lambda n: n["box"][0]), "click")
        time.sleep(0.8)
        yes = senior.find(lambda n: n["text"].strip().upper() in {T[k].upper() for k in ("verwijderen", "verwijderen_3", "verwijder_2") if k in T} and n["text"])
        if yes:
            senior.act(yes, "click")
            time.sleep(0.8)
    raise AssertionError("TEST is still there")


def cleanup():
    set_tiles(["notities"], True)
    try:
        for tile in ("notities", "medicijnen_2", "wekker"):
            check(f"delete TEST from {T[tile]}", lambda: delete_entry(tile))
    finally:
        set_tiles(["notities"], False)


def set_tiles(keys, on):
    open_settings()
    for key in keys:
        set_switch(T[key], on)


def stop_calling():
    """Whatever happened in the SOS test: no more calls, and "false alarm" to whoever got the alarm."""
    for _ in range(3):
        for text in (T["ophangen"], T["ik_ben_veilig"]):
            button = senior.find(text)
            if button:
                senior.act(button, "click", danger=True)
                time.sleep(2)


def sos():
    """A REAL alarm: every SOS contact gets a message with the location, a call, and then "false alarm".
    Only with the consent of whoever they are, and only when no SIM can send an SMS or dial."""
    if "READY" in senior.shell("getprop gsm.sim.state") or "LOADED" in senior.shell("getprop gsm.sim.state"):
        raise SystemExit("there is a SIM card: SMS and phone calls would go out too")
    senior.shell("logcat -c -b main")

    def press_sos():
        senior.go(HOME)
        senior.act(senior.wait(T["sos_hulp_nodig"]), "click", danger=True)
        senior.wait(T["sos_alarm_wordt_verstuurd_over"], seconds=4)

    def log(what):
        return senior.shell(f"logcat -d -v brief -s SOSService | grep -E '{what}'")

    def cancelled():
        press_sos()
        senior.picture("sos-countdown")
        senior.act(senior.wait(T["stop_annuleer"], seconds=2), "click", danger=True)
        time.sleep(7)
        if log("SOS result|SOS call"):
            raise AssertionError("the alarm went out after cancelling")
        senior.wait(T["sos_hulp_nodig"])
    check("SOS cancelled in time: nothing is sent", cancelled)
    if not results[-1]:
        stop_calling()
        raise SystemExit("cancelling failed, so an alarm may have gone out already: not sending another one")

    def alarm():
        telegram_chat()
        press_sos()
        senior.wait(T["ophangen"], seconds=45)
        senior.picture("sos-calling")
        nanny.wait("🆘", whole=False, seconds=10)
        result = log("SOS result")
        senior.press(T["ophangen"])
        senior.wait(T["sos_ask_stop_title"], seconds=15)
        senior.picture("sos-ask")
        senior.press(T["ik_ben_veilig"])
        nanny.wait(T["sos_false_alarm_msg"], whole=False, seconds=20)
        time.sleep(6)
        if in_call():
            raise AssertionError("it goes on calling after \"I am safe\"")
        return result.split("SOS result:")[-1].strip()
    try:
        check("real SOS: message, call, hang up, I am safe, false alarm", alarm)
    finally:
        stop_calling()


def next_alarm(action):
    """When Android will send [action] next ("12-30 07:30"), from the phone's own list of alarms."""
    found = []
    for block in re.split(r"(?=\n\s+(?:RTC_WAKEUP|RTC|ELAPSED\w*) #\d+: Alarm\{)", senior.shell("dumpsys alarm")):
        m = re.search(r"origWhen (\d{13}) .* " + re.escape(LAUNCHER) + r"\}", block)
        if m and f":{LAUNCHER}.{action}" in block:  # Android lists them by the intent's action, not by receiver
            found.append(time.strftime("%m-%d %H:%M", time.localtime(int(m[1]) / 1000)))
    return sorted(found)


def ring():
    """An alarm and a medicine for two minutes ahead, set by Nanny: both go off, and the alarm is set for tomorrow."""
    at = time.localtime(time.time() + 150)
    clock = time.strftime("%H:%M", at)

    def alarm():
        type_in(N["alarm_time"], clock)
        type_in(N["alarm_label"], "TEST alarm")
        nanny.press_far(N["set_alarm"], pkg=CAREGIVER)
    check(f"alarm for {clock}", lambda: command("nav_care", alarm, T["rc_alarm_set"].split("%")[0]))

    def rings():
        senior.go(HOME)
        senior.wait("TEST alarm", whole=False, seconds=200)
        senior.picture("alarm-rings")
        senior.press(T["uitzetten"])
        wait_until(lambda: not senior.find(T["uitzetten"]), "the alarm screen stayed")
        time.sleep(1)
        return "next: " + (", ".join(next_alarm("ALARM_ACTION")) or "none")
    check("the alarm rings and can be switched off", rings)

    def tomorrow():
        days = time.strftime("%m-%d", time.localtime(time.time() + 86400))
        times = next_alarm("ALARM_ACTION")
        if f"{days} {clock}" not in times:
            raise AssertionError(f"not set for tomorrow {clock}: {times}")
    check("it is set for tomorrow", tomorrow)

    at = time.localtime(time.time() + 150)
    pill = time.strftime("%H:%M", at)

    def medicine():
        type_in(N["medication_name"], "TEST")
        type_in(N["time_example"], pill)
        nanny.press_far(N["remind"], pkg=CAREGIVER)
    check(f"medicine for {pill}", lambda: command("nav_care", medicine, T["rc_med_added"]))

    def taken():
        senior.go(HOME)
        senior.wait(T["nu_ingenomen"], seconds=200)
        senior.picture("medicine-reminder")
        senior.press(T["nu_ingenomen"])
        wait_until(lambda: not senior.find(T["nu_ingenomen"]), "the reminder stayed")
        time.sleep(1.5)
        open_tile(T["medicijnen_2"])
        senior.wait("29", whole=False, seconds=5)  # one of the 30 pills is gone
        senior.picture("medicine-taken")
    check("the medicine reminder, taken", taken)


PARTS = {"ring": ring, "questions": questions, "sos": sos, "cleanup": cleanup, "calls": calls, "pin2": pin2, "screens": screens, "more_screens": more_screens, "languages": languages, "calls_out": calls_out, "calls_video": calls_video, "video": record_video, "chat": chat, "screen_on": screen_on, "pin1": pin1, "commands": commands}


def coverage_file():
    """What the launcher has recorded since it started."""
    told = senior.shell(f"am broadcast -n {LAUNCHER}/.CoverageReceiver")
    if "bytes" not in told:
        return print("no coverage: this is not the coverage build")
    data = senior.adb("exec-out", "run-as", LAUNCHER, "cat", "files/coverage.ec", binary=True)
    folder = ROOT / "app/build/phone-coverage"
    folder.mkdir(parents=True, exist_ok=True)
    (folder / f"{time.strftime('%H%M%S')}-{'-'.join(sys.argv[1:])}.ec").write_bytes(data)
    print(f"coverage: {len(data)} bytes")


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    if not sys.argv[1:] or set(sys.argv[1:]) - set(PARTS):
        sys.exit("parts: " + ", ".join(PARTS))
    senior, nanny = Phone(SENIOR, "senior"), Phone(NANNY, "nanny")
    for p in (senior, nanny):
        if p.battery() < LOWEST_BATTERY:
            sys.exit(f"{p.name}: battery {p.battery()} %, stopping")
    with ThreadPoolExecutor() as both:
        list(both.map(Phone.start, (senior, nanny)))
    try:
        for part in sys.argv[1:]:
            print(f"== {part}")
            PARTS[part]()
    finally:
        coverage_file()
        senior.go(HOME)
        senior.stop()
        nanny.stop()
    print(f"{results.count(True)} ok, {results.count(False)} failed")
