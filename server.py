"""SongFinder desktop app: local web server + app window (Edge/Chrome app mode)."""
from __future__ import annotations

import json
import os
import subprocess
import sys
import threading
import time
import traceback
import urllib.parse
import urllib.request
import uuid
import webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import songfinder
import updater
from media import SongFinderError

HOST = "127.0.0.1"
PORTS = [8765, 8766, 8767, 8768]
APP_ID = "songfinder-2"
JOBS: dict[str, dict] = {}
LAST_PING = [time.time()]
HAD_PING = [False]
VERSION = updater.current_version(songfinder.resource_dir())
CHILDREN: dict = {"native": None, "browser": None}


def web_dir():
    return os.path.join(songfinder.resource_dir(), "web")


def data_dir():
    base = os.environ.get("LOCALAPPDATA") or os.path.join(os.path.expanduser("~"), ".local", "share")
    d = os.path.join(base, "SongFinder")
    os.makedirs(d, exist_ok=True)
    return d


def log(msg):
    try:
        with open(os.path.join(data_dir(), "songfinder.log"), "a", encoding="utf-8") as f:
            f.write(time.strftime("%Y-%m-%d %H:%M:%S ") + msg + "\n")
    except OSError:
        pass


INJECT = """<script>window.SF_PC=true;window.SF_VERSION=@@VERSION@@;window.SF_SELF_UPDATE=@@SELFUPD@@;setInterval(()=>fetch('/api/ping').catch(()=>{}),5000);fetch('/api/ping');</script>
<script>
"use strict";"""


UPLOADS: dict[str, dict] = {}


def upload_dir():
    d = os.path.join(data_dir(), "uploads")
    os.makedirs(d, exist_ok=True)
    return d


def clear_uploads():
    import shutil
    shutil.rmtree(os.path.join(data_dir(), "uploads"), ignore_errors=True)


def run_job(job_id, url, time_str, lang, duration=None, mode="one"):
    job = JOBS[job_id]

    def progress(stage):
        job["stage"] = stage

    def on_hit(off, song):
        job["hits"].append({"off": off, "title": song.get("title"), "artist": song.get("artist"),
                            "cover": song.get("cover")})
    name = None
    try:
        if url.startswith("upload:"):
            up = UPLOADS.get(url[7:])
            if not up:
                raise SongFinderError("file_gone")
            url, name = up["path"], up["name"]
        if mode == "all":
            job["result"] = songfinder.recognize_all(url, lang, progress=progress, on_hit=on_hit,
                                                     cancel=lambda: job["cancel"], display_name=name)
        else:
            job["result"] = songfinder.recognize(url, time_str, lang, progress=progress, duration=duration,
                                                 display_name=name)
    except SongFinderError as e:
        detail = e.detail
        if name and url.startswith(upload_dir()):
            detail = detail.replace(os.path.basename(url), name)
        job["error"] = {"code": e.code, "detail": detail[:1000]}
        log(f"error {e.code}: {url} @ {time_str}: {e.detail[:300]}")
    except Exception as e:  # noqa: BLE001
        job["error"] = {"code": "internal", "detail": f"{type(e).__name__}: {e}"}
        log("internal: " + traceback.format_exc())
    job["done"] = True
    job["finished"] = time.time()


