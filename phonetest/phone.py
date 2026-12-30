"""Drives one phone over ADB through the phonetest app (Driver.kt): read the screen, press, type, take pictures."""
import json
import os
import re
import socket
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SHOTS = ROOT / "app/build/device-check/phonetest"  # git-ignored: pictures can show names and places
ADB = os.path.join(os.environ["LOCALAPPDATA"], "Android", "Sdk", "platform-tools", "adb.exe")
import keys  # noqa: E402  (next to this file)

APK = ROOT / "phonetest/build/outputs/apk/debug/phonetest-debug.apk"
BACK, HOME, RECENTS, NOTIFICATIONS = 1, 2, 3, 4  # AccessibilityService.GLOBAL_ACTION_*


# Never pressed by accident: SOS (it alarms real people), emergency numbers, Nanny's "Upgrade launcher".
DANGER = re.compile(r"\bSOS\b|\b(911|112)\b|emergency|upgrade|YES, ACTIVATE", re.I)


class NotFound(AssertionError):
    pass


def texts(res: Path, lang: str) -> dict:
    """An app's own texts: the default ones, replaced by those of [lang]."""
    found = {}
    for folder in ("values", f"values-{lang}"):
        for file in sorted((res / folder).glob("*.xml")):
            for s in ET.parse(file).getroot().iter("string"):
                t = "".join(s.itertext())
                t = re.sub(r"\\u([0-9a-fA-F]{4})", lambda m: chr(int(m[1], 16)), t)
                found[s.get("name")] = re.sub(r"\\(.)", lambda m: {"n": "\n"}.get(m[1], m[1]), t).strip().strip('"')
    return found


