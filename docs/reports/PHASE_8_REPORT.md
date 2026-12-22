# Phase 8 — Text Processing and Vocabulary Report (`:core:text`, `:feature:vocabulary`)

**Status:** COMPLETE — **GREEN on GitHub Actions CI (`ubuntu-latest`)** (awaiting user approval for Phase 9)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (HEAD pushed: `f4e5b13`)
**Local Tools Installed:** **NONE**

---

## 1. Objective

Implement deterministic, strictly offline text processing (`:core:text`) and custom vocabulary management (`:feature:vocabulary`) with zero meaning rewrites, zero Devanagari/Gujarati suppression, safe vocabulary matching that never invents unspoken terms, bounded zero-dependency JSON import/export, optional `LocalLlmPostProcessor` boundary for Phase 10, Compose UI wired into the Dashboard, and JVM unit tests verified on GitHub Actions CI.

## 2. Commits Pushed to `origin/feature/android-native-offline`

- `1962b80` — `Add Phase 7 completion report and update task tracker`
- `0ec52a7` — `Implement Phase 8 deterministic text cleanup, vocabulary, and unit tests`
- `f4e5b13` — `Fix trailing filler comma removal and cross-module smart casts in Phase 8` *(caught & fixed by first CI run `51100108148`)*

## 3. Implemented Components

### `:core:text`
- `TextCleanupModels.kt` — `VocabularyEntry`, `DictionaryProfile`, `TextCleanupOptions`, `TextCleanupResult`.
- `DeterministicTextProcessor.kt` — exact-wording preservation mode, whitespace/punctuation normalization (respects Devanagari danda `।` and Gujarati/Hinglish text), conservative hesitation-only filler removal (`um`/`uh`/`er`/`erm`/`hmm` — keeps meaningful words like `"yes"`/`"yeah"`), and Unicode-boundary `VocabularyMatcher` (`hi-en` Hinglish matches `hi`, `en`, `hi-en`, and `*` entries; never invents unspoken words).
- `TranscriptOutputSanitizer.kt` — idiomatic Kotlin port of upstream `Sources/TranscriptTextCore.swift` `TranscriptOutputSanitizer` (MIT): quote stripping, `EMPTY` distrust (`>= 60` alphanumeric chars), 12-word prompt-echo guard, instruction-execution guard.
- `LocalLlmPostProcessor.kt` — optional Phase 10 interface (`llama.cpp` boundary; app works 100% deterministically without it).

### `:feature:vocabulary` & wiring
- `VocabularyRepository.kt` — `VocabularyRepository` interface + `InMemoryVocabularyRepository` (explicitly disclosed as in-memory until Phase 11 Room migration) supporting add/edit/remove, project dictionaries, language tags, case sensitivity, pronunciation hints, control-character sanitization, and Delete All.
- `VocabularyCodec.kt` — zero-dependency, size-bounded (`256 KB`, `2,000` entries, `120`-char strings) JSON import/export preserving UTF-8 Devanagari/Gujarati/Hinglish text and rejecting oversized/malformed payloads (`PRIVACY_THREAT_MODEL.md` T9).
- `VocabularyScreen.kt` — accessible Compose UI wired into `NotypeAppNavHost` & `DashboardScreen` via a composable slot; `DictationSessionController` runs `DeterministicTextProcessor` on transcription results using active vocabulary entries.

### Unit Tests
- `core/text/src/test/.../DeterministicTextProcessorTest.kt`
- `core/text/src/test/.../TranscriptOutputSanitizerTest.kt`
- `feature/vocabulary/src/test/.../VocabularyCodecAndRepositoryTest.kt`

## 4. Verified GitHub Actions CI Evidence

- **Initial Run (`51100108148`):** Caught cross-module smart casts in `VocabularyCodec.kt` and leading comma after `"um,"` removal in `DeterministicTextProcessor.kt` (both fixed in `f4e5b13`).
- **Passing Run (`51100731438`):** https://github.com/dikshant363/notype-android/actions/runs/51100731438 — **`success` in 3m 3s**

| Check | Status | Evidence |
|---|---|---|
| `sherpa-onnx-2.0.4.aar` SHA-256 verification | **PASS** | Verified in CI |
| Unit tests (`:core:common`, `:core:audio`, `:core:asr`, `:core:text`, `:feature:dictation`, `:feature:keyboard`, `:feature:vocabulary`, `:app` both flavors) | **PASS** | `BUILD SUCCESSFUL in 29s` |
| Android Lint (`lintStandardDebug`, `lintOfflineOnlyDebug`) | **PASS** | `BUILD SUCCESSFUL in 41s` |
| APK Assembly (4 variants) | **PASS** | `BUILD SUCCESSFUL in 1m 1s` |
| `offlineOnly` zero-`INTERNET`, `allowBackup="false"`, IME manifest checks, zero HTTP deps outside `:feature:models` | **PASS** | All verified in CI |
| 16 KB ELF page-size alignment (all 64-bit `.so` files) | **PASS** | **20 / 20 `.so` files** (`PT_LOAD min p_align=16384`) |
| Room persistence for vocabulary | **PENDING (Phase 11)** | Currently in-memory; honestly disclosed in UI |

### Uploaded CI Artifacts
- `notype-android-apks-f4e5b13385da631471289b4169b1e24049e07af5` (`160,886,217` bytes): `app-offlineOnly-debug.apk` (`88M`), `app-offlineOnly-release-unsigned.apk` (`84M`), `app-standard-debug.apk` (`88M`), `app-standard-release-unsigned.apk` (`84M`).
- `notype-android-reports-f4e5b13385da631471289b4169b1e24049e07af5` (`108,952` bytes).

## 5. Next Phase Gate (Phase 9)

Awaiting explicit user approval to commit `docs/reports/PHASE_8_REPORT.md` + `TASKS.md`, proceed to **Phase 9 — Model Manager and Multilingual Support (`:feature:models`)** (model catalogue metadata for EN / HI / GU / Hinglish with verified licenses & honest `UNKNOWN` benchmarks, device-capability profile matcher, storage headroom check `>= 2.2x`, SHA-256 + Zip Slip safe archive extractor + atomic install/rollback, `standard`-flavor isolated HTTPS downloader vs `offlineOnly` SAF local import, Languages & Model Manager Compose screens, and integrity/Zip-Slip unit tests), and push `feature/android-native-offline` to verify on GitHub Actions CI.
