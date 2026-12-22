# Privacy Policy — NoType Android

**Status:** Phase 2 Baseline Specification (applies to planned Android application; no Android APK exists yet)
**Last Updated:** 2026-12-22

---

## 1. Plain-Language Summary

- Your voice and dictated text **stay on your phone**.
- NoType Android does **not** send audio, transcripts, vocabulary, or history to any cloud server or AI API.
- NoType Android has **no accounts**, **no ads**, **no analytics**, **no telemetry**, and **no crash-reporting SDKs**.
- **Internet usage:** Only used in the `standard` build flavor when **you explicitly tap Download** for an offline speech model pack. Once installed, dictation works completely offline (including Airplane Mode). The `offlineOnly` build flavor has **no Internet permission at all** and uses manual local file import.

---

## 2. What Is Stored, Where, Why, and For How Long

| Data Type | Where Stored | Why | Default Retention | How to Delete |
|---|---|---|---|---|
| **Microphone audio (PCM)** | Volatile RAM during recording | Converted locally to text | **0 seconds after transcription** (discarded immediately; never saved to disk by default) | Automatic (not stored) |
| **Transcript history** | App-private Room DB (`context.getDatabasePath(...)`) | Viewing, searching, and copying past dictations | User-controlled (supports *Do not save*, *7 days*, *30 days*, *Unlimited*) | Swipe/delete item or **Settings → Privacy → Delete All History** |
| **Custom vocabulary & dictionaries** | App-private Room DB | Correcting likely recognition mistakes for names/terms you actually spoke | Until deleted by user | Delete term/dictionary or **Delete All Vocabulary** |
| **App preferences** | App-private DataStore | Saving selected language, script mode (EN / HI / GU / Hinglish), cleanup mode, theme | Until changed or app reset | Reset in Settings or Clear App Storage |
| **Downloaded speech models** | App-private internal files (`context.filesDir/models/`) | Offline speech recognition | Until deleted by user | **Model Manager → Remove** |
| **Crash / diagnostic logs** | None uploaded; no transcript/audio content logged locally | Stability only | Not collected remotely | N/A |

**Cloud Auto Backup:** Disabled (`android:allowBackup="false"` and extraction rules) so Android will not copy your transcript database or preferences to Google Drive.

**Sensitive fields:** Password/PIN/OTP fields and editors setting `IME_FLAG_NO_PERSONALIZED_LEARNING` are never saved to history or vocabulary.

---

## 3. Permissions Used (Planned Android App)

| Permission | Why Needed |
|---|---|
| `RECORD_AUDIO` | Captures speech locally only after you explicitly tap/hold the mic button |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MICROPHONE` | Complies with Android 14+ rules while actively recording from the visible keyboard/app |
| `INTERNET` (`standard` flavor **only**; absent in `offlineOnly`) | Downloading user-selected offline model packs from verified URLs |

No contacts, SMS, location, camera, phone state, or broad external storage permissions are requested.

---

## 4. Upstream macOS Reference Note

This repository is a fork of the open-source macOS **NoType** app (`nishant-Tiwari24/notype`), which used cloud APIs (Groq/OpenAI). Those cloud components are **excluded** from NoType Android. See [docs/reference/MACOS_README.md](docs/reference/MACOS_README.md) for historical macOS documentation.
