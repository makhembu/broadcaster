# AirCast Broadcaster (Open Source Mobile Radio Broadcaster)

A 100% free, ad-free, open-source Android broadcasting application built with modern Kotlin & Jetpack Compose. Stream live audio, playlists, or individual music tracks directly from your phone to **any radio server in the world** (Icecast 2, Liquidsoap, AzuraCast, Shoutcast v1 & v2).

Designed specifically for presenters, DJs, community stations, and podcasters who want rock-solid mobile streaming without subscription locks or pro paywalls.

---

## Features

- 📻 **Universal Radio Compatibility:** Connects directly via TCP socket to Icecast 2 (`SOURCE` / `PUT`) and Shoutcast (`ICY`), supporting Liquidsoap, AzuraCast, Icecast-KH, Radio.co, and Live365.
- ⚡ **Pre-configured Station Presets:** Pre-loaded with **GOODLIFE Radio 254** (`stream.darajadigital.com:8005/live`) for 1-tap connection.
- 📱 **Lockscreen Playback Survival:** Runs as an Android Foreground Service (`FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK`) with hardware `WakeLock` and `WifiLock`. Your stream continues playing smoothly with the screen off and phone in your pocket.
- 🎛️ **Audio Storage & Playlist Engine:** Pick individual audio files (MP3, AAC, FLAC, WAV, OGG) or load entire folders/directories via Android's Storage Access Framework (SAF). Supports queue reordering, shuffle, repeat-all, and repeat-one.
- ⏱️ **Real-Time Pacing Engine:** Microsecond clock drift correction ensures audio streams at native real-time bitrate without server buffer overflows or client underruns.
- 📤 **1-Tap Profile Sharing:** Export station connection profiles as JSON to share credentials with team members or guest DJs instantly.
- 🚫 **100% Free & Open Source:** Zero ads, zero subscriptions, zero tracking analytics, zero locked features.

---

## Quick Start (How to Build & Run)

### Requirements
- Android 8.0+ (API 26+)
- Android Studio Hedgehog / Iguana / Jellyfish (or Java 17 + Android SDK)

### Build Debug APK
```bash
# Clone the repository
git clone https://github.com/makhembu/goodlife-broadcaster-android.git
cd goodlife-broadcaster-android

# Build Debug APK
./gradlew assembleDebug
```
The output APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

### Install to Connected Device via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Live DJ / Presenter Setup (GoodLife Radio 254)

1. Launch the app on your phone.
2. The active station is already set to **GOODLIFE Radio 254**.
3. Tap the **Pencil (Edit)** icon next to the station name.
4. Paste your presenter stream key (`gl_live_...`) into the **Stream Key / Password** field.
5. Tap **Save**.
6. Tap **+ Add Audio Files** or **+ Add Folder** to load your songs.
7. Tap **GO LIVE • START BROADCAST**.
8. Lock your phone — your stream will continue playing uninterrupted!

---

## Architecture

- **UI:** Jetpack Compose + Material 3 Design Tokens (Dark brutalist palette matching GoodLife Radio).
- **Architecture:** MVI/MVVM with reactive `StateFlow` and unidirectional data flow.
- **Service:** Android `ForegroundService` with `MediaSessionCompat` for lockscreen media widget controls.
- **Protocol Handlers:** Lightweight, pure Kotlin NIO TCP socket client with zero bloated C++ NDK dependencies.

---

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) for details.
