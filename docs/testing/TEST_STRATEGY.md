# Test Strategy — NoType Android

**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline`
**CI Runner:** GitHub Actions `ubuntu-latest` (no local Mac Android SDK/JDK/emulator installation)

---

## 1. Verification Status Matrix (Honest Snapshot)

| Test Layer | Status | Evidence / Notes |
|---|---|---|
| JVM unit tests (all 14 modules incl. `:app` both flavors) | **PASS** (CI) | Synthetic fixtures only; run via `.github/workflows/android-ci.yml` |
| Android Lint (`lintStandardDebug`, `lintOfflineOnlyDebug`) | **PASS** (CI) | Run every push to `feature/**` and `main` |
| 4-variant APK assembly (`standard`/`offlineOnly` × `debug`/`release`) | **PASS** (CI) | Release APKs are currently unsigned |
| `offlineOnly` zero-`INTERNET` manifest audit | **PASS** (CI) | Verified on merged manifests |
| `android:allowBackup="false"` manifest audit | **PASS** (CI) | Verified on merged manifests |
| IME `foregroundServiceType="microphone"` & `BIND_INPUT_METHOD` | **PASS** (CI) | Verified on merged manifests |
| HTTP dependency & source network-API isolation | **PASS** (CI) | Blocked outside `standard` `:feature:models` |
| `sherpa-onnx-2.0.4.aar` SHA-256 verification | **PASS** (CI) | Verified before build |
| 16 KB ELF page-size alignment (all 64-bit `.so` files) | **PASS** (CI) | 24/24 `.so` libraries pass `PT_LOAD min p_align=16384` |
| Room schema JSON export (`exportSchema = true`) | **ENABLED** (Phase 12) | Uploaded via CI artifact `core/database/schemas/**` |
| Room runtime migration tests (`MigrationTestHelper`) | **NOT RUN** | Requires Android runtime / emulator (see [ROOM_MIGRATION_PLAN.md](ROOM_MIGRATION_PLAN.md)) |
| Compose UI & IME instrumentation tests | **NOT RUN** | Planned via headless CI emulator (see [EMULATOR_VERIFICATION_PLAN.md](EMULATOR_VERIFICATION_PLAN.md)) |
| Live offline ASR inference & airplane-mode E2E | **NOT TESTED** | Requires pinned model pack SHA-256s + emulator/device runtime |
| Physical Android phone verification | **NOT TESTED** | Explicitly out of scope for agent execution |
| Speech accuracy (WER/CER), RTF, latency, peak RAM | **UNKNOWN** | Unmeasured — see [BENCHMARK_CORPUS.md](BENCHMARK_CORPUS.md) |

---

## 2. Unit Test Coverage Inventory

All unit tests use **synthetic text and audio fixtures** — zero private recordings, zero real transcripts, zero network calls.

- `:core:common` — `LanguageModeTest` (native Devanagari/Gujarati defaults, Hinglish `hi-en` code-switching, case/whitespace parsing).
- `:core:audio` — `PcmAudioProcessorTest`, `PcmEdgeCaseTest` (60s synthetic PCM stability, silence RMS=0, 16k identity resampling, stereo/mono/empty), `LiveAudioLevelNormalizerTest`, `RecordingCaptureTimingTest`, `WaveformAmplitudeTest`.
- `:core:asr` — `HallucinationFilterTest`, `ModelFileVerifierTest` (SHA-256 tamper, missing file, path traversal, Whisper Hinglish auto-detect), `StreamingWithLocalFallbackTest`.
- `:core:text` — `DeterministicTextProcessorTest`, `MultilingualEdgeCaseTest` (filler-only safety, substring non-corruption, long EN/HI/GU/Hinglish paragraph), `TranscriptOutputSanitizerTest`, `LocalLlmCoordinatorTest`.
- `:core:security` — `ContentRedactorTest` (zero leakage across EN, Devanagari, Gujarati, Hinglish).
- `:core:database` — `RetentionPolicyTest`, `DatabaseSchemaContractTest` (privacy field prohibition, initial version & migration invariants, safe preference defaults).
- `:feature:dictation` — `DictationSessionControllerTest` (explicit test-only fakes).
- `:feature:keyboard` — `EditorInputPolicyTest`, `KeyboardTriggerControllerTest`, `SafeTranscriptInserterTest`, `TriggerCleanupPreferenceTest`.
- `:feature:history` — `PipelineHistoryRetryTest`.
- `:feature:vocabulary` — `VocabularyCodecAndRepositoryTest`.
- `:feature:models` — `ModelCatalogueAndMatcherTest`, `ModelInstallPipelineTest`, `SafeArchiveExtractorTest` (Zip Slip, size caps, atomic install/rollback).
- `:app` — `BuildFlavorOfflineContractTest` (runs on both `standard` and `offlineOnly` flavors).

---

## 3. Scenario Coverage Matrix

| Scenario | Automated Unit Check | Runtime / E2E Status |
|---|---|---|
| English (`en`) cleanup & vocab | Covered (`DeterministicTextProcessorTest`) | **NOT TESTED** (model) |
| Hindi (`hi`, Devanagari) preservation | Covered (`DeterministicTextProcessorTest`, `LocalLlmCoordinatorTest`) | **NOT TESTED** (model) |
| Gujarati (`gu`, Gujarati) preservation | Covered (`DeterministicTextProcessorTest`, `LocalLlmCoordinatorTest`) | **NOT TESTED** (model) |
| Hinglish (`hi-en`) mixed code-switching | Covered (`LanguageModeTest`, `ModelFileVerifierTest`, `MultilingualEdgeCaseTest`) | **NOT TESTED** (model) |
| Silence (zero energy) | Covered (`PcmEdgeCaseTest`) | **NOT TESTED** (VAD + ASR) |
| Noisy input (SNR 0–10 dB) | **NOT TESTED** | Planned in `BENCHMARK_CORPUS.md` |
| Short commands (1–3 words) | **NOT TESTED** | Planned in `BENCHMARK_CORPUS.md` |
| Long dictation (60s+) | Synthetic PCM RMS covered (`PcmEdgeCaseTest`) | **NOT TESTED** (memory/thermal) |
| Speech interruptions / cancellation | Covered (`StreamingWithLocalFallbackTest`, `RecordingCaptureTimingTest`) | **NOT TESTED** (AudioFocus/call) |
| Corrupt / tampered / path-traversal model | Covered (`ModelFileVerifierTest`, `SafeArchiveExtractorTest`, `ModelInstallPipelineTest`) | **NOT TESTED** (disk full on device) |
| Low-memory phone refusal (`LocalLlm` & models) | Covered (`LocalLlmCoordinatorTest`, `ModelCatalogueAndMatcherTest`) | **NOT TESTED** (OS LMK) |
| Password / PIN / OTP / incognito IME guard | Covered (`EditorInputPolicyTest`) | **NOT TESTED** (real apps) |
| Airplane mode offline operation | Manifest + source audit **PASS** | **NOT TESTED** (runtime) |
