"""In-app updates for the Windows app: check Download/version.json, download, swap the EXE, restart."""
from __future__ import annotations

import hashlib
import json
import os
import subprocess
import sys
import threading
import time
import urllib.request

REPO_RAW = "https://raw.githubusercontent.com/notnixxus/Song_Finder/main/"
MANIFEST_URL = REPO_RAW + "Download/version.json"
ALLOWED_PREFIXES = ("https://github.com/notnixxus/Song_Finder/", "https://raw.githubusercontent.com/notnixxus/Song_Finder/")
# for testing only: SONGFINDER_UPDATE_MANIFEST=http://127.0.0.1:9999/version.json
_TEST = os.environ.get("SONGFINDER_UPDATE_MANIFEST", "")
if _TEST.startswith("http://127.0.0.1:"):
    MANIFEST_URL = _TEST
    ALLOWED_PREFIXES = ALLOWED_PREFIXES + (_TEST.rsplit("/", 1)[0] + "/",)
STATE = {"stage": "idle", "pct": 0, "error": None}


def current_version(resource_dir: str) -> str:
    for d in (resource_dir, os.path.dirname(os.path.abspath(__file__))):
        try:
            with open(os.path.join(d, "VERSION"), encoding="utf-8") as f:
                return f.read().strip()
        except OSError:
            continue
    return "0"


def vtuple(v: str) -> tuple:
    out = []
    for part in str(v).strip().lstrip("vV").split("."):
        digits = "".join(c for c in part if c.isdigit())
        out.append(int(digits or 0))
    return tuple(out + [0] * (4 - len(out)))


def is_newer(latest: str, current: str) -> bool:
    return vtuple(latest) > vtuple(current)


def fetch_manifest(timeout=15) -> dict:
    req = urllib.request.Request(MANIFEST_URL + f"?t={int(time.time())}",
                                 headers={"User-Agent": "SongFinder-Updater", "Cache-Control": "no-cache"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return json.loads(r.read().decode("utf-8"))


def can_self_update() -> bool:
    return os.name == "nt" and getattr(sys, "frozen", False)


def _download(url: str, dest: str, expected_size: int | None):
    req = urllib.request.Request(url, headers={"User-Agent": "SongFinder-Updater"})
    h = hashlib.sha256()
    got = 0
    with urllib.request.urlopen(req, timeout=60) as r, open(dest, "wb") as f:
        total = int(r.headers.get("Content-Length") or 0) or (expected_size or 0)
        while True:
            chunk = r.read(1 << 16)
            if not chunk:
                break
            f.write(chunk)
            h.update(chunk)
            got += len(chunk)
            if total:
                STATE["pct"] = min(99, int(got * 100 / total))
    return got, h.hexdigest()


def install(current: str, on_restart):
    """Run in a thread. on_restart(new_exe_path) is called once the new EXE is in place."""
    STATE.update(stage="download", pct=0, error=None)
    try:
        if not can_self_update():
            raise RuntimeError("not_frozen")
        man = fetch_manifest()
        if not is_newer(man.get("version", "0"), current):
            raise RuntimeError("no_update")
        info = man.get("exe") or {}
        url, sha, size = info.get("url", ""), (info.get("sha256") or "").lower(), info.get("size")
        if not url.startswith(ALLOWED_PREFIXES) or len(sha) != 64:
            raise RuntimeError("bad_manifest")
        exe = sys.executable
        folder = os.path.dirname(exe)
        new = os.path.join(folder, "SongFinder.update.exe")
        got, digest = _download(url, new, size)
        if digest != sha or (size and got != size):
            os.remove(new)
            raise RuntimeError("checksum")
        STATE.update(stage="install", pct=100)
        old = os.path.join(folder, os.path.splitext(os.path.basename(exe))[0] + ".old.exe")
        try:
            if os.path.exists(old):
                os.remove(old)
        except OSError:
            old = old[:-8] + f".old{int(time.time())}.exe"
        os.replace(exe, old)          # a running EXE may be renamed on Windows, just not overwritten
        try:
            os.replace(new, exe)
        except OSError:
            os.replace(old, exe)
            raise
        STATE.update(stage="restart")
        on_restart(exe)
    except Exception as e:  # noqa: BLE001
        msg = str(e) or type(e).__name__
        STATE.update(stage="error", error=msg if msg in ("not_frozen", "no_update", "bad_manifest", "checksum")
                     else "download_failed: " + msg[:200])


def start_new_instance(exe: str):
    env = dict(os.environ)
    env["PYINSTALLER_RESET_ENVIRONMENT"] = "1"   # independent instance, not a child of this one
    for k in [k for k in env if k.startswith("_PYI") or k == "_MEIPASS2"]:
        env.pop(k, None)
    flags = 0x00000008 | 0x00000200  # DETACHED_PROCESS | CREATE_NEW_PROCESS_GROUP
    subprocess.Popen([exe, "--after-update", str(os.getpid())], env=env, close_fds=True, creationflags=flags,
                     cwd=os.path.dirname(exe))


def cleanup_old(exe: str | None = None):
    """Delete SongFinder.old*.exe left over from an update (retries while the old process exits)."""
    exe = exe or sys.executable
    folder = os.path.dirname(exe)
    base = os.path.splitext(os.path.basename(exe))[0]

    def run():
        for _ in range(10):
            left = 0
            for name in os.listdir(folder):
                if name.startswith(base + ".old") and name.endswith(".exe") or name == "SongFinder.update.exe":
                    try:
                        os.remove(os.path.join(folder, name))
                    except OSError:
                        left += 1
            if not left:
                return
            time.sleep(3)
    if getattr(sys, "frozen", False):
        threading.Thread(target=run, daemon=True).start()


def wait_for_exit(pid: int, timeout=30):
    """Wait until the previous instance (pid) has exited."""
    end = time.time() + timeout
    if os.name == "nt":
        import ctypes
        k = ctypes.windll.kernel32
        h = k.OpenProcess(0x00100000, False, pid)  # SYNCHRONIZE
        if h:
            k.WaitForSingleObject(h, int(timeout * 1000))
            k.CloseHandle(h)
        return
    while time.time() < end:
        try:
            os.kill(pid, 0)
        except OSError:
            return
        time.sleep(0.3)


def make_manifest(version: str, exe: str | None, apk: str | None, notes_de: str, notes_en: str) -> dict:
    def entry(path, name):
        h = hashlib.sha256()
        with open(path, "rb") as f:
            for chunk in iter(lambda: f.read(1 << 20), b""):
                h.update(chunk)
        return {"url": "https://github.com/notnixxus/Song_Finder/raw/main/Download/" + name,
                "sha256": h.hexdigest(), "size": os.path.getsize(path)}
    m = {"version": version, "notes": {"de": notes_de, "en": notes_en}}
    if exe:
        m["exe"] = entry(exe, "SongFinder.exe")
    if apk:
        m["apk"] = entry(apk, "SongFinder.apk")
    return m


if __name__ == "__main__":
    # python updater.py manifest VERSION_FILE EXE APK "Notizen" "Notes"  -> prints version.json
    if len(sys.argv) >= 7 and sys.argv[1] == "manifest":
        ver = open(sys.argv[2], encoding="utf-8").read().strip()
        print(json.dumps(make_manifest(ver, sys.argv[3], sys.argv[4], sys.argv[5], sys.argv[6]),
                         ensure_ascii=False, indent=2))
