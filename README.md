# VIRGO AI — Personal Android AI Assistant
**Tagline:** *Your World, Your Voice, Your Assistant.*

Native Android personal assistant built with **Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Firebase AI Logic** (Gemini AI protected by Firebase App Check — no hardcoded API keys in the APK). Optimized for **Redmi Note 11 Pro+ 5G** and modern Android devices (`minSdk 24`).

---

## Architecture Overview (`v1.1.0`, `versionCode 2`)
- `com.example.ai` — `EmotionalContextEngine` (English / Hindi / Nepali / Romanized tone detection & fast-vs-deep model routing)
- `com.example.data` — `VirgoDatabase` (Room v2 w/ `MIGRATION_1_2`: sessions, messages, memories, notes, reminders, routines, command history, custom voice shortcuts), `VirgoSettingsRepository` (DataStore + custom gallery theme persistence), `CommandProcessor` (offline + hybrid multilingual command router + custom shortcuts + `"Virgo stop"` interrupt)
- `com.example.services` — `AppCheckInit`, `VirgoAiService` (Firebase AI Logic streaming + structured JSON + split-timeout failover), `VirgoLiveInfoService` (Open-Meteo weather, Frankfurter currency rates, DuckDuckGo + Wikipedia live search), `VirgoVoiceRecognizer`, `VirgoTtsService`, `VirgoVoiceService` (opt-in foreground `"Hey Virgo"` listener with Pause/Resume/Stop), `VirgoOverlayService` (draggable `WindowManager` floating Lavender Heart bubble + compact voice card), `VirgoDeviceController` (flashlight, cameras, fuzzy installed-app launcher with nicknames, Game Turbo, volume up/down, DND, Home, alarms, media controls, Device Admin lock), `VirgoNotificationListenerService`, `VirgoReminderReceiver`, `VirgoUpdateChecker`, `VirgoApkDownloader` (resumable HTTPS download, storage check, SHA-256 verification, `FileProvider` installer launch)
- `com.example.ui` — `VirgoThemeConfig` (6 theme presets + Custom Gallery), `VirgoOrb` (animated holographic Lavender Heart AI orb & waveform), `DashboardScreen`, `ChatScreen`, `ControlScreen`, `ToolsScreen`, `LiveWebTab`, `SettingsScreen`, `ThemeStudioCard`
- `com.example.viewmodel` — `VirgoViewModel` (MVVM StateFlow coordinator with sentence-by-sentence streaming TTS & instant AI stream cancellation)

---

## Feature Status Report
| Feature | Status |
|---|---|
| Lavender Heart UI, icon, splash & holographic heart orb (5 states) | Implemented & compiled |
| 6 Themes + Custom Gallery Theme (Photo Picker, brightness, blur, colors, save/restore) | Implemented & compiled |
| Gemini AI chat (streaming, Markdown, edit/copy/regenerate, multi-session) | Implemented via Firebase AI Logic (requires internet & App Check) |
| Super-fast sentence-by-sentence TTS & `"Virgo stop"` interruption | Implemented (cancels active Gemini stream & speech immediately) |
| Floating Overlay Assistant (`SYSTEM_ALERT_WINDOW`) | Implemented (`WindowManager` draggable bubble + expandable voice panel) |
| Hands-free `"Hey Virgo"` foreground listener | Implemented with visible notification, Pause / Resume / Stop, and honest Android mic indicator note (no hidden DSP hotword claim) |
| Emotional Intelligence tone guidance & fast/deep model routing | Implemented & unit-tested |
| Live Weather (Open-Meteo), Currency (Frankfurter), Search (DuckDuckGo/Wikipedia) | Implemented over HTTPS with source links & timestamps (requires internet) |
| SpeechRecognizer, female-prioritized TTS, speed/pitch, EN/HI/NE | Implemented — requires Android microphone & TTS language packs on device |
| Offline commands, Volume +/−, DND (policy check), Home Screen, fuzzy app launcher | Implemented (`yt`, `wa`, `insta`, `ff`, `calc` nicknames + multi-match disambiguation) |
| Custom Voice Shortcuts (Create / Edit / Delete in Room v2) | Implemented in Control → Routines |
| Front/back/still camera & flashlight | Implemented — requires device hardware & Camera permission |
| Lock Screen command | Implemented — requires explicit user Device Admin approval |
| Notification Listener & AI Reply suggestions | Implemented — requires Notification Access; replies always ask confirmation |
| Social Media Video Prep (zero-permission Photo Picker + Gemini metadata) | Implemented — opens official Android share sheet for user review |
| Private Local AI Memory, Notes, Voice Notes, Calculator, Converter, Reminders | Implemented locally (Room) |
| Signed Release APK, Update Checker & Resumable HTTPS Downloader | Implemented with Range resume, SHA-256 verification & `FileProvider` install prompt; requires your own release keystore & GitHub Release URL (no fake URL included) |

---

## Setup & Release APK Signing
1. Open the exported project in **Android Studio** (or build via Gradle).
2. Firebase AI Logic config is already wired via `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` (no `GEMINI_API_KEY` required).
3. To generate a **signed release APK** preserving your signing key across updates:
   - Export/create your upload keystore (`my-upload-key.jks`) securely — **never commit passwords or keystores to Git**.
   - Set environment variables: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`.
   - Run:
     ```bash
     ./gradlew :app:assembleRelease
     ```
   - Verify signature & package ID:
     ```bash
     apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
     sha256sum app/build/outputs/apk/release/app-release.apk
     ```
4. Upload the signed APK + SHA-256 checksum to a **GitHub Release**, then enter `owner/repository` under **Settings → APK Download & Updates**.

---

## Testing
- Run local JVM unit tests:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- Physical Redmi Note 11 Pro+ 5G verification checklist:
  1. Launch app → confirm Lavender Heart startup animation & icon.
  2. Grant Microphone → test `"Hello Virgo"`, `"Turn on flashlight"`, `"Open front camera"`, `"Open back camera"`, `"Tell me the time"`, `"Open Free Fire"`.
  3. Open **Chat** → test streaming replies in English, Hindi, and Nepali.
  4. Open **Tools → Live Web** → test live weather, currency rate, and search source links.
  5. Open **Settings → Theme Studio** → pick a gallery image, adjust blur/brightness, save custom theme, and restore Lavender Heart.
  6. Enable Notification Access → verify notification summary and confirmation dialog before reply.
