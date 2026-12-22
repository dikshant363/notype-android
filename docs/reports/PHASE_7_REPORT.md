# Phase 7 — Native Keyboard Report (`:feature:keyboard`)

**Status:** COMPLETE — **GREEN on GitHub Actions CI (`ubuntu-latest`)** (awaiting user approval for Phase 8)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (HEAD pushed: `53fd101`)
**Local Tools Installed:** **NONE**

---

## 1. Objective

Implement the native offline Android `InputMethodService` voice keyboard (`:feature:keyboard`) complying with Android 14/15/16+ `FOREGROUND_SERVICE_MICROPHONE` while-in-use rules, reusing upstream MIT trigger/cleanup state-machine logic idiomatically in Kotlin, guarding password/PIN/OTP and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields, implementing safe `InputConnection` insertion with **Paste Again**, adding a Compose **Keyboard Setup** screen wired to the Dashboard, and verifying via JVM unit tests + merged-manifest CI checks on GitHub Actions.

## 2. Commits Pushed to `origin/feature/android-native-offline`

- `ae13f38` — `Add Phase 6 completion report and update task tracker`
- `53fd101` — `Implement Phase 7 native InputMethodService keyboard, setup screen, and unit tests`

## 3. Implemented Components (`:feature:keyboard` & wiring)

- `feature/keyboard/src/main/AndroidManifest.xml` — `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE`, and `NotypeInputMethodService` (`BIND_INPUT_METHOD`, `foregroundServiceType="microphone"`, `exported="true"`).
- `res/xml/method.xml` & `res/values/strings.xml` — voice IME subtypes for `en_US`, `hi_IN` (Hindi / Hinglish), and `gu_IN`.
- `KeyboardTriggerController.kt` — hold-to-talk, tap-to-toggle, and optional double-tap-to-latch state machine ported from upstream `Sources/ShortcutCore/DictationShortcutSessionController.swift` (MIT).
- `TriggerCleanupPreference.kt` — per-trigger cleanup override snapshot ported from upstream `Sources/ShortcutCleanupPreference.swift` (MIT).
- `EditorInputPolicy.kt` — pure-bitmask guard detecting password/visible-password/web-password/number-PIN fields, multiline editors, and `IME_FLAG_NO_PERSONALIZED_LEARNING`.
- `SafeTranscriptInserter.kt` — verifies editor session ID matches before committing inside batch edit; holds uninserted text in memory (never auto-persisted or copied to global clipboard) for **Paste Again** when apps switch or `InputConnection` closes.
- `NotypeInputMethodService.kt` — lightweight native-View IME reusing `AndroidAudioRecordSource` + `SherpaOnnxSpeechEngine`: explicit mic touch only, stops cleanly in `onFinishInputView`/`onDestroy`, promotes foreground mic service with a quiet ongoing notification strictly while recording (no transcript/audio text), blocks password fields, cycles `EN` / `HI` / `GU` / `Hinglish`, toggles Exact/Clean, provides Cancel, Paste Again, Backspace, and Keyboard Switcher.
- `KeyboardSetupScreen.kt` — 3-step Compose setup screen wired into `NotypeAppNavHost` & `DashboardScreen` via a composable slot (zero cross-feature dependency).
- JVM unit tests (`feature/keyboard/src/test/...`):
  - `KeyboardTriggerControllerTest`
  - `TriggerCleanupPreferenceTest`
  - `EditorInputPolicyTest`
  - `SafeTranscriptInserterTest`
- Updated `.github/workflows/android-ci.yml` to run `:feature:keyboard:testDebugUnitTest`, upload reports, and verify `NotypeInputMethodService` declares `foregroundServiceType="microphone"` and `BIND_INPUT_METHOD` in merged manifests.

## 4. Verified GitHub Actions CI Evidence

- **Passing Run (`51098631201`):** https://github.com/dikshant363/notype-android/actions/runs/51098631201 — **`success` in 3m 3s**

| Check | Status | Evidence |
|---|---|---|
| `sherpa-onnx-2.0.4.aar` SHA-256 verification | **PASS** | Verified in CI |
| Unit tests (`:core:common`, `:core:audio`, `:core:asr`, `:feature:dictation`, `:feature:keyboard`, `:app` both flavors) | **PASS** | `BUILD SUCCESSFUL in 38s` |
| Android Lint (`lintStandardDebug`, `lintOfflineOnlyDebug`) | **PASS** | `BUILD SUCCESSFUL in 42s` |
| APK Assembly (4 variants) | **PASS** | `BUILD SUCCESSFUL in 58s` |
| `offlineOnly` merged manifests omit `INTERNET` | **PASS** | Verified in CI |
| All merged manifests set `android:allowBackup="false"` | **PASS** | Verified in CI |
| IME `foregroundServiceType="microphone"` & `BIND_INPUT_METHOD` | **PASS** | Verified in CI across all merged manifests |
| Zero HTTP dependencies outside `:feature:models` | **PASS** | Verified in CI |
| 16 KB ELF page-size alignment (all 64-bit `.so` files) | **PASS** | **20 / 20 `.so` files** have `PT_LOAD min p_align=16384` |
| Interactive IME focus/app-switch/foreground mic test | **NOT TESTED** | Requires emulator or manual device QA |

### Uploaded CI Artifacts
- `notype-android-apks-53fd101af407977bd07fd0855af20d119268dea2` (`160,696,742` bytes): `app-offlineOnly-debug.apk` (`88M`), `app-offlineOnly-release-unsigned.apk` (`84M`), `app-standard-debug.apk` (`88M`), `app-standard-release-unsigned.apk` (`84M`).
- `notype-android-reports-53fd101af407977bd07fd0855af20d119268dea2` (`94,393` bytes).

## 5. Next Phase Gate (Phase 8)

Awaiting explicit user approval to commit `docs/reports/PHASE_7_REPORT.md` + `TASKS.md`, proceed to **Phase 8 — Text Processing and Vocabulary (`:core:text`, `:feature:vocabulary`)** (deterministic cleanup pipeline preserving exact wording, punctuation/whitespace normalization, optional filler removal, EN/HI/GU/Hinglish script rules without stripping Devanagari/Gujarati, safe custom vocabulary correction that never invents unspoken terms, project dictionaries, bounded JSON import/export, optional `LocalLlmPostProcessor` interface for Phase 10, Vocabulary Compose screen, and unit tests), and push `feature/android-native-offline` to verify on GitHub Actions CI.
