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
        senior.press(T["berichten"])
        senior.press(CHAT)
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


def pin1():
    minutes = N["minutes_short"].replace("%1$s", "1")
    check("screen timeout: 1 minute", lambda: command("nav_settings", minutes, T["rc_screen_timeout_set"],
                                                      done=lambda: expect("timeout", setting("screen_off_timeout"), "60000")))
    screen_on()

    def message():
        type_in(N["screen_message_hint"], "TEST hello from the test")
        nanny.press(N["send"], pkg=CAREGIVER)
    check("message on the screen", lambda: command("nav_dashboard", message, T["rc_message_shown"], screen=T["bericht"]))
    print("commands left this hour:", commands_left())


# ---- The official Telegram app on the caregiver's phone

TELEGRAM = "org.telegram.messenger"
SENIOR_NAME = PRIVATE["senior_in_telegram"]  # the senior's account, as the caregiver's Telegram shows it
MEDIA = "/sdcard/Pictures/phonetest"


def telegram_chat():
    """Opens the chat with the senior by phone number, so the list with other chats never shows."""
    if nanny.app() == TELEGRAM and nanny.find(SENIOR_NAME) and nanny.find("Attach media"):
        return
    nanny_tab("nav_dashboard")
    number = next(n["text"] for n in nanny.nodes() if re.match(r"\+\d", n["text"]))
    nanny.shell(f'am start -a android.intent.action.VIEW -d "tg://resolve?phone={re.sub(r"[^0-9]", "", number)}" -p {TELEGRAM}')
    nanny.wait(SENIOR_NAME, pkg=TELEGRAM)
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


PARTS = {"video": record_video, "chat": chat, "screen_on": screen_on, "pin1": pin1, "commands": commands}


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
