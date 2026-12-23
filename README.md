<p align="center"><img src="docs/banner.png" alt="SongFinder" width="100%"></p>

<p align="center">
  <a href="https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.exe"><img alt="Download for Windows" src="https://img.shields.io/badge/Windows-Download%20EXE-00e0ff?style=for-the-badge&logo=windows&logoColor=white&labelColor=11111b"></a>
  <a href="https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.apk"><img alt="Download for Android" src="https://img.shields.io/badge/Android-Download%20APK-8b5cff?style=for-the-badge&logo=android&logoColor=white&labelColor=11111b"></a>
</p>

# SongFinder

SongFinder recognises the music in videos and tracks from **YouTube, TikTok, SoundCloud, Instagram, Twitch, Vimeo** and many
other sites, and in your **own audio and video files**. For every song it shows the title, artist, album, year, genre,
label and cover. It can find **one song** at a chosen moment or **every song** in a whole video, mix or stream.

It runs as a program on **Windows** and as an app on **Android**, and it updates itself.

<p align="center">
  <img src="docs/screenshots/start.png" width="24%" alt="Start screen">
  <img src="docs/screenshots/scanning.png" width="24%" alt="Scanning a mix">
  <img src="docs/screenshots/tracklist.png" width="24%" alt="Tracklist">
  <img src="docs/screenshots/result.png" width="24%" alt="Song result">
</p>

---

## Contents

