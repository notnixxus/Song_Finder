<p align="center"><img src="docs/banner.png" alt="SongFinder" width="100%"></p>

<p align="center">
  <a href="https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.exe"><img alt="Download for Windows" src="https://img.shields.io/badge/Windows-Download%20EXE-e8e8e8?style=for-the-badge&logo=windows&logoColor=white&labelColor=000000"></a>
  <a href="https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.apk"><img alt="Download for Android" src="https://img.shields.io/badge/Android-Download%20APK-e8e8e8?style=for-the-badge&logo=android&logoColor=white&labelColor=000000"></a>
</p>

# SongFinder

You know when a TikTok or a YouTube video has a great song in it and nobody in the comments knows what it is?
That's why I made this.

Paste a link (YouTube, TikTok, SoundCloud, Instagram, Twitch, Vimeo and lots more) or pick a file from your
computer/phone, and SongFinder tells you what's playing: title, artist, album, year, genre, label, cover.
It can also go through a whole video or DJ mix and give you a full tracklist with timestamps.

There's a version for Windows and one for Android. Both update themselves.

<p align="center">
  <img src="docs/screenshots/start.png" width="24%" alt="Start screen">
  <img src="docs/screenshots/scanning.png" width="24%" alt="Scanning a mix">
  <img src="docs/screenshots/tracklist.png" width="24%" alt="Tracklist">
  <img src="docs/screenshots/result.png" width="24%" alt="Song result">
</p>

## Download

- Windows 10/11: [SongFinder.exe](https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.exe)
- Android 7 or newer: [SongFinder.apk](https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.apk)

That's it. No installer, no account, nothing else to download.

## Windows

Download the EXE and put it somewhere it can stay (desktop, or its own folder). Don't run it straight out of
your Downloads folder if you clean that regularly, because the app replaces this file when it updates.

Double-click it. The first time, Windows will probably say "Windows protected your PC". That's just because the
program isn't signed by some big company. Click "More info" and then "Run anyway". You only have to do that once.

The first start takes a few seconds. After that it's quick.

If you want it in the taskbar: start it, right-click the icon, "Pin to taskbar".

To get rid of it, delete the EXE. If you want to clean up completely, also delete `%LOCALAPPDATA%\SongFinder`.

## Android

Open the APK link on your phone and tap the file when it's downloaded. Android will ask if your browser is allowed
to install apps. Say yes ("Allow from this source"), go back, tap Install.

Play Protect might warn you about an "unknown app". It's not from the Play Store, that's all. Tap "More details",
then "Install anyway".

The nice part on Android: in TikTok, YouTube, Instagram etc. just hit Share and pick SongFinder. The link gets
filled in for you. Works with videos and audio files from your gallery too.

## How to use it

At the top you pick between two modes.

**One spot** is for "what's the song at 1:23?". Enter the time and how long it should listen (20 seconds is the
default, more is more reliable), then hit "Identify song".

**All songs** goes through the whole thing, up to 3 hours, and builds a tracklist. Use this for TikToks with
several songs, mixes, streams, compilations. You can watch the songs pop up while it scans, and if you cancel,
you keep what it found so far.

Short clips like TikToks get scanned very finely, so even a song that only plays for a few seconds should show up.

In the tracklist you can tap a timestamp to jump to that spot in the video (works for YouTube, SoundCloud, Twitch
and Vimeo), tap a song for details, copy the whole list as text, or send everything to a Spotify playlist.

If you used One spot and the result says "Several songs in the video?", tap it and it switches to All songs.

Everything you look up goes into the history at the bottom.

## Settings

Gear icon, top right. You can switch between German and English, dark and light design (dark is the default),
connect Spotify and check for updates.

<p align="center"><img src="docs/screenshots/settings.png" width="32%" alt="Settings"> <img src="docs/screenshots/light.png" width="32%" alt="Light design"></p>

## Spotify (optional)

Only needed if you want to put songs into a playlist. It takes a couple of minutes, once. Spotify wants every app
to have its own Client ID, so you have to make one yourself (free):

1. Go to https://developer.spotify.com/dashboard and log in.
2. Click "Create app". Name and description can be anything.
3. Under Redirect URIs add these two:
   `http://127.0.0.1:8765/callback` (PC) and `songfinder://callback` (Android)
4. Tick "Web API" and save.
5. Open the app's settings and copy the Client ID. You don't need the secret.
6. In SongFinder: Settings, Spotify, paste it, Connect. Spotify asks if that's ok, click Agree.

After that every song has an "Add to playlist" button and tracklists get "Add all to playlist".

