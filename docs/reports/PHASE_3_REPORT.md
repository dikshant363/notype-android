# Phase 3 — Android Project Configuration & Design System Report

**Status:** COMPLETE — **GREEN on GitHub Actions CI (`ubuntu-latest`)** (awaiting user approval for Phase 4)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (HEAD pushed: `c3e81ad`)
**Local Tools Installed:** **NONE**

---

## 1. Objective

Scaffold the reproducible multi-module Kotlin/Gradle Android project, dual distribution flavors (`standard` and zero-`INTERNET` `offlineOnly`), `:core:common` domain models, `:core:designsystem` Material 3 theme (with native Indic font fallback), honest Phase 3 Foundation UI in `:app`, updated `.gitignore`, and GitHub Actions CI (`ubuntu-latest`) — then verify compilation, unit tests, lint, manifest/dependency security gates, and APK packaging on GitHub Actions.

## 2. Commits Pushed to `origin/feature/android-native-offline`

- `e47368a` — `Add Phase 2 architecture, security, privacy, and Android docs`
- `d6a84c3` — `Scaffold Phase 3 Android Gradle project, design system, and CI`
- `f0bff46` — `Anchor models/ ignore pattern to repo root and track :feature:models` *(caught and fixed `.gitignore` matching `feature/models/`)*
- `c3e81ad` — `Expose Compose BOM via api() in :core:designsystem for androidTest lint` *(fixed first CI run lint classpath failure)*

*(Nothing pushed to `main`; no PR opened, merged, or released.)*

## 3. Modules & Stack Configured

- **Build Stack:** JDK `17` (Temurin), Gradle `8.13`, AGP `8.13.0`, Kotlin `2.2.20`, Compose Compiler plugin `2.2.20`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, Compose BOM `2025.12.00`, `core-ktx 1.17.0`, `activity-compose 1.10.1`, `lifecycle 2.9.1`, `navigation-compose 2.9.0`, `kotlinx-coroutines 1.11.0`, `junit 4.13.2`.
- **14 Gradle Modules Wired:** `:app`, `:core:common`, `:core:audio`, `:core:asr`, `:core:text`, `:core:database`, `:core:security`, `:core:designsystem`, `:feature:dictation`, `:feature:keyboard`, `:feature:history`, `:feature:vocabulary`, `:feature:models`, `:feature:settings`.
- **Implemented in Phase 3:**
  - `:core:common`: `LanguageMode` (`en`, `hi`, `gu`, `hi-en` Hinglish), `ScriptMode`, `CleanupMode`, `DeviceProfile`, `AppResult`/`AppError`, and `LanguageModeTest`.
  - `:core:designsystem`: `NotypeColors`, `NotypeTheme` (light/dark Material 3, `FontFamily.SansSerif` for native Devanagari/Gujarati system fallback), `NotypeSectionCard`, `NotypeStatusBadge`.
  - `:app`: `MainActivity` honest Phase 3 Foundation screen, `standard` flavor (`INTERNET` isolated to `app/src/standard/AndroidManifest.xml`), `offlineOnly` flavor (**no `INTERNET` permission**), `android:allowBackup="false"`, `data_extraction_rules.xml`, `full_backup_content.xml`.
  - `.github/workflows/android-ci.yml`: builds, tests, lints, audits manifests/dependencies, and uploads APK + report artifacts.
  - Updated `.gitignore` and `THIRD_PARTY_NOTICES.md` (added Phase 3 dependencies + Apache-2.0 / EPL-1.0 notices).

## 4. Verified GitHub Actions CI Evidence

- **Initial Run (`51090741093`):** Unit tests **PASS**; Android Lint **FAIL** (`implementation(platform(compose-bom))` needed `api(platform(...))` in `:core:designsystem`).
- **Passing Run (`51091561136`):** https://github.com/dikshant363/notype-android/actions/runs/51091561136 — **`success` in 4m 53s**

| Check | Status | Evidence |
|---|---|---|
| Unit tests (`:core:common:test`, `:app:testStandardDebugUnitTest`, `:app:testOfflineOnlyDebugUnitTest`) | **PASS** | `BUILD SUCCESSFUL in 1m 36s` |
| Android Lint (`:app:lintStandardDebug`, `:app:lintOfflineOnlyDebug`) | **PASS** | `BUILD SUCCESSFUL in 47s` |
| APK Assembly (4 variants) | **PASS** | `BUILD SUCCESSFUL in 2m 4s` |
| `offlineOnly` merged manifests omit `INTERNET` | **PASS** | `PASS: offlineOnly manifests omit INTERNET permission.` |
| All merged manifests set `android:allowBackup="false"` | **PASS** | `PASS: android:allowBackup=false verified.` |
| Zero HTTP dependencies outside `:feature:models` | **PASS** | `PASS: No HTTP client dependencies outside :feature:models.` |
| Emulator / Runtime / Airplane-Mode / Physical Device | **NOT TESTED** | No ASR engine or UI features exist yet; physical devices prohibited |

### Verified Uploaded CI Artifacts (`retention-days: 14`)
- `notype-android-apks-c3e81ad9c7224e96949b55d6869ae7e71a1f3ca9` (`38,615,840` bytes):
  - `app-offlineOnly-debug.apk` (`12M`)
  - `app-offlineOnly-release-unsigned.apk` (`7.9M`)
  - `app-standard-debug.apk` (`12M`)
  - `app-standard-release-unsigned.apk` (`7.9M`)
- `notype-android-reports-c3e81ad9c7224e96949b55d6869ae7e71a1f3ca9` (`58,022` bytes)

## 5. Known Notes / Non-Blocking Warnings

1. **GitHub Actions deprecation annotations:** Runners warned about Node.js 20 deprecation on `@v4` actions and `actions/setup-java@v4` → `v5`. Upgrade action majors cleanly in a later CI hardening step.
2. **Gradle wrapper JAR:** `gradle/wrapper/gradle-wrapper.properties` pins Gradle `8.13`, and CI runs `gradle/actions/setup-gradle@v4` (`gradle-version: '8.13'`). No binary `gradle-wrapper.jar` was downloaded/committed onto the Mac to avoid local downloads.
3. **Phase 3 is a foundation scaffold only:** Dictation, audio capture, ASR, keyboard, history, vocabulary, and model downloading are **not yet implemented** (Phases 4–11).

## 6. Next Phase Gate (Phase 4)

Awaiting explicit user approval to commit this report + `TASKS.md` update and proceed to **Phase 4 — Audio Subsystem (`:core:audio`)**:
- `AudioCaptureSource` abstraction + Android `AudioRecord` implementation (16 kHz mono PCM, format validation, resampling fallback).
- Port of upstream `LiveAudioLevelNormalizer`, `WaveformAmplitude` math, and `RecordingCaptureTiming` generation-guard semantics into idiomatic Kotlin.
- Deterministic release & JVM unit tests with synthetic PCM fixtures, verified on GitHub Actions CI.