1. [Download](#1-download)
2. [Installing on Windows](#2-installing-on-windows)
3. [Installing on Android](#3-installing-on-android)
4. [Using the app](#4-using-the-app)
5. [Settings](#5-settings)
6. [Connecting Spotify (optional)](#6-connecting-spotify-optional)
7. [Updates](#7-updates)
8. [Troubleshooting](#8-troubleshooting)
9. [Privacy](#9-privacy)
10. [For developers](#10-for-developers)

---

## 1. Download

| | File | Requirements |
|---|---|---|
| 💻 **Windows PC** | **[SongFinder.exe](https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.exe)** | Windows 10 or 11, 64-bit |
| 📱 **Android phone** | **[SongFinder.apk](https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.apk)** | Android 7.0 or newer |

These two files are all you need. There is nothing else to install, no account to create and nothing extra to download.

---

## 2. Installing on Windows

1. Download **SongFinder.exe** using the link above.
2. Move it somewhere permanent, for example a folder `C:\Users\<you>\SongFinder` or your desktop.
   *Don't run it from a temporary place: SongFinder replaces this file when it updates itself.*
3. Double-click **SongFinder.exe**.
4. The first time, Windows may show **"Windows protected your PC"**, because the program is new and not signed by a big
   publisher. Click **More info** → **Run anyway**. This only happens once.
5. The SongFinder window opens. The first start can take a few seconds, because the program unpacks itself.

**Optional:** right-click the EXE → *Show more options* → *Send to* → *Desktop (create shortcut)*, or pin it to the
taskbar while it is running (right-click the taskbar icon → *Pin to taskbar*).

**Uninstalling:** delete `SongFinder.exe`. Logs and temporary files are kept in `%LOCALAPPDATA%\SongFinder`; delete that
folder too if you want to remove everything.

---

## 3. Installing on Android

1. Open the **SongFinder.apk** link above on your phone (or copy the file to the phone).
2. Tap the downloaded file (in the browser's downloads or in the *Files* app).
3. Android asks whether your browser or file manager may install apps. Tap **Settings** → turn on
   **Allow from this source** → go back.
4. Tap **Install**, then **Open**.
5. If **Google Play Protect** shows a warning ("Unknown app"), tap **More details** → **Install anyway**. SongFinder is
   not in the Play Store, which is why this appears.

**Sharing straight into SongFinder:** in TikTok, YouTube, Instagram etc. tap **Share** → **SongFinder** (the first time
you may have to tap *More*). The link is filled in automatically. Audio and video files can be shared the same way
from your gallery or file manager.

**Uninstalling:** hold the app icon → *Uninstall*.

---

## 4. Using the app

### Choose a mode

At the top of the form you switch between two modes:

| Mode | What it does | Good for |
|---|---|---|
| **One spot** | Listens to a short part of the media, starting at a time you choose | "What song is playing at 1:23?" |
| **All songs** | Scans the whole link or file (up to 3 hours) and builds a tracklist with timestamps | TikToks and Reels with several songs, DJ mixes, streams, compilations |

### Give it a link or a file

- **Link:** paste it into the field (or use the 📋 button). The small **✕** clears the field again.
- **File:** click **Choose file**, or on the PC drag a file onto the window. Most formats work: MP3, M4A, WAV, FLAC,
  OGG, MP4, MOV, MKV, WEBM …

### One spot

- **Time** – where to start, e.g. `1:23` or `83`. `0:00` means the beginning.
- **Scan duration** – how many seconds to listen (default 20, max 900). Longer is more reliable.
- Press **Identify song**. You get the song with cover, album, year, genre and label, and how sure the result is.
- If the video contains several songs, the result shows **"Several songs in the video? Search all songs →"**. One tap
  scans the whole video.

### All songs

- Press **Find all songs**. A progress bar shows how far the scan is, and songs appear live while it runs.
- **Cancel** stops the scan and keeps the songs found so far.
- The result is a tracklist. For each song:
  - the **timestamp** opens the video at that moment (YouTube, SoundCloud, Twitch, Vimeo);
  - tap the row to see details (album, year, label, links to Spotify and YouTube …).
- **Copy tracklist** copies the list as text, e.g. for a comment or description.
- **Add all to playlist** sends every song to Spotify (see [section 6](#6-connecting-spotify-optional)).

Short clips (up to 2 minutes, e.g. TikToks) are scanned in fine, overlapping steps, so even songs that only play for a
few seconds are found. Longer media is scanned in larger steps.

### History

Every result is saved in the history below the form. Tap an entry to open it again; **Clear** empties the history.

---

## 5. Settings

Open them with the ⚙️ button at the top right.

<p align="center"><img src="docs/screenshots/settings.png" width="32%" alt="Settings"> <img src="docs/screenshots/light.png" width="32%" alt="Light design"></p>

| Setting | Options |
|---|---|
| **Language** | Deutsch / English |
| **Design** | Dark (default), Light, or Auto (follows your system) |
| **Spotify** | Connect or disconnect your Spotify account (see below) |
| **Updates** | Shows your version and has a **Check for updates** button |

---

## 6. Connecting Spotify (optional)

You only need this if you want to add found songs to a Spotify playlist. It is a one-time setup of about 3 minutes.
Spotify requires every app to have its own "Client ID", so you create a small, free app on Spotify's developer site.

1. Go to **https://developer.spotify.com/dashboard** and log in with your Spotify account.
   Accept the developer terms if asked.
2. Click **Create app**.
3. Fill in:
   - **App name:** anything, e.g. `SongFinder`
   - **App description:** anything, e.g. `My song finder`
   - **Redirect URIs:** add **both** of these (type each one and click **Add**):
     - `http://127.0.0.1:8765/callback` (for the PC program)
     - `songfinder://callback` (for the Android app)
   - **Which API/SDKs are you planning to use?** tick **Web API**.
4. Accept the terms and click **Save**.
5. Open the app's **Settings** and copy the **Client ID** (a long code of letters and numbers).
   You don't need the Client Secret.
6. In SongFinder open ⚙️ **Settings** → **Spotify**, paste the Client ID and press **Connect**.
7. Spotify asks whether SongFinder may manage your playlists. Click **Agree**. You're taken back to SongFinder and are
   connected.

Now every result has an **Add to playlist** button, and tracklists have **Add all to playlist**. You can choose one of
your playlists or let SongFinder create a new playlist called "SongFinder".

**Notes**

- The PC normally uses port 8765 for the redirect. If another program already uses that port, SongFinder switches to
  8766, 8767 or 8768. The exact address is always shown under Settings → Spotify (with a **Copy** button); add it to
  your Spotify app as an extra Redirect URI if it differs.
- Apps in Spotify's *Development mode* only work for the account that created them and for up to 25 users you add
  under *User Management* in the dashboard. For personal use that is all you need.
- **Disconnect** in the settings removes the Spotify login from SongFinder.

---

## 7. Updates

SongFinder checks for a new version every time it starts. If there is one, a box appears at the top:
**"Update to version X available"** with a list of the changes.

- **PC:** press **Update now**. The new version is downloaded, checked and installed, and SongFinder restarts by itself.
- **Android:** press **Update now**. After the download Android shows its install dialog; tap **Update** / **Install**.
  The first time, Android asks whether SongFinder may install apps: turn on **Allow from this source** and go back to
  SongFinder; the installation then continues automatically. History and settings are kept.
- **Later** hides the box until the next start.
- You can check manually at any time under ⚙️ **Settings** → **Updates** → **Check for updates**.

Every update is verified with a SHA-256 checksum before it is installed, and is only downloaded from this repository.
If a download is interrupted or damaged, nothing is changed and you can simply try again.

You can also always download the newest EXE/APK from the [Download](#1-download) links and install it over the old
version.

---

## 8. Troubleshooting

| Problem | Solution |
|---|---|
| **"No song found"** | Try a longer scan duration, another spot in the video, or *All songs*. Speech, heavy effects or very quiet music can't always be recognised, and songs that aren't in Shazam's catalogue can't be found. |
| **Only one song found although there are several** | Use the **All songs** mode (or the *Search all songs* hint under the result). |
| **Link doesn't work / download error** | Check that the link opens in a browser without logging in. Private, age-restricted or deleted videos can't be read. Live streams can't be scanned completely while they are live. |
| **Windows blocks the program** | *More info* → *Run anyway* (see [section 2](#2-installing-on-windows)). Some antivirus programs distrust new, unsigned EXE files; allow SongFinder in your antivirus if necessary. |
| **The window doesn't open on the PC** | Wait a few seconds (first start). SongFinder may already be running: check the taskbar. If the built-in window isn't available, SongFinder opens in a Microsoft Edge app window instead. |
| **Android: "App not installed"** | An old version signed with a different key is probably installed. Uninstall the old SongFinder first, then install the new APK. |
| **Update fails** | Check your internet connection and press *Try again*. On Android make sure *Allow from this source* is on for SongFinder. Otherwise download the new file manually from the [Download](#1-download) section. |
| **Spotify: "INVALID_CLIENT: Invalid redirect URI"** | The redirect address in your Spotify app doesn't match. Copy the address from SongFinder's settings and add it exactly as shown in the Spotify dashboard. |
| **Spotify: connected, but adding fails** | Disconnect and connect again. If your Spotify app is in development mode, make sure your account is the owner or listed under *User Management*. |

The PC version writes a log file to `%LOCALAPPDATA%\SongFinder\songfinder.log`, which helps when reporting a problem.

---

## 9. Privacy

- SongFinder has no account, no tracking and no ads.
- To recognise a song, a short audio *fingerprint* (not the audio itself) is sent to Shazam. Song details and covers
  are completed with Apple's public iTunes search.
- Links are downloaded directly from the site you gave, on your own device.
- Your Spotify login and your history are stored only on your device.
- The update check reads one small file (`Download/version.json`) from this GitHub repository.

SongFinder is a private, non-commercial project and is not affiliated with Shazam, Apple, Spotify or any of the
supported websites. Please respect the rights of the artists and the terms of the sites you use.

---

## 10. For developers

<details>
<summary>Project structure, running from source, building and releasing</summary>

### Structure

| Path | Purpose |
|---|---|
| `songfinder.py` | Shazam signature (numpy port of SongRec), audio via ffmpeg, `recognize` / `recognize_all`, command line |
| `media.py` | Shared by PC and Android: yt-dlp, HLS, Shazam request, scan planning, tracklist, iTunes enrichment |
| `server.py` | Windows app: local web server on `127.0.0.1:8765` plus app window (WebView2, fallback Edge app mode) |
| `updater.py` | Windows self-update (download, SHA-256 check, swap EXE, restart) and `version.json` generator |
| `winicon.py` | Windows taskbar icon helper |
| `web/index.html` | The whole user interface, shared by PC and Android |
| `android/` | Android app: Kotlin (WebView, MediaCodec decoder, signature, updater) + Chaquopy (Python for yt-dlp and `media.py`) |
| `VERSION` | The single version number for both apps |
| `build.sh` | Builds `dist/SongFinder.exe` and `dist/SongFinder.apk` |
| `release.sh` | Builds both and updates `Download/`, including `version.json` |
| `Download/` | The published files that the README links and the updater point to |

### Running from source (PC)

Needs Python 3.10+ and `ffmpeg` on the `PATH`.

```bash
pip install -r requirements.txt
python server.py                            # app window (Windows) or browser
python server.py --no-window                # only the server, then open http://127.0.0.1:8765/
python songfinder.py URL [TIME] [SECONDS]   # one spot, on the command line
python songfinder.py --all URL              # tracklist, on the command line
```

### Building

`build.sh` expects:

- **EXE:** Wine with a Windows Python 3.12 at `C:\py312` in `$WINEPREFIX` (default `/opt/winbuild/prefix`) with
  `pyinstaller numpy==1.26.4 yt-dlp pywebview` installed, and a Windows `ffmpeg.exe` (`$FFMPEG_EXE`, default
  `/opt/winbuild/ffmpeg.exe`). On Windows itself you can run the PyInstaller command from `build.sh` directly.
- **APK:** JDK 17, Gradle and the Android SDK (`$ANDROID_HOME`, default `/opt/android-sdk`), plus a signing key:
  `android/songfinder.jks` and `android/keystore.properties`:

  ```properties
  storeFile=songfinder.jks
  storePassword=...
  keyAlias=songfinder
  keyPassword=...
  ```

  Create a key with
  `keytool -genkeypair -v -keystore android/songfinder.jks -alias songfinder -keyalg RSA -keysize 4096 -validity 36500`.
  **Never commit the key** (it is in `.gitignore`) and keep a backup: Android only accepts updates signed with the
  same key.

```bash
./build.sh          # both
./build.sh exe      # only Windows
./build.sh apk      # only Android
```

### Releasing an update

1. Put the new version number into `VERSION` (e.g. `2.4`). Android's `versionCode` is derived from it automatically.
2. Run `./release.sh "Was ist neu (Deutsch)" "What's new (English)"`.
   This builds both apps, copies them to `Download/` and writes `Download/version.json` with version, notes, URLs,
   sizes and SHA-256 checksums.
3. Commit and push to `main`. Every installed app sees the update the next time it starts.

`version.json` looks like this:

```json
{
  "version": "2.4",
  "notes": { "de": "…", "en": "…" },
  "exe": { "url": "https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.exe", "sha256": "…", "size": 72600000 },
  "apk": { "url": "https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.apk", "sha256": "…", "size": 41200000 }
}
```

The apps only download from `github.com/notnixxus/Song_Finder` and `raw.githubusercontent.com/notnixxus/Song_Finder`,
and they refuse files whose checksum doesn't match. **The repository must be public** so that the update check and the
download links work without logging in.

</details>
