# Phase 11 — Storage, Security, and Privacy Report (`:core:database`, `:core:security`, `:feature:history`, `:feature:settings`)

**Status:** COMPLETE — **GREEN on GitHub Actions CI (`ubuntu-latest`)** (awaiting user approval for Phase 12)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (HEAD pushed: `b4392f3`)
**Local Tools Installed:** **NONE**

---

## 1. Objective

Implement local-only Room SQLite persistence (entities, DAOs, database singleton, explicit migration hook, retention policy), DataStore preferences, Android Keystore AES-256-GCM helper and content redactor, History & Search, Settings, and Privacy Compose screens with full Delete All / Reset actions, race-safe `PipelineHistoryRetry` state logic, and JVM unit tests — with zero transcript/audio logging and strict offline enforcement.

## 2. Commits Pushed to `origin/feature/android-native-offline`

- `f15f16b` — Phase 10 report and `TASKS.md` update
- `9e2dff0` — `feat(storage,security): Phase 11 Room DB, DataStore, Keystore, History, Settings & Privacy`
- `b4392f3` — `fix(database): move DAY_MS constant to file scope for RetentionPolicy enum init`

## 3. Implemented Components

### `:core:database`
- Added Room `2.8.5`, DataStore Preferences `1.3.0`, and KSP `2.2.20-2.0.4` (`Apache License 2.0` recorded in [THIRD_PARTY_NOTICES.md](../../THIRD_PARTY_NOTICES.md)).
- `RoomEntities.kt` — `TranscriptHistoryEntity` (omits raw audio paths, screenshots, window titles, prompts), `DictionaryEntity`, `VocabularyEntryEntity`, `InstalledModelEntity`.
- `NotypeDaos.kt` — `TranscriptHistoryDao` (observe, SQL `LIKE` search, upsert, delete by ID, `deleteOlderThan`, `deleteAll`), `VocabularyDao`, `InstalledModelDao`.
- `NotypeDatabase.kt` — `notype_offline.db`, `SCHEMA_VERSION = 1`, `exportSchema = false`, explicit `MIGRATIONS` array for future tested schema upgrades.
- `RetentionPolicy.kt` — `NONE`, `SEVEN_DAYS`, `THIRTY_DAYS`, `UNLIMITED`, `savesHistory`, clamped `pruneCutoffEpochMs()`, safe `fromName()`.
- `NotypePreferencesStore.kt` — `DataStore<Preferences>` wrapper for language mode, cleanup mode, filler removal, retention policy, and disabled-by-default `localLlmEnabled`, plus `resetAll()`.
- `RetentionPolicyTest.kt` — JVM unit tests covering all policies, zero clamping, and unknown-name fallback.

### `:core:security`
- `KeystoreCrypto.kt` — Android Keystore `AES/GCM/NoPadding` 256-bit helper with randomized IV and 128-bit auth tag (no API keys stored, no plaintext logging).
- `ContentRedactor.kt` — emits structural metadata only (`text(chars=...)`, `audio(samples=..., rateHz=...)`).
- `ContentRedactorTest.kt` — verifies zero content leakage across English, Hindi (Devanagari), Gujarati, and Hinglish samples.

### `:feature:history`
- `PipelineHistoryRetry.kt` — race-safe retry outcome rule ported idiomatically from upstream `Sources/PipelineHistoryRetry.swift` (MIT).
- `HistoryScreens.kt` — `HistoryAndSearchScreen` connected to `TranscriptHistoryDao` (search, explicit copy, per-item delete, Delete All History).
- `PipelineHistoryRetryTest.kt` — JVM unit tests covering `Saved` (retry error clearing vs unrelated error preservation), `NoText`, `Removed`, and thrown exception safety.

