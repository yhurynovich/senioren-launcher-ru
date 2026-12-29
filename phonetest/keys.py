"""The key that lets this computer, and only this one, drive the test phones: `python keys.py` makes it once.

It lives in the user folder, not in the repo. The app gets only the public half (build.gradle.kts), so build and
install the app again after making a new key; the old key then stops working.
"""
import base64
import os
import subprocess
import sys
from pathlib import Path

FOLDER = Path.home() / ".senioren-phonetest"
PRIVATE, PUBLIC = FOLDER / "private.pem", FOLDER / "public.pem"
PURPOSE = "senioren-phonetest-1"


def openssl(*args, data=None) -> bytes:
    git = Path(os.environ.get("ProgramFiles", "C:/Program Files")) / "Git/usr/bin/openssl.exe"
    r = subprocess.run([str(git) if git.exists() else "openssl", *args], input=data, capture_output=True)
    if r.returncode:
        raise RuntimeError("openssl: " + r.stderr.decode(errors="replace")[:200])
    return r.stdout


def sign(challenge: str) -> str:
    if not PRIVATE.exists():
        raise SystemExit("This computer has no key for the test app: run python keys.py, then build and install the app again.")
    return base64.b64encode(openssl("dgst", "-sha256", "-sign", str(PRIVATE), data=f"{PURPOSE}:{challenge}".encode())).decode()


def make():
    if PRIVATE.exists():
        sys.exit(f"There is a key already: {PRIVATE}. Delete it first if you want a new one.")
    FOLDER.mkdir(exist_ok=True)
    if os.name == "nt":  # only this Windows user, before the key is written
        user = f"{os.environ['USERDOMAIN']}\\{os.environ['USERNAME']}"
        subprocess.run(["icacls", str(FOLDER), "/inheritance:r", "/grant:r", f"{user}:(OI)(CI)F"], check=True, capture_output=True)
    else:
        FOLDER.chmod(0o700)
    openssl("genpkey", "-algorithm", "EC", "-pkeyopt", "ec_paramgen_curve:P-256", "-out", str(PRIVATE))
    openssl("pkey", "-in", str(PRIVATE), "-pubout", "-out", str(PUBLIC))
    print(f"made {PRIVATE}")


if __name__ == "__main__":
    make()
