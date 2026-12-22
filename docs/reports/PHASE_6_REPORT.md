# Phase 6 — Standalone Dictation Experience Report (`:feature:dictation`, `:app`)

**Status:** COMPLETE — **GREEN on GitHub Actions CI (`ubuntu-latest`)** (awaiting user approval for Phase 7)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (HEAD pushed: `8df6c9a`)
**Local Tools Installed:** **NONE**

---

## 1. Objective

Build the standalone Jetpack Compose dictation application in `:feature:dictation` and wire it into `:app`: 6 accessible Material 3 screens (`Onboarding`, `Offline Readiness`, `Dashboard`, `Dictation`, `Transcript Editor`, `About & Licenses`), `DictationSessionController` wired to `:core:audio` and `:core:asr`, explicit `RECORD_AUDIO` permission request, explicit clipboard copy, Navigation Compose host, honest offline states (zero fake transcripts/badges), and JVM unit tests — verified on GitHub Actions CI.

## 2. Commits Pushed to `origin/feature/android-native-offline`

- `d4f4559` — `Add Phase 5 completion report and update task tracker`
- `8df6c9a` — `Implement Phase 6 standalone dictation UI, navigation, and unit tests`

## 3. Implemented Components

- `feature/dictation/src/main/kotlin/so/notype/android/feature/dictation/`:
  - `DictationState.kt` — `DictationRoute`, `RecordingPhase`, `AppEnvironmentInfo`, `DictationUiState` (`wordCount`, `isOfflineReady`).
  - `DictationSessionController.kt` — real coroutine state machine wired to `AudioCaptureSource` and `SpeechRecognitionEngine` (never auto-starts, honest `ModelNotInstalled`/`PermissionRequired`/`Error` states, buffers PCM frames, cancels cleanly without invoking ASR, zero audio/transcript logging).
  - `ui/WaveformIndicator.kt` — accessible Compose `Canvas` bar waveform driven by `:core:audio`'s `WaveformAmplitude`.
  - `ui/SetupAndInfoScreens.kt` — `OnboardingScreen`, `OfflineReadinessScreen`, `AboutLicensesScreen`.
  - `ui/DictationScreens.kt` — `DashboardScreen`, `DictationScreen`, `TranscriptEditScreen` (Devanagari/Gujarati/Hinglish/English native system font fallback).
  - `ui/NotypeAppNavHost.kt` — Navigation Compose graph connecting all 6 screens.
- `app/src/main/kotlin/so/notype/android/MainActivity.kt` — wires `AndroidAudioRecordSource`, `SherpaOnnxSpeechEngine`, `DictationSessionController`, `ActivityResultContracts.RequestPermission` (explicit click only), explicit clipboard Copy, and deterministic `controller.release()` in `onDestroy()`.
- `feature/dictation/src/test/.../DictationSessionControllerTest.kt` — 6 unit tests using explicitly named test-only fakes (permission gating, honest `ModelNotInstalled`, EN/HI/GU/Hinglish recording + transcription flow, cancellation discarding PCM, engine failure with zero fake output, transcript edit/clear).
- Updated `.github/workflows/android-ci.yml` to run `:feature:dictation:testDebugUnitTest` and upload reports.

## 4. Verified GitHub Actions CI Evidence

- **Passing Run (`51097063246`):** https://github.com/dikshant363/notype-android/actions/runs/51097063246 — **`success` in 3m 10s**

| Check | Status | Evidence |
|---|---|---|
| `sherpa-onnx-2.0.4.aar` SHA-256 verification | **PASS** | Verified in CI |
| Unit tests (`:core:common`, `:core:audio`, `:core:asr`, `:feature:dictation`, `:app` both flavors) | **PASS** | `BUILD SUCCESSFUL in 39s` |
| Android Lint (`lintStandardDebug`, `lintOfflineOnlyDebug`) | **PASS** | `BUILD SUCCESSFUL in 44s` |
| APK Assembly (4 variants) | **PASS** | `BUILD SUCCESSFUL in 57s` |
| `offlineOnly` merged manifests omit `INTERNET` | **PASS** | Verified in CI |
| All merged manifests set `android:allowBackup="false"` | **PASS** | Verified in CI |
| Zero HTTP dependencies outside `:feature:models` | **PASS** | Verified in CI |
| 16 KB ELF page-size alignment (all 64-bit `.so` files) | **PASS** | **20 / 20 `.so` files** have `PT_LOAD min p_align=16384` |
| Compose UI instrumentation / Emulator visual / Real mic / Model inference | **NOT TESTED** | Not executed in headless JVM unit CI |

### Uploaded CI Artifacts
- `notype-android-apks-8df6c9a53e8d36e248323f7b3258acf0b61f573c` (`160,565,451` bytes): `app-offlineOnly-debug.apk` (`88M`), `app-offlineOnly-release-unsigned.apk` (`84M`), `app-standard-debug.apk` (`88M`), `app-standard-release-unsigned.apk` (`84M`).
- `notype-android-reports-8df6c9a53e8d36e248323f7b3258acf0b61f573c` (`84,014` bytes).

## 5. Next Phase Gate (Phase 7)

Awaiting explicit user approval to commit `docs/reports/PHASE_6_REPORT.md` + `TASKS.md`, proceed to **Phase 7 — Native Keyboard (`:feature:keyboard`)** (Android `InputMethodService`, `FOREGROUND_SERVICE_MICROPHONE` declaration & compliant user-initiated capture, hold-to-talk / tap-to-toggle / double-tap-latch state machine ported from upstream `DictationShortcutSessionController`, per-trigger cleanup snapshot from `ShortcutCleanupPreference`, safe `InputConnection` handling incl. password/PIN/OTP & `IME_FLAG_NO_PERSONALIZED_LEARNING` guards, Paste Again, Keyboard Setup screen, and behavioral JVM unit tests), and push `feature/android-native-offline` to verify on GitHub Actions CI.