### `:feature:settings` & `:app` Navigation
- `SettingsAndPrivacyScreens.kt` — `SettingsScreen` (default language, exact wording/filler toggles, retention policy chips) and `PrivacyScreen` (honest offline guarantees, Delete All History, Delete All Vocabulary, Reset All App Data).
- Wired `HISTORY`, `SETTINGS`, and `PRIVACY` routes into [DictationState.kt](../../feature/dictation/src/main/kotlin/so/notype/android/feature/dictation/DictationState.kt), [DictationScreens.kt](../../feature/dictation/src/main/kotlin/so/notype/android/feature/dictation/ui/DictationScreens.kt), [NotypeAppNavHost.kt](../../feature/dictation/src/main/kotlin/so/notype/android/feature/dictation/ui/NotypeAppNavHost.kt), and [MainActivity.kt](../../app/src/main/kotlin/so/notype/android/MainActivity.kt).
- Updated stale Dashboard copy referencing Phase 9/10/11 as upcoming.

## 4. Verified GitHub Actions CI Evidence

- **First Run (`51106337682` on `9e2dff0`):** Failed at `:core:database:compileDebugKotlin` — Kotlin enum constructor referenced `companion object` constant `MILLIS_PER_DAY`. Fixed in `b4392f3` by introducing top-level `private const val DAY_MS`.
- **Passing Run (`51106991163` on `b4392f3`):** https://github.com/dikshant363/notype-android/actions/runs/51106991163 — **`success` in 5m 37s**

| Check | Status | Evidence |
|---|---|---|
| `sherpa-onnx-2.0.4.aar` SHA-256 verification | **PASS** | `PASS: sherpa-onnx-2.0.4.aar SHA-256 verified.` |
| Unit tests (all 12 modules incl. `:core:security`, `:core:database`, `:feature:history`) | **PASS** | `BUILD SUCCESSFUL in 45s` |
| Android Lint (`lintStandardDebug`, `lintOfflineOnlyDebug`) | **PASS** | `BUILD SUCCESSFUL in 1m 7s` |
| APK Assembly (4 variants) | **PASS** | `BUILD SUCCESSFUL in 2m 39s` |
| `offlineOnly` merged manifests omit `INTERNET` | **PASS** | Verified in CI |
| `android:allowBackup="false"` in all merged manifests | **PASS** | Verified in CI |
| IME `foregroundServiceType="microphone"` & `BIND_INPUT_METHOD` | **PASS** | Verified in CI |
| No HTTP deps / network APIs outside `standard` `:feature:models` | **PASS** | Verified in CI |
| Source audit for logging/network in Phase 11 files | **PASS** | Local grep: no `Log.`, `println`, or HTTP APIs |
| 16 KB ELF page-size alignment (all 64-bit `.so` files) | **PASS** | **24 / 24 `.so` files** (`PT_LOAD min p_align=16384`), including new `libdatastore_shared_counter.so` |
| Universal APK sizes (CI artifacts) | RECORDED | `app-standard-debug.apk` / `app-offlineOnly-debug.apk`: **89M**; unsigned release APKs: **85M** |
| On-device Room migration / Keystore / DataStore runtime behavior | **NOT TESTED** | No Android emulator or physical device run in Phase 11 |
| Live dictation auto-saving to Room & Room-backed `VocabularyRepository` | **NOT YET WIRED** | `VocabularyRepository` remains in-memory; `PrivacyScreen` clears both Room & in-memory stores |

## 5. Non-Blocking Warnings & Known Limitations

- GitHub Actions emitted the pre-existing Node.js 20 deprecation notice for `@v4` actions (`actions/setup-java@v4` → `v5`, etc.). Tracked for Phase 13 CI hardening.
- `NotypeDatabase` currently sets `exportSchema = false` at `SCHEMA_VERSION = 1`. Enabling exported JSON schemas + Room `MigrationTestHelper` tests is tracked for Phase 12 before any future schema bump.
- Live transcription persistence into `TranscriptHistoryDao` (respecting `RetentionPolicy` + `EditorInputPolicy`) and swapping `InMemoryVocabularyRepository` to a Room-backed repository remain follow-up wiring items.

## 6. Next Phase Gate (Phase 12)

Awaiting explicit user approval to commit `docs/reports/PHASE_11_REPORT.md` + `TASKS.md` and proceed to **Phase 12 — Testing and Optimization (`docs/testing/`)** (expanded tests across modules, Room schema export/migration test plan, reproducible licensed benchmark corpus for EN/HI/GU/Hinglish, and headless CI emulator verification plan).
