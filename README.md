# 🎵 MusicFlow — Kotlin Multiplatform Music Player

A modern **cross-platform** music streaming app built with **Kotlin Multiplatform (KMP)** + **Compose Multiplatform**. Streams audio from YouTube via the free Piped API. Runs on both **Android** and **iOS** from a single shared codebase.

## 📱 Platforms

| Platform | UI Framework | Audio Player | Database |
|----------|-------------|-------------|----------|
| **Android** | Compose Multiplatform | Media3 ExoPlayer | SQLDelight (Android) |
| **iOS** | Compose Multiplatform (UIKit host) | AVPlayer | SQLDelight (Native) |

## ✨ Features

- 🎧 **Background Playback** — Android: ExoPlayer + MediaSession / iOS: AVPlayer + AVAudioSession
- 🔍 **Smart Search** — Real-time suggestions with debounced queries
- 🏠 **Home Feed** — Trending music, recommendations, genre filters
- 📚 **Library** — Create playlists, manage favorites
- ⏪ **Play History** — Timeline grouped (Today/Yesterday/This Week)
- 🎛️ **Full Player** — Seek bar, shuffle, repeat (off/one/all), favorite
- 🎵 **Mini Player** — Persistent mini player with progress bar
- 🎨 **Material 3** — Dark/light theme across both platforms
- 💾 **SQLDelight DB** — Offline storage shared across platforms
- 🌐 **Piped API** — Free YouTube audio, no API key needed

## 🏗️ Architecture

```
MusicFlow/
├── shared/                          # Kotlin Multiplatform shared module
│   └── src/
│       ├── commonMain/              # 95% of code lives here!
│       │   ├── kotlin/com/musicflow/
│       │   │   ├── data/api/        # Piped API (Ktor client)
│       │   │   ├── data/repository/ # Single source of truth
│       │   │   ├── di/              # Koin dependency injection
│       │   │   ├── platform/        # expect declarations
│       │   │   ├── ui/              # ALL Compose UI screens
│       │   │   │   ├── screens/     # Home, Search, Library, History, Player
│       │   │   │   ├── components/  # Reusable components
│       │   │   │   └── theme/       # Material 3 theme
│       │   │   ├── viewmodel/       # Screen models (Voyager)
│       │   │   └── util/            # Shared utilities
│       │   └── sqldelight/          # Database schema
│       ├── androidMain/             # Android actual implementations
│       │   └── kotlin/.../platform/ # ExoPlayer, AndroidSqliteDriver
│       └── iosMain/                 # iOS actual implementations
│           └── kotlin/.../platform/ # AVPlayer, NativeSqliteDriver
├── androidApp/                      # Android app shell
└── iosApp/                          # iOS app shell (Xcode)
```

### Tech Stack

| Layer | Technology |
|-------|-----------|
| Shared UI | Compose Multiplatform + Material 3 |
| Navigation | Voyager |
| DI | Koin |
| Networking | Ktor |
| Serialization | Kotlinx Serialization |
| Database | SQLDelight |
| Images | Kamel |
| Android Audio | Media3 ExoPlayer |
| iOS Audio | AVPlayer (AVFoundation) |
| API | Piped (free YouTube proxy) |

## 🚀 Build & Run

### Prerequisites
- **JDK 17+**
- **Android**: Android Studio Hedgehog+ OR just the Android SDK
- **iOS**: macOS + Xcode 15+ + XcodeGen (`brew install xcodegen`)

---

### 🤖 Android — One-Click Build

**macOS / Linux:**
```bash
chmod +x build-android.sh
./build-android.sh
```

**Windows:**
```
Double-click build-android.bat
```

The script auto-downloads Android SDK, builds the APK, and copies it to your Desktop.

**Or with Android Studio:**
1. Open project in Android Studio
2. Wait for Gradle sync
3. Select `androidApp` configuration
4. Click ▶️ Run

**APK location:** `androidApp/build/outputs/apk/debug/androidApp-debug.apk`

---

### 🍎 iOS — Build Setup

**Requires macOS with Xcode 15+**

```bash
chmod +x build-ios.sh
./build-ios.sh
```

This will:
1. Build the shared Kotlin framework
2. Generate the Xcode project via XcodeGen
3. Open Xcode automatically

Then in Xcode:
1. Set your **Team ID** in Signing & Capabilities
2. Select your **iPhone** or **Simulator**
3. Press **▶️ Run**

---

### 📱 Install APK on Phone

1. Transfer `MusicFlow.apk` to your phone (USB, WhatsApp, email, etc.)
2. Open the file on your phone
3. Enable "Install from Unknown Sources" if prompted
4. Tap Install → Done!

## 🔒 Permissions

**Android:**
- `INTERNET` — Stream music
- `FOREGROUND_SERVICE` + `MEDIA_PLAYBACK` — Background play
- `POST_NOTIFICATIONS` — Playback notification
- `WAKE_LOCK` — Prevent sleep during playback

**iOS:**
- `UIBackgroundModes: audio` — Background playback
- `NSAppTransportSecurity` — Network access

## 📝 Notes

- ~95% shared code between Android and iOS
- Only platform-specific code: audio player and database driver
- Piped API requires no API key — uses public instances
- Audio streams are fetched in real-time, highest bitrate auto-selected
- iOS background playback uses AVAudioSession category `.playback`

## 📄 License

MIT License — Free to use and modify.