class Phone:
    def __init__(self, serial: str, name: str):
        self.serial, self.name, self.port = serial, name, None
        self.driver = self.link = None

    def adb(self, *args, binary=False, timeout=30):
        r = subprocess.run([ADB, "-s", self.serial, *args], capture_output=True, timeout=timeout)
        return r.stdout if binary else (r.stdout + r.stderr).decode("utf-8", "replace").strip()

    def shell(self, command, **kw):
        return self.adb("shell", command, **kw)

    def battery(self) -> int:
        return int(re.search(r"level: (\d+)", self.shell("dumpsys battery"))[1])

    def start(self):
        self.shell("am force-stop com.seniorenlauncher.phonetest")
        self.driver = subprocess.Popen(
            [ADB, "-s", self.serial, "shell", "am instrument -w com.seniorenlauncher.phonetest/.Driver"],
            stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        # ADB picks a free port: another program can't sit waiting on a known one.
        self.port = int(self.adb("forward", "tcp:0", "localabstract:phonetest").split()[-1])
        for _ in range(40):
            try:
                self.link = self._connect()
                self.wake()
                time.sleep(1)
                return self
            except (OSError, ValueError):  # ADB accepts the connection before the app listens: empty answer
                time.sleep(0.25)
        self.driver.kill()
        raise RuntimeError(f"{self.name}: the test app did not start: {self.driver.stdout.read().decode(errors='replace')}")

    def _connect(self):
        s = socket.create_connection(("127.0.0.1", self.port), timeout=30)
        with s:  # the file keeps the connection open; closing the file then really closes it
            link = s.makefile("rw", encoding="utf-8", newline="\n")
        challenge = json.loads(link.readline())["challenge"]  # empty while the app is still starting: ValueError
        link.write(json.dumps({"signature": keys.sign(challenge)}) + "\n")
        link.flush()
        try:
            accepted = link.readline()
        except ConnectionError:
            accepted = ""
        if not accepted:
            self.driver.kill()
            raise SystemExit(f"{self.name}: the test app refused this computer's key. Build and install the app again.")
        return link

    def wake(self):
        """Screen on. Xiaomi drops the request to keep it on after a while, so nodes() repeats it."""
        self.ask(do="wake")
        self.woken = time.time()
        if "isKeyguardShowing=true" in self.shell("dumpsys window | grep isKeyguardShowing"):
            self.shell("wm dismiss-keyguard")  # a swipe lock only; a PIN stays the owner's to enter
            time.sleep(1)

    def stop(self):
        try:
            self.ask(do="quit")
            self.link.close()  # the test app only stops once the connection is closed
            self.driver.wait(10)
        except Exception:
            self.driver.kill()
        self.adb("forward", "--remove", f"tcp:{self.port}")

    def ask(self, **request) -> dict:
        self.link.write(json.dumps(request) + "\n")
        self.link.flush()
        answer = json.loads(self.link.readline())
        if "error" in answer:
            raise RuntimeError(f"{self.name}: {request}: {answer['error']}")
        return answer

    # -- reading the screen

    def nodes(self) -> list:
        if time.time() - self.woken > 15:
            self.wake()
        # Without the status bar and navigation buttons: those show other apps' notifications.
        self.last = [n for n in self.ask(do="dump")["nodes"] if n["pkg"] != "com.android.systemui"]
        return self.last

    def app(self) -> str:
        """The app in front."""
        m = re.search(r"mCurrentFocus=Window\{\S+ \S+ ([^/}\s]+)", self.shell("dumpsys window | grep mCurrentFocus"))
        return m[1] if m else ""

    def words(self) -> str:
        """All text on the screen."""
        return "\n".join(t for n in self.nodes() for t in (n["text"], n["desc"]) if t)

    @staticmethod
    def _match(n, want, whole):
        if callable(want):
            return want(n)
        for t in (n["text"], n["desc"]):
            if (t.strip().lower() == want.lower()) if whole else (want.lower() in t.lower()):
                return True
        return False

    def find(self, want, whole=True, pkg=None):
        for n in self.nodes():
            if self._match(n, want, whole) and (pkg is None or n["pkg"] == pkg):
                return n
        return None

    def wait(self, want, whole=True, seconds=10, pkg=None):
        end = time.time() + seconds
        while True:
            n = self.find(want, whole, pkg)
            if n:
                return n
            if time.time() > end:
                raise NotFound(f"{self.name}: {want if isinstance(want, str) else 'what was looked for'!r} not on the screen")
            time.sleep(0.4)

    def scroll_to(self, want, whole=True, pkg=None, most=25):
        """Finds [want], scrolling down from where the list is now; back to the top first when needed."""
        for direction in ("forward", "backward", "forward"):
            for _ in range(most):
                n = self.find(want, whole, pkg)
                if n:
                    return n
                if not self.scroll(direction):
                    break
                time.sleep(0.3)
        raise NotFound(f"{self.name}: {want!r} not found by scrolling")

    # -- doing things

    def act(self, node, action, text="", danger=False) -> bool:
        if action in ("click", "long") and not danger:
            l, t, r, b = node["box"]
            # The words on the button itself: what was asked for, and anything drawn inside its box.
            near = [n for n in self.last if n["box"][0] >= l and n["box"][1] >= t and n["box"][2] <= r and n["box"][3] <= b]
            for n in [node] + near:
                if DANGER.search(n["text"] + " " + n["desc"]):
                    raise AssertionError(f"{self.name}: refused to press {n['text'] or n['desc']!r}")
            if action == "click" and 16 in node["actions"]:
                action = "16"  # Telegram's rows can be pressed but don't say they are clickable
        return self.ask(do="act", node=node["n"], action=action, text=text)["ok"]

    def press(self, want, whole=True, seconds=10, pkg=None):
        if not self.act(self.wait(want, whole, seconds, pkg), "click"):
            raise AssertionError(f"{self.name}: {want!r} could not be pressed")
        time.sleep(0.6)

    def press_far(self, want, whole=True, pkg=None):
        if not self.act(self.scroll_to(want, whole, pkg), "click"):
            raise AssertionError(f"{self.name}: {want!r} could not be pressed")
        time.sleep(0.6)

    def type(self, node, text):
        if not self.act(node, "text", text):
            raise AssertionError(f"{self.name}: could not type")
        time.sleep(0.3)

    def scroll(self, direction="forward") -> bool:
        lists = [n for n in self.nodes() if n["scroll"]]
        if not lists:
            return False
        big = max(lists, key=lambda n: (n["box"][2] - n["box"][0]) * (n["box"][3] - n["box"][1]))
        return self.act(big, direction)

    def go(self, action):
        self.ask(do="global", action=action)
        time.sleep(0.8)

    def picture(self, name) -> Path:
        SHOTS.mkdir(parents=True, exist_ok=True)
        path = SHOTS / f"{self.name}-{name}.png"
        path.write_bytes(self.adb("exec-out", "screencap", "-p", binary=True))
        return path