class Handler(BaseHTTPRequestHandler):
    server_version = "SongFinder"

    def log_message(self, *a):
        pass

    def _send(self, code, body: bytes, ctype="application/json; charset=utf-8"):
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def _json(self, obj, code=200):
        self._send(code, json.dumps(obj, ensure_ascii=False).encode())

    def do_GET(self):
        u = urllib.parse.urlparse(self.path)
        path = u.path
        if path in ("/", "/index.html", "/callback"):
            with open(os.path.join(web_dir(), "index.html"), encoding="utf-8") as f:
                inject = INJECT.replace("@@VERSION@@", json.dumps(VERSION)).replace(
                    "@@SELFUPD@@", "true" if updater.can_self_update() else "false")
                html = f.read().replace('<script>\n"use strict";', inject, 1)
            return self._send(200, html.encode(), "text/html; charset=utf-8")
        static = {".png": "image/png", ".ico": "image/x-icon", ".json": "application/json"}
        name = path.lstrip("/")
        ext = os.path.splitext(name)[1]
        if ext in static and "/" not in name and ".." not in name:
            f = os.path.join(web_dir(), name)
            if os.path.isfile(f):
                with open(f, "rb") as fh:
                    return self._send(200, fh.read(), static[ext])
        if path == "/api/hello":
            return self._json({"app": APP_ID})
        if path == "/api/ping":
            LAST_PING[0] = time.time()
            HAD_PING[0] = True
            return self._json({"ok": True})
        if path == "/api/show":
            if not bring_to_front():
                threading.Thread(target=open_window, args=(self.server.server_port,), daemon=True).start()
            return self._json({"ok": True})
        if path == "/api/update/status":
            return self._json(dict(updater.STATE, version=VERSION, can_install=updater.can_self_update()))
        if path.startswith("/api/job/"):
            job = JOBS.get(path.rsplit("/", 1)[1])
            if not job:
                return self._json({"done": True, "error": {"code": "internal", "detail": "unknown job"}})
            since = int((urllib.parse.parse_qs(u.query).get("since") or ["0"])[0] or 0)
            out = {k: job.get(k) for k in ("stage", "done", "result", "error")}
            out["hits"] = job.get("hits", [])[since:]
            return self._json(out)
        if path == "/api/open":
            target = urllib.parse.parse_qs(u.query).get("u", [""])[0]
            if target.startswith(("https://", "http://")):
                webbrowser.open(target)
            return self._json({"ok": True})
        self._send(404, b"{}")

    def do_POST(self):
        if self.path not in ("/api/recognize", "/api/upload", "/api/update/install") \
                and not self.path.startswith("/api/cancel/"):
            return self._send(404, b"{}")
        # only accept requests from our own page
        origin = self.headers.get("Origin", "")
        if origin and not origin.startswith(f"http://{HOST}:"):
            return self._send(403, b"{}")
        if self.path == "/api/upload":
            return self.upload()
        if self.path == "/api/update/install":
            if updater.STATE["stage"] not in ("download", "install", "restart"):
                threading.Thread(target=updater.install, args=(VERSION, restart_into), daemon=True).start()
            return self._json({"ok": True})
        if self.path.startswith("/api/cancel/"):
            job = JOBS.get(self.path.rsplit("/", 1)[1])
            if job:
                job["cancel"] = True
            return self._json({"ok": True})
        n = int(self.headers.get("Content-Length", "0") or 0)
        data = json.loads(self.rfile.read(n) or b"{}")
        job_id = uuid.uuid4().hex
        JOBS[job_id] = {"stage": "start", "done": False, "hits": [], "cancel": False}
        for k in [k for k, v in JOBS.items() if v.get("done") and time.time() - v.get("finished", 0) > 600]:
            JOBS.pop(k, None)
        threading.Thread(target=run_job, daemon=True,
                         args=(job_id, data.get("url", ""), str(data.get("time", "0")), data.get("lang", "de"),
                               str(data.get("duration") or ""), data.get("mode") or "one")).start()
        self._json({"job": job_id})


    def upload(self):
        """Receive a file from the page (raw body) and keep it for recognition."""
        n = int(self.headers.get("Content-Length", "0") or 0)
        if n <= 0 or n > 4 * 1024 ** 3:
            return self._json({"error": {"code": "bad_file", "detail": str(n)}}, 400)
        name = urllib.parse.unquote(self.headers.get("X-Filename", "") or "Datei")[:200]
        ext = os.path.splitext(name)[1][:10].lower()
        if not ext.replace(".", "").isalnum():
            ext = ""
        fid = uuid.uuid4().hex
        path = os.path.join(upload_dir(), fid + ext)
        left = n
        with open(path, "wb") as f:
            while left > 0:
                chunk = self.rfile.read(min(left, 1 << 20))
                if not chunk:
                    break
                f.write(chunk)
                left -= len(chunk)
        if left:
            os.remove(path)
            return self._json({"error": {"code": "bad_file", "detail": "incomplete"}}, 400)
        # keep only the most recent few uploads on disk
        for old in sorted(UPLOADS, key=lambda k: UPLOADS[k]["t"])[:-3]:
            try:
                os.remove(UPLOADS.pop(old)["path"])
            except OSError:
                pass
        UPLOADS[fid] = {"path": path, "name": name, "t": time.time()}
        return self._json({"token": "upload:" + fid, "name": name})


def restart_into(exe):
    """Called by the updater once the new EXE is in place: start it and quit this instance."""
    log(f"update installed, restarting {exe}")
    updater.start_new_instance(exe)

    def bye():
        time.sleep(1.5)                 # let the page receive the "restart" status
        for p in CHILDREN.values():
            try:
                if p is not None and p.poll() is None:
                    p.terminate()
            except Exception:  # noqa: BLE001
                pass
        clear_uploads()
        os._exit(0)
    threading.Thread(target=bye, daemon=True).start()


def find_app_browser():
    if os.name != "nt":
        for c in ("microsoft-edge", "google-chrome", "chromium", "chromium-browser"):
            p = __import__("shutil").which(c)
            if p:
                return p
        return None
    roots = [os.environ.get(k) for k in ("ProgramFiles(x86)", "ProgramFiles", "LOCALAPPDATA")]
    rels = [r"Microsoft\Edge\Application\msedge.exe", r"Google\Chrome\Application\chrome.exe",
            r"BraveSoftware\Brave-Browser\Application\brave.exe"]
    for rel in rels:
        for root in roots:
            if root and os.path.exists(os.path.join(root, rel)):
                return os.path.join(root, rel)
    return None


