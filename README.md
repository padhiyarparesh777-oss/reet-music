# Reet Music

**Feel Every Beat. Your Music, Your World.**

Reet Music is a 100% offline, native Android music player built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Media3 ExoPlayer**, **Room**, and **DataStore**, styled with an **Ice Blue + Dark Frosted Glassmorphism** design system.

---

## Features

- **Offline Library Scanner (`MediaStore` + `MediaMetadataRetriever`)**: Automatically scans local MP3, FLAC, WAV, AAC, OGG, M4A, and OPUS tracks, extracts ID3 metadata and embedded album artwork, and handles missing tags gracefully.
- **Media3 ExoPlayer & `MediaSessionService`**: Background playback, lock-screen & notification controls, Bluetooth/headset support, automatic audio focus & phone-call interruption handling, gapless playback, configurable crossfade, and persistent playback resumption.
- **Live PCM Audio Visualizer**: Custom ExoPlayer `AudioProcessor` (`ReetVisualizerAudioProcessor`) analyzes decoded PCM audio directly with zero microphone permission needed.
- **Built-in Equalizer & DSP**: Master toggle, Normal/Rock/Pop/Jazz/Classical/Custom presets, multi-band dB sliders, Bass Boost, and Spatial Virtualizer (`android.media.audiofx`).
- **Home Hub**: Continue Listening hero card, Recently Played, Recently Added, Favourite Songs, Most Played, and Featured Offline Playlists.
- **5-Tab Music Library**: All Songs, Albums, Artists, Folders, and Playlists with instant search and 5 sorting modes.
- **Custom Playlists**: Create, rename, delete, add/remove tracks, reorder songs, and play/shuffle entire playlists via Room persistence.
- **Settings**: Ice-blue theme accent variants, dynamic album artwork background toggle, gapless playback, crossfade duration (`0–12s`), sleep timer, exclude folders, audio quality stats, and library rescan.

---

## Tech Stack

- **Language**: Kotlin 2.0.21
- **UI**: Jetpack Compose + Material 3 + Coil + Palette
- **Architecture**: MVVM + Repository + StateFlow
- **Audio Engine**: AndroidX Media3 (`media3-exoplayer`, `media3-session`, `media3-ui`)
- **Persistence**: Room (`2.6.1`) + DataStore Preferences (`1.1.1`)
- **Min SDK**: 26 (Android 8.0) | **Target / Compile SDK**: 35 (Android 15)

---

## Build Instructions

### Option 1: Android Studio
1. Open the `reet-music` directory in **Android Studio Ladybug / Meerkat** or newer.
2. Allow Gradle sync to finish (requires JDK 17 and Android SDK Platform 35).
3. Select a device/emulator and click **Run**, or build an APK via **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Option 2: Command Line
```bash
./gradlew testDebugUnitTest assembleDebug
```
The compiled installable APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`