Two things that tripped me up:
- If port 8765 is taken on your PC, SongFinder uses 8766 to 8768 instead. The settings always show the exact
  address. If it's a different one, add that to your Spotify app too.
- Spotify apps in development mode only work for your own account (or up to 25 people you add under User
  Management). For personal use that's fine.

## Updates

When there's a new version, the app tells you when you open it. Hit "Update now".

On the PC it downloads, swaps itself out and restarts. Nothing else to do.

On Android it downloads the update and Android asks if you want to install it. The very first time Android also
asks whether SongFinder is allowed to install apps. Turn that on, go back to the app, and it carries on by itself.
Your history and settings stay.

There's also a "Check for updates" button in the settings. Updates are only downloaded from this repo and are
checked against a SHA-256 hash before anything gets installed.

## When something doesn't work

**No song found:** try listening longer, try a different spot, or use All songs. Talking over the music, heavy
effects or very quiet music can make it fail. And if a song isn't on Shazam, it can't be found.

**Only found one song but there are more:** use All songs.

**Link doesn't work:** check if the video opens in a browser without being logged in. Private, age-restricted or
deleted videos won't work. Live streams can't be scanned completely while they're still live.

**Windows or the antivirus blocks it:** see the Windows part above. Some antivirus programs don't like new EXE
files, you may have to allow it.

**"App not installed" on Android:** you probably still have an old version that was signed differently. Uninstall
it and install the new one.

**Update fails:** check your internet and try again. On Android make sure "Allow from this source" is on. Or just
download the newest file from above and install it over the old one.

**Spotify says "Invalid redirect URI":** the address in your Spotify app doesn't match. Copy it from SongFinder's
settings and paste it in the dashboard exactly like that.

On Windows there's a log at `%LOCALAPPDATA%\SongFinder\songfinder.log` if you need to dig into something.

## Privacy

No account, no tracking, no ads. To recognise a song, a short fingerprint of the audio (not the audio itself) goes
to Shazam. Covers and extra info come from Apple's public iTunes search. Videos are downloaded directly on your
device. Your Spotify login and history never leave your device. The update check just reads one small file from
this repo.

This is a hobby project and has nothing to do with Shazam, Apple, Spotify or any of the sites it works with.

---

<details>
<summary>Building it yourself</summary>

### What's where

- `songfinder.py` – audio fingerprint (numpy port of SongRec), ffmpeg, command line
- `media.py` – shared between PC and Android: yt-dlp, Shazam request, scan plan, tracklist
- `server.py` – the Windows app (local server on 127.0.0.1:8765 + window)
- `updater.py` – self-update for Windows, also writes `version.json`
- `web/index.html` – the whole UI, used by both apps
- `android/` – Kotlin + Chaquopy (Python for yt-dlp)
- `VERSION` – one version number for both apps
- `build.sh` / `release.sh` – build, and build + publish to `Download/`

### Run from source

Python 3.10+ and ffmpeg in your PATH:

```bash
pip install -r requirements.txt
python server.py                 # opens the app
python server.py --no-window     # server only, then open http://127.0.0.1:8765/
python songfinder.py URL 1:23    # one spot in the terminal
python songfinder.py --all URL   # tracklist in the terminal
```

### Build

The EXE gets built with Wine + PyInstaller (Windows Python 3.12 at `C:\py312` with
`pyinstaller numpy==1.26.4 yt-dlp pywebview`, plus a Windows `ffmpeg.exe`). On Windows you can just run the
PyInstaller line from `build.sh` directly.

The APK needs JDK 17, Gradle, the Android SDK and a signing key in `android/songfinder.jks` with
`android/keystore.properties`:

```properties
storeFile=songfinder.jks
storePassword=...
keyAlias=songfinder
keyPassword=...
```

Make one with
`keytool -genkeypair -v -keystore android/songfinder.jks -alias songfinder -keyalg RSA -keysize 4096 -validity 36500`.
Don't commit it, and keep a backup. Android only installs updates signed with the same key.

```bash
./build.sh        # both
./build.sh exe
./build.sh apk
```

### Releasing

1. Put the new version in `VERSION`
2. `./release.sh "Was ist neu" "What's new"`
3. Commit and push
4. On GitHub go to Actions, pick "Release erstellen" and hit "Run workflow". That turns what's in `Download/`
   into a proper release with the EXE and APK attached.

`release.sh` builds both apps, copies them to `Download/` and writes `Download/version.json` (version, notes,
URLs, sizes, SHA-256). The apps check that file on startup. The repo has to stay public for that to work.

</details>
