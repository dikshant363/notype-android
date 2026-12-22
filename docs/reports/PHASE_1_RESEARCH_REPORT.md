# Phase 1 — Reuse Research & Feasibility Report (NoType Android)

**Status:** COMPLETE (awaiting user review & approval to begin Phase 2)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (base Phase 0 commit `e894e53`)
**Build Strategy:** GitHub Actions CI (`ubuntu-latest`) — **zero local tool installation**

---

## 1. Objective

Complete reuse-before-build research, offline ASR/LLM engine comparison, model licensing audit, Android feasibility review, device compatibility strategy, and privacy threat modeling — **with zero application code written and zero tools installed locally**.

## 2. Deliverables Created

1. [docs/research/REUSE_AUDIT.md](../research/REUSE_AUDIT.md) — full reuse matrix covering upstream Swift source, tests, assets, and open-source Android voice keyboard ecosystem.
2. [docs/research/ANDROID_FEASIBILITY.md](../research/ANDROID_FEASIBILITY.md) — Android 14/15/16+ `InputMethodService` + `FOREGROUND_SERVICE_MICROPHONE` rules, `InputConnection` safety, 16 KB page-size mandate, offline-pack architecture, and GitHub Actions CI-only workflow feasibility.
3. [docs/research/ASR_COMPARISON.md](../research/ASR_COMPARISON.md) — evidence-based matrix comparing `sherpa-onnx`, `whisper.cpp`, and `Vosk`, plus optional `llama.cpp` evaluation and reproducible benchmark plan (zero fabricated metrics).
4. [docs/research/MODEL_LICENSING.md](../research/MODEL_LICENSING.md) — verified licenses for upstream code, fonts, engines, ASR/VAD models, and optional LLM families.
5. [docs/research/DEVICE_COMPATIBILITY.md](../research/DEVICE_COMPATIBILITY.md) — `minSdk`/`targetSdk` guidance, ABI strategy (`arm64-v8a` primary, `x86_64` CI/dev), 16 KB alignment, capability-aware model profiles.
6. [docs/research/PRIVACY_THREAT_MODEL.md](../research/PRIVACY_THREAT_MODEL.md) — 12-threat matrix, trust boundaries, `INTERNET` isolation caveat (including optional `offlineOnly` flavor option), backup exclusion, Zip Slip & checksum protection, and CI audit plan.

## 3. Key Decisions Recommended for Phase 2 Sign-Off

1. **Primary Offline ASR Engine:** **`sherpa-onnx`** (`Apache-2.0`) behind `SpeechRecognitionEngine`, paired with **Silero VAD** (`MIT`).
2. **Secondary / Benchmark Engine:** **`whisper.cpp`** (`MIT`) kept pluggable behind the same interface for Hinglish/Gujlish code-switching comparison.
3. **Vosk:** Rejected as primary (Gujarati mobile model ~700 MB; transitive JNA 16 KB pin hazard).
4. **Optional Local LLM:** **`llama.cpp`** (`MIT`) strictly optional in Phase 10 and disabled by default; deterministic cleanup (`:core:text`) works fully standalone.
5. **Reusable Upstream Specs (idiomatic Kotlin rewrite, zero Swift line-by-line ports):** 8 pure-logic modules (`TranscriptTextCore`, `PostProcessingService` rules, `DictationShortcutSessionController`, `ShortcutCleanupPreference`, `LiveAudioLevelNormalizer`, `WaveformAmplitude`, `RecordingCaptureTiming`, `RealtimeTranscriptFallback` + `PipelineHistoryRetry`).
6. **Excluded / Conflicting Upstream Behavior:** All Groq/OpenAI cloud code excluded; forced Devanagari-to-Latin stripping (`TypewriterComposer.swift`, commit `2e694bf`) **rejected** in favor of native Hindi/Gujarati script output.
7. **License Exclusions:** `Sayboard` (`GPL-3.0-only`) and `FUTO Keyboard` ("Source First") are UX concepts only — **do not copy code**.
8. **16 KB Page-Size Compliance:** Mandatory for API 35+ on Google Play starting **February 1, 2027**; enforce NDK r28+/AGP 8.5.1+/aligned `.so` CI verification from Phase 3 onward.

## 4. Open Decisions Needed Before / During Phase 2

1. **Approve `sherpa-onnx` as primary ASR engine** (with `whisper.cpp` as benchmark path).
2. **Approve optional `offlineOnly` build flavor** (zero `INTERNET` permission; manual SAF model import) alongside standard model-downloader flavor.
3. **Confirm Hindi / Gujarati default script output** (native Devanagari / Gujarati script default, optional user transliteration later).
4. **Confirm Silero VAD delivery** (~629 KB quantized ONNX — bundle inside APK for instant offline readiness vs download separately).
5. **Confirm upstream repo reference** (stay pinned at `5d6608f` without merging `nishant-Tiwari24/notype`).

## 5. Verification & Honesty Check

- **Code written:** NONE (documentation only).
- **Local tools installed:** NONE.
- **Benchmarks fabricated:** NONE — all unmeasured WER/CER/RTF/RAM/latency figures explicitly marked `UNKNOWN` in `ASR_COMPARISON.md`.
- **Tests run:** `git status` and `git diff --check` only (no Android project exists yet; local `make check` not run).
- **Push / PR / Release / Phone:** NONE.

## 6. Remaining Risks

- Exact English/Hindi/Gujarati code-switching accuracy and ARM64 RAM/latency remain `UNKNOWN` until benchmarked on representative devices.
- Exact `sherpa-onnx` release tag (`v2.x` AAR coordinates), `minSdkVersion`, and exact IndicConformer Hugging Face revision/SHA-256 checksums must be verified directly when pinning dependencies in Phase 3 and Phase 9.
- Interactive microphone/IME/airplane-mode QA cannot run on the local Mac without an Android SDK/emulator; CI `ubuntu-latest` KVM emulator tests + later manual device QA will be required before claiming runtime readiness.
