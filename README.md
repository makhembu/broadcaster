# AirCast Broadcaster Suite (Android & Windows)

A 100% free, ad-free, open-source radio broadcasting suite for **Android phones** and **Windows PCs**. Stream live music, playlists, microphones, and DJ software directly to **any radio station in the world** (Icecast 2, Liquidsoap, AzuraCast, Shoutcast v1 & v2).

Designed specifically for presenters, DJs, community radio stations, and podcasters who want rock-solid streaming without subscription locks or pro paywalls.

---

## Releases & Downloads

| Release | Platform | Format | Description |
| :--- | :--- | :--- | :--- |
| **AirCast Mobile** | Android 8.0+ | `.apk` (16 MB) | Mobile broadcaster with background lockscreen playback & 3s prebuffer burst. |
| **AirCast Studio** | Windows 10/11 | `.exe` / `.zip` (9.4 MB) | Desktop broadcaster with VirtualDJ / VLC / Winamp detection, DJ deck & mic auto-ducking. |

- 📱 [Download Android APK v1.0.1](https://github.com/makhembu/goodlife-broadcaster-android/releases/download/v1.0.1/AirCast-Broadcaster-v1.0.1.apk)
- 💻 [Download Windows Studio EXE v1.0.0](https://github.com/makhembu/goodlife-broadcaster-android/releases/download/v1.0.1/AirCast-Studio-Windows-v1.0.0.exe)
- 📦 [Download Windows Studio ZIP v1.0.0](https://github.com/makhembu/goodlife-broadcaster-android/releases/download/v1.0.1/AirCast-Studio-Windows-v1.0.0.zip)

---

## 💻 Windows Studio Broadcaster Features

1. **Easy Connect Source Modes:**
   - 🎵 **Built-in DJ Player:** Drag and drop your audio files (MP3, WAV, FLAC, AAC) directly into the app.
   - 🎧 **VirtualDJ:** Stream your live mixing, cueing, and decks directly into the radio.
   - 🎬 **VLC Media Player:** Play anything in VLC; AirCast streams the audio live.
   - 📻 **Winamp / AIMP:** Stream classic music playlists with custom equalizer presets.
   - 🌐 **System Loopback (Spotify / YouTube / Browser):** Capture and stream whatever is playing on your computer with WASAPI zero-cable technology.
2. **App Auto-Detection:**
   - Automatically detects if you already have VLC, VirtualDJ, Winamp, or Windows Media Player installed on your PC — no redownloading needed!
   - 1-click **Launch App** button to open your favorite player instantly.
3. **Microphone with Auto-Ducking:**
   - Push-to-talk or lock-on live talk.
   - Background music automatically ducks by 15 dB while speaking and smoothly restores when you release.
4. **Pre-buffer Burst (3 Seconds):**
   - Eliminates Liquidsoap harbor underruns and socket timeouts by priming server buffers on connect.
5. **Real-Time VU Meter & Telemetry:**
   - Stereo peak decibel meters, live stream uptime clock, and data transfer counter.

---

## 📱 Android Broadcaster Features

- 📻 **Universal Ingest:** Connects directly via TCP socket to Icecast 2 (`SOURCE`) and Shoutcast (`ICY`).
- ⚡ **GoodLife Radio 254 Preset:** Pre-configured with server host, port, mount (`/live`), and admin takeover.
- 📱 **Lockscreen Playback:** Android Foreground Service with hardware `WakeLock` & `WifiLock` keeps streaming when your phone is in your pocket.
- 🎛️ **Playlist & Folders:** Pick individual files or import folders via Storage Access Framework.
- 🛡️ **Empty Queue Guard:** Prevents idle harbor disconnects by ensuring songs are loaded before going live.

---

## Station Credentials Setup (GoodLife Radio 254)

* **Host:** `stream.darajadigital.com`
* **Port:** `8005`
* **Mount:** `/live`
* **Username:** `admin`
* **Stream Key / Password:** `gl_live_73515da7a228535832b687b83534074c`

---

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) for details.
