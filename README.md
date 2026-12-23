# SongFinder

Erkennt Lieder in Videos und Tracks (YouTube, TikTok, SoundCloud, Instagram, Twitch …) und in eigenen
Audio- und Videodateien – mit Titel, Künstler, Album, Jahr, Genre, Label und Cover.

## ⬇️ Download

| | Datei | So geht's |
|---|---|---|
| 💻 **PC** (Windows 10/11) | **[SongFinder.exe herunterladen](https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.exe)** | Doppelklick – fertig. Keine Installation, nichts weiter herunterladen. |
| 📱 **Handy** (Android 7+) | **[SongFinder.apk herunterladen](https://github.com/notnixxus/Song_Finder/raw/main/Download/SongFinder.apk)** | Antippen → Installieren (einmalig „Aus dieser Quelle installieren“ erlauben). |

Windows zeigt beim ersten Start evtl. „Der Computer wurde durch Windows geschützt“ →
**Weitere Informationen** → **Trotzdem ausführen**.

## Was die App kann

- **Eine Stelle:** Zeitstelle und Scan-Dauer angeben → das Lied an dieser Stelle.
- **Alle Lieder:** scannt den ganzen Link bzw. die ganze Datei (bis 3 Std.) und erstellt eine Tracklist
  mit Zeitstempeln – ideal für DJ-Mixe, Streams und Videos mit mehreren Songs.
- **Dateien:** eigene Audio-/Videodateien wählen oder (PC) ins Fenster ziehen, (Android) über „Teilen“ schicken.
- **Spotify:** einzelne Lieder oder die ganze Tracklist zu einer Playlist hinzufügen (optional).
- Deutsch / Englisch, helles und dunkles Design, Verlauf.

## Spotify einrichten (optional, einmalig)

1. developer.spotify.com/dashboard → „Create app“.
2. Als Redirect URI eintragen: `http://127.0.0.1:8765/callback` (PC) und `songfinder://callback` (Android).
3. „Web API“ anhaken, speichern, Client ID kopieren → in SongFinder unter Einstellungen → Spotify einfügen → Verbinden.

---

<details>
<summary>Für Entwickler: Aufbau des Projekts</summary>

- `songfinder.py` – Shazam-Fingerabdruck (numpy) und Audio über ffmpeg (PC)
- `media.py` – gemeinsam für PC und Android: yt-dlp, HLS, Shazam-Anfrage, Tracklist, iTunes-Ergänzung
- `server.py` – PC-App: lokaler Server und Programmfenster
- `web/index.html` – Oberfläche (PC und Android)
- `android/` – Android-App (Kotlin + Chaquopy/Python für yt-dlp)
- `build.sh` – baut EXE (Wine + PyInstaller) und APK (Gradle)

Der Android-Signierschlüssel (`android/songfinder.jks`, `android/keystore.properties`) gehört nicht ins
Projekt und wird nie hochgeladen.

</details>
