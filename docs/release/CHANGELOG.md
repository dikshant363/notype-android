# Changelog — NoType Android

## `0.1.0-alpha.1` (Unreleased — `feature/android-native-offline`)

### Added
- **Architecture & Research (Phases 0–2):** Complete repository audit, reuse matrix, ASR engine comparison (`sherpa-onnx` primary), model licensing & privacy threat model, Android architecture spec, updated `AGENTS.md`/`README.md`/`CONTRIBUTING.md`/`SECURITY.md`/`PRIVACY.md`/`THIRD_PARTY_NOTICES.md`, archived macOS reference docs.
- **Project & Design System (Phase 3):** 14-module Gradle Kotlin DSL project (`AGP 8.13.0`, `Kotlin 2.2.20`, `compileSdk/targetSdk 36`, `minSdk 26`), `standard` and zero-`INTERNET` `offlineOnly` flavors, Material 3 light/dark design system with Indic script fallback, GitHub Actions CI (`ubuntu-latest`).
- **Audio Pipeline (Phase 4):** `AudioRecord` capture (`AndroidAudioRecordSource`), format validation, PCM16→Float32 & linear resampling (`PcmAudioProcessor`), live waveform normalizer, generation-guarded timing, VAD interface boundary.
- **Offline Speech Engine (Phase 5):** `SpeechRecognitionEngine` contract, `SherpaOnnxSpeechEngine` (`sherpa-onnx 2.0.4`, SHA-256 verified in CI), `SileroVadAdapter`, `ModelFileVerifier`, `HallucinationFilter`, `StreamingWithLocalFallback`, automated 16 KB ELF alignment check.
- **Standalone Dictation App (Phase 6):** Compose screens (`Onboarding`, `Offline Readiness`, `Dashboard`, `Dictation`, `Transcript Editor`, `About & Licenses`), `DictationSessionController`, accessible waveform indicator, Navigation Compose wiring.
- **Native System Keyboard (Phase 7):** `NotypeInputMethodService` (`FOREGROUND_SERVICE_MICROPHONE`, `BIND_INPUT_METHOD`), hold/tap/double-tap-latch controller, per-trigger cleanup snapshot, `EditorInputPolicy` (password/OTP/incognito guards), `SafeTranscriptInserter`, `Paste Again`, `KeyboardSetupScreen`.
- **Text Processing & Vocabulary (Phase 8):** `DeterministicTextProcessor` (exact wording, whitespace/punctuation incl. Devanagari danda `।`, hesitation filler removal, EN/HI/GU/Hinglish script preservation), `VocabularyMatcher`, `TranscriptOutputSanitizer`, bounded JSON `VocabularyCodec`, `VocabularyScreen`.
- **Model Manager & Multilingual (Phase 9):** EN/HI/GU/Hinglish `ModelCatalogue` (fail-closed `CHECKSUM_PENDING`), `DeviceCapabilityMatcher`, Zip-Slip safe `SafeArchiveExtractor`, atomic `ModelInstallPipeline` (`>= 2.2x` headroom), flavor-isolated `ModelPackTransport`, `ModelManagerScreen`, `LanguagesScreen`.
- **Optional Local LLM (Phase 10):** Disabled-by-default `LocalLlmCoordinator`, `NoOpLocalLlmPostProcessor`, sanitized `LocalLlmPromptBuilder`, low-memory/RAM refusal (`>= 1,536 MB` free), Devanagari/Gujarati stripping rejection, deterministic fallback (zero `llama.cpp` binaries bundled).
- **Storage, Security & Privacy (Phase 11):** Room `2.8.5` + KSP `2.2.20-2.0.4` entities/DAOs/DB (`NotypeDatabase`), `RetentionPolicy`, DataStore `1.3.0` (`NotypePreferencesStore`), Android Keystore AES-256-GCM helper (`KeystoreCrypto`), `ContentRedactor`, `PipelineHistoryRetry`, `HistoryAndSearchScreen`, `SettingsScreen`, `PrivacyScreen` (Delete All / Reset).
- **Testing & Optimization (Phase 12):** Room `exportSchema = true` with CI artifact upload, expanded synthetic JVM tests across audio/text/database/app flavors, `docs/testing/` strategy, benchmark corpus plan, Room migration plan, and opt-in emulator plan.
- **CI & Release Preparation (Phase 13):** Per-ABI split APKs (`arm64-v8a`, `x86_64`) + universal APKs, GitHub Actions `@v4` → `@v5` (Node 24 compatibility), committed-keystore check, runtime dependency graph export & copyleft/cloud/telemetry audit, release checklist & signing guide.

### Known Limitations (Honest Alpha Disclosure)
- Downloadable model packs in `ModelCatalogue` remain `CHECKSUM_PENDING` (no unverified downloads permitted).
- Live dictation auto-save to Room and Room-backed `VocabularyRepository` swap are not yet wired.
- Release APKs are **unsigned**; R8 minification is disabled pending JNI keep-rule verification.
- Speech accuracy (WER/CER), RTF, latency, and peak RAM are **`UNKNOWN`**.
- Emulator instrumentation, airplane-mode E2E, and physical-phone tests are **`NOT RUN` / `NOT TESTED`**.