def open_window(port):
    url = f"http://{HOST}:{port}/"
    exe = find_app_browser()
    if exe:
        profile = os.path.join(data_dir(), "window")
        args = [exe, f"--app={url}", f"--user-data-dir={profile}", "--window-size=560,900",
                "--no-first-run", "--no-default-browser-check", "--disable-features=Translate"]
        try:
            return subprocess.Popen(args, **songfinder._popen_kwargs())
        except OSError:
            pass
    webbrowser.open(url)
    return None


NATIVE = {"win": None}


def run_native_window(port) -> bool:
    """Own app window (WebView2) so the taskbar shows SongFinder's icon. False if unavailable."""
    try:
        import webview
    except Exception as e:  # noqa: BLE001
        log(f"pywebview unavailable: {e}")
        return False
    try:
        icon = os.path.join(songfinder.resource_dir(), "icon.ico")
        win = webview.create_window("SongFinder", f"http://{HOST}:{port}/", width=560, height=900,
                                    min_size=(380, 560), background_color="#0A0A0C")
        NATIVE["win"] = win
        webview.start(gui="edgechromium", private_mode=False,
                      storage_path=os.path.join(data_dir(), "webview2"), icon=icon)
        # wait for running recognitions? no: window closed -> quit
        return True
    except Exception as e:  # noqa: BLE001
        log(f"native window failed, falling back to browser window: {e}")
        NATIVE["win"] = None
        return False


def native_cmd(port):
    if getattr(sys, "frozen", False):
        return [sys.executable, "--native-window", str(port)]
    return [sys.executable, os.path.abspath(__file__), "--native-window", str(port)]


def run_native_child(port) -> bool:
    """Run the native window in a child process, so a missing WebView2/.NET can never crash us.

    Returns True when the window was used and has been closed, False to fall back to Edge."""
    try:
        child = subprocess.Popen(native_cmd(port))
        CHILDREN["native"] = child
    except OSError as e:
        log(f"native child failed to start: {e}")
        return False
    started = time.time()
    while child.poll() is None:
        time.sleep(0.5)
    code = child.returncode
    if code == 0:
        return True
    log(f"native window exited with {code} after {time.time() - started:.1f}s")
    # crashed right away -> fall back; crashed later -> also reopen in the browser window
    return False


def bring_to_front():
    if os.name != "nt":
        return False
    try:
        import winicon
        import ctypes
        wins = winicon.find_windows()
        for h in wins:
            ctypes.windll.user32.ShowWindow(h, 9)  # SW_RESTORE
            ctypes.windll.user32.SetForegroundWindow(h)
        return bool(wins)
    except Exception:  # noqa: BLE001
        return False


def existing_instance():
    for port in PORTS:
        try:
            with urllib.request.urlopen(f"http://{HOST}:{port}/api/hello", timeout=1) as r:
                if json.loads(r.read()).get("app") == APP_ID:
                    return port
        except Exception:  # noqa: BLE001
            continue
    return None


def main():
    if "--after-update" in sys.argv:
        try:
            updater.wait_for_exit(int(sys.argv[sys.argv.index("--after-update") + 1]))
        except (ValueError, IndexError):
            pass
    updater.cleanup_old()
    port = existing_instance()
    if port:
        urllib.request.urlopen(f"http://{HOST}:{port}/api/show", timeout=3).read()
        return
    httpd = None
    for port in PORTS:
        try:
            httpd = ThreadingHTTPServer((HOST, port), Handler)
            break
        except OSError:
            continue
    if httpd is None:
        log("no free port")
        return
    clear_uploads()
    threading.Thread(target=httpd.serve_forever, daemon=True).start()
    log(f"started on {port}")
    if "--no-window" in sys.argv:
        print(f"http://{HOST}:{port}/")
        httpd_thread_wait()
        return
    if os.name == "nt" and "--edge" not in sys.argv and run_native_child(port):
        httpd.shutdown()
        clear_uploads()
        return
    proc = open_window(port)
    CHILDREN["browser"] = proc
    stop_icon = threading.Event()
    if os.name == "nt":
        import winicon
        threading.Thread(target=winicon.watch, daemon=True,
                         args=(os.path.join(songfinder.resource_dir(), "icon.ico"), data_dir(),
                               sys.executable, stop_icon)).start()
    # Keep running while the window is open (or while the page keeps pinging).
    start = time.time()
    while True:
        time.sleep(1)
        window_alive = proc is not None and proc.poll() is None
        busy = any(not j.get("done") for j in JOBS.values())
        idle = time.time() - LAST_PING[0]
        if window_alive or busy:
            continue
        # window process ended (or plain browser tab): rely on heartbeat
        limit = 20 if proc is not None else 180
        if (HAD_PING[0] and idle > limit) or (not HAD_PING[0] and time.time() - start > 120):
            break
    stop_icon.set()
    httpd.shutdown()
    clear_uploads()


def httpd_thread_wait():
    try:
        while True:
            time.sleep(3600)
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    if "--native-window" in sys.argv:
        p = int(sys.argv[sys.argv.index("--native-window") + 1])
        sys.exit(0 if run_native_window(p) else 3)
    main()
