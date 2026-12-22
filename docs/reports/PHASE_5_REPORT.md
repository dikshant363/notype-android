# Phase 5 — Offline Speech Engine Report (`:core:asr`)

**Status:** COMPLETE — **GREEN on GitHub Actions CI (`ubuntu-latest`)** (awaiting user approval for Phase 6)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (HEAD pushed: `2d94b04`)
**Local Tools Installed:** **NONE**

---

## 1. Objective

Implement the strictly offline speech recognition layer in `:core:asr`: the `SpeechRecognitionEngine` contract, real `sherpa-onnx` `v2.0.4` adapter, SHA-256 model file verifier, Silero VAD wrapper, conservative hallucination/subtitle-credit filter, sequential streaming → local non-streaming fallback orchestrator, synthetic JVM unit tests, and an automated **16 KB ELF page-size alignment check** in GitHub Actions CI.

## 2. Commits Pushed to `origin/feature/android-native-offline`

- `db672fb` — `Add Phase 4 completion report and update task tracker`
- `2d94b04` — `Implement Phase 5 offline ASR engine, sherpa-onnx v2.0.4, Silero VAD, and 16 KB CI check`

## 3. Implemented Components (`:core:asr`)

- `SpeechRecognitionEngine.kt` — provider-agnostic offline contract (`SpeechRecognitionEngine`, `StreamingSession`, `ModelKind`: `WHISPER_ONNX`, `NEMO_CTC_INDIC_CONFORMER`, `DOLPHIN_CTC`, `EngineCapabilities`, `ModelLoadConfig`, `TranscriptionOptions`, `TranscriptionResult`, zero-network `AsrError` taxonomy).
- `ModelFileVerifier.kt` — streaming SHA-256 verification and canonical path-traversal rejection before loading native model files.
- `HallucinationFilter.kt` — conservative Whisper hallucination phrase suppression (`noSpeechProbability >= 0.1`) + exact multilingual `SubtitleCreditMatcher` adapted from upstream `Sources/TranscriptTextCore.swift` (MIT).
- `StreamingWithLocalFallback.kt` — strict sequential streaming → local batch fallback adapted from upstream `Sources/RealtimeTranscriptFallback.swift` (MIT); caller cancellation never triggers fallback.
- `SherpaOnnxSpeechEngine.kt` — real `sherpa-onnx` `v2.0.4` (`Apache-2.0`) `OfflineRecognizer` adapter supporting Whisper ONNX (including `LanguageMode.HI_EN` Hinglish auto-detect `language = ""`), AI4Bharat IndicConformer/NeMo CTC, and DataoceanAI Dolphin CTC; verifies SHA-256 before loading; runs on injected `CoroutineDispatcher`; idempotent `release()`.
- `SileroVadAdapter.kt` — real `sherpa-onnx` `Vad` + `SileroVadModelConfig` wrapper implementing `:core:audio`'s `VoiceActivityDetector` interface with SHA-256 file verification.
- Supply-chain & build updates:
  - `.gitignore`: ignores `*.aar` (58 MB prebuilt AAR is never committed to Git).
  - `settings.gradle.kts` & `core/asr/build.gradle.kts`: `flatDir` referencing CI-fetched `core/asr/libs/sherpa-onnx-2.0.4.aar`.
  - `app/build.gradle.kts`: `ndk.abiFilters += listOf("arm64-v8a", "x86_64")` (drops legacy `x86`).
  - `THIRD_PARTY_NOTICES.md`: documents `sherpa-onnx` `2.0.4` (`Apache-2.0`, SHA-256 pinned).
- Synthetic JVM unit tests (`core/asr/src/test/...`):
  - `HallucinationFilterTest`
  - `StreamingWithLocalFallbackTest`
  - `ModelFileVerifierTest` (includes Hinglish `whisperLanguageCode` check)

## 4. Verified GitHub Actions CI Evidence

- **Passing Run (`51095477874`):** https://github.com/dikshant363/notype-android/actions/runs/51095477874 — **`success` in 3m 39s**

| Check | Status | Evidence |
|---|---|---|
| `sherpa-onnx-2.0.4.aar` SHA-256 verification | **PASS** | `1a0408dd0b315e20c2f7a340476c56e5581e923f44e0dc38e9f7750640905efc` |
| Unit tests (`:core:common:test`, `:core:audio:testDebugUnitTest`, `:core:asr:testDebugUnitTest`, `:app:testStandardDebugUnitTest`, `:app:testOfflineOnlyDebugUnitTest`) | **PASS** | `BUILD SUCCESSFUL in 44s` |
| Android Lint (`lintStandardDebug`, `lintOfflineOnlyDebug`) | **PASS** | `BUILD SUCCESSFUL in 46s` |
| APK Assembly (4 variants) | **PASS** | `BUILD SUCCESSFUL in 1m 18s` |
| `offlineOnly` merged manifests omit `INTERNET` | **PASS** | Verified in CI |
| All merged manifests set `android:allowBackup="false"` | **PASS** | Verified in CI |
| Zero HTTP dependencies outside `:feature:models` | **PASS** | Verified in CI |
| **16 KB ELF page-size alignment (all 64-bit `.so` files)** | **PASS** | **20 / 20 `.so` files** (`arm64-v8a` & `x86_64`, both flavors) have `PT_LOAD min p_align=16384`: `libandroidx.graphics.path.so`, `libonnxruntime.so`, `libsherpa-onnx-c-api.so`, `libsherpa-onnx-cxx-api.so`, `libsherpa-onnx-jni.so` |
| Real audio model inference / WER / RTF / RAM / Streaming Zipformer | **NOT TESTED** | No downloaded model weights yet (Phase 9) |
| Physical device / Emulator runtime | **NOT TESTED** | Not executed in headless unit CI |

### Uploaded CI Artifacts
- `notype-android-apks-2d94b04eb97f1e86bfe272ea4b0ad2d8573f287c` (`160,340,422` bytes):
  - `app-offlineOnly-debug.apk` (`88M`)
  - `app-offlineOnly-release-unsigned.apk` (`84M`)
  - `app-standard-debug.apk` (`88M`)
  - `app-standard-release-unsigned.apk` (`84M`)
- `notype-android-reports-2d94b04eb97f1e86bfe272ea4b0ad2d8573f287c` (`77,304` bytes).

## 5. Honest Notes & Optimization Flags

1. **Universal APK size:** Bundling both `arm64-v8a` and `x86_64` ONNX Runtime native libraries increased APK size to `84M` (release unsigned) / `88M` (debug). Phase 13 release prep should emit per-ABI split APKs/AAB so phone installs only carry `arm64-v8a`.
2. **Streaming Zipformer:** `SherpaOnnxSpeechEngine.startStream()` honestly returns `AsrError.StreamingNotSupported` until streaming Zipformer (`OnlineRecognizer`) model manifests are wired in Phase 9.
3. **Silero VAD weights:** `SileroVadAdapter` is compiled and verified against `sherpa-onnx` v2.0.4; bundling/downloading the verified `silero_vad.onnx` asset file itself happens alongside model packaging in Phase 9.

## 6. Next Phase Gate (Phase 6)

Awaiting explicit user approval to commit `docs/reports/PHASE_5_REPORT.md` + `TASKS.md`, proceed to **Phase 6 — Standalone Dictation Experience (`:feature:dictation`, `:app`)** (Compose screens: Onboarding, Offline Readiness, Dashboard, Dictation, Transcript Editing, About & Licenses; ViewModel state management; navigation; accessibility semantics; unit tests), and push `feature/android-native-offline` to verify on GitHub Actions CI.
