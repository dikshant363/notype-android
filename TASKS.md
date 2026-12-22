# TASKS — NoType Android

**Repository:** `https://github.com/dikshant363/notype-android`
**Working Branch:** `feature/android-native-offline` (from `main` @ `5d6608f`)
**Build Environment:** GitHub Actions CI (`ubuntu-latest`) — **NO local Android/JDK/SDK/NDK tool installation**
**Status Policy:** Only tasks backed by verified repository evidence may be marked `[x]`. Do not skip phases or mark incomplete work done.

---

## Phase 0 — Repository Audit and Baseline

- **Prerequisites:** Repository URL verified; local Mac workspace checked; strict no-local-install constraint recorded.
- **Dependencies:** None.
- **Acceptance Criteria:** Repo cloned without installing tools; branch `feature/android-native-offline` created; baseline Git state, file inventory, secret scan, cloud-API scan, license audit, discrepancy log, and CI build strategy documented with evidence; zero app code written.

- [x] Locate existing local checkouts (none found under `$HOME` depth 3 or `$HOME/Desktop`).
- [x] Verify GitHub repositories (`dikshant363/notype-android` exists; `dikshant363/notype` does not exist; fork is `1` ahead / `29` behind `nishant-Tiwari24/notype:main`).
- [x] Clone `https://github.com/dikshant363/notype-android.git` into `/Users/dikshantagarwal/Desktop/NOTYPE ANDROID`.
- [x] Create dedicated feature branch `feature/android-native-offline` from `main` (`5d6608f`).
- [x] Audit local macOS environment read-only (no tools installed; record GitHub Actions CI build strategy).
- [x] Run repository inventory (`155` blobs, `74` `Sources/*.swift`, `33` `Tests/*.swift`, `17M` total).
- [x] Run secret pattern scan (`NO SECRET PATTERNS MATCHED`), cloud-API scan (`9` files), offline-engine scan (`NONE FOUND`), and Hindi/Devanagari/Gujarati scan.
- [x] Audit root `LICENSE`, `ThirdPartyNotices.md`, and `Resources/Fonts/` license files (flagged missing OFL 1.1 entries for EB Garamond and Figtree).
- [x] Audit `.gitignore` and existing macOS `.github/workflows/`.
- [x] Produce [docs/reports/PHASE_0_AUDIT_REPORT.md](docs/reports/PHASE_0_AUDIT_REPORT.md) and this `TASKS.md`.
- [x] **Gate:** Phase 0 committed locally (`e894e53`) and approved by user to start Phase 1.

---

## Phase 1 — Reuse Research and Feasibility

- **Prerequisites:** Phase 0 approved.
- **Dependencies:** Phase 0.
- **Acceptance Criteria:** All six research documents created with verified primary-source citations (licenses, ABIs, maintenance status, model availability for English/Hindi/Gujarati); unknown benchmarks marked unknown; primary offline ASR engine recommended with benchmark plan; no app code written.

- [x] `docs/research/REUSE_AUDIT.md` — full reuse matrix of upstream Swift files, algorithms, tests, and UI ideas (plus open-source Android voice keyboard ecosystem).
- [x] `docs/research/ANDROID_FEASIBILITY.md` — native Android architecture, `InputMethodService` + foreground-service mic constraints, 16 KB page size, CI-only build/test feasibility.
- [x] `docs/research/ASR_COMPARISON.md` — `sherpa-onnx` vs `whisper.cpp` vs `Vosk` (plus optional `llama.cpp` evaluation), English/Hindi/Gujarati/code-switching, licensing, ABIs, quantization, RAM, benchmark plan.
- [x] `docs/research/MODEL_LICENSING.md` — verified license obligations for candidate ASR, VAD, and optional LLM models + bundled fonts.
- [x] `docs/research/DEVICE_COMPATIBILITY.md` — ARM64 / ARM32 / x86_64 ABI strategy, minSdk rationale, 16 KB page-size alignment, low/balanced/high memory profiles.
- [x] `docs/research/PRIVACY_THREAT_MODEL.md` — offline boundaries, network isolation for model downloads, data-at-rest threats, IME security, clipboard/password-field rules.
- [x] `docs/reports/PHASE_1_RESEARCH_REPORT.md`.
- [x] **Gate:** Phase 1 committed locally (`bcb8fee`) and approved by user (with Hinglish included, `sherpa-onnx` primary, `offlineOnly` flavor, native Devanagari/Gujarati default).

---

## Phase 2 — Requirements and Architecture

- **Prerequisites:** Phase 1 approved.
- **Dependencies:** Phase 1.
- **Acceptance Criteria:** Module graph, `SpeechRecognitionEngine` contract, data schemas, Hindi/Gujarati/Hinglish script policy, repository restructuring plan (preserving Swift source as reference without blind deletion), `AGENTS.md` (Android), `ARCHITECTURE.md`, `CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md`, `THIRD_PARTY_NOTICES.md`, and misleading macOS `README.md` correction approved.

- [x] Define final Gradle module layout (`:app`, `:core:*`, `:feature:*`) and `standard` / `offlineOnly` flavors in [ARCHITECTURE.md](ARCHITECTURE.md).
- [x] Define `SpeechRecognitionEngine` API contract, Silero VAD bundling decision, & offline model manifest schema.
- [x] Define English / Hindi / Gujarati / **Hinglish (`hi-en`)** script & transliteration policy (superseding upstream `2e694bf` restriction).
- [x] Archive original macOS `README.md`, `AGENTS.md`, `CONTRIBUTING.md` into `docs/reference/`.
- [x] Produce [ARCHITECTURE.md](ARCHITECTURE.md), [SECURITY.md](SECURITY.md), [PRIVACY.md](PRIVACY.md), [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), updated Android [AGENTS.md](AGENTS.md), [CONTRIBUTING.md](CONTRIBUTING.md), and honest [README.md](README.md).
- [x] Produce [docs/reports/PHASE_2_ARCHITECTURE_REPORT.md](docs/reports/PHASE_2_ARCHITECTURE_REPORT.md).
- [x] **Gate:** Phase 2 committed locally (`e47368a`) and approved by user to start Phase 3 and push `feature/android-native-offline` for GitHub Actions CI.

---

## Phase 3 — Android Project Configuration and Design System

- **Prerequisites:** Phase 2 approved.
- **Dependencies:** Phase 2.
- **Acceptance Criteria:** Reproducible Gradle Kotlin DSL project with version catalog, Android `.gitignore`, GitHub Actions CI workflow (`ubuntu-latest`) building Debug & unsigned Release APKs (`standard` + `offlineOnly`), running unit tests/lint, verifying `offlineOnly` omits `INTERNET`, `:core:common`, `:core:designsystem` (Material 3, light/dark, dynamic type, Indic system fallback).

- [x] Update `.gitignore` for Android/Gradle/APK/keystore/model caches (with `/models/` anchored so `:feature:models` is tracked).
- [x] Scaffold `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, and all 14 modules (`standard` and `offlineOnly` flavors).
- [x] Configure `.github/workflows/android-ci.yml` (`ubuntu-latest`, JDK 17, Gradle 8.13) for unit tests, Android Lint, 4-variant APK builds, `offlineOnly` zero-`INTERNET` manifest check, `allowBackup="false"` check, HTTP dependency isolation check, and artifact upload.
- [x] Implement `:core:common` (`LanguageMode` incl. `hi-en` Hinglish, `ScriptMode`, `CleanupMode`, `DeviceProfile`, `AppResult`) + unit tests.
- [x] Implement `:core:designsystem` (`NotypeColors`, `NotypeTheme`, `NotypeSectionCard`, `NotypeStatusBadge`) and `:app` honest Foundation screen.
- [x] Update [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) with Phase 3 dependencies.
- [x] Verify green GitHub Actions CI run (`51091561136` on `c3e81ad`, `4m 53s` — unit tests, lint, 4 APKs, and all 3 security audits PASS).
- [x] Produce [docs/reports/PHASE_3_REPORT.md](docs/reports/PHASE_3_REPORT.md).
- [x] **Gate:** Phase 3 report committed (`ac851b4`) and approved by user to proceed to Phase 4 and push for CI verification.

---

## Phase 4 — Audio Subsystem (`:core:audio`)

- [x] Permission check, `AudioRecord` capture (`AndroidAudioRecordSource`), sample-rate fallback (`16k`/`48k`/`44.1k`), format validation, PCM16→Float32 & linear resampling (`PcmAudioProcessor`), max-duration cap.
- [x] Optional VAD integration boundary (`VoiceActivityDetector` interface).
- [x] Live waveform normalization (`LiveAudioLevelNormalizer`), bar-height math (`WaveformAmplitude`), and generation-guarded capture timing (`RecordingCaptureTiming`).
- [x] Deterministic `stop()`/`release()` cleanup & JVM unit tests with synthetic PCM fixtures.
- [x] Verify green GitHub Actions CI run (`51093388894` on `f5364a9`, `4m 45s` — `:core:audio:testDebugUnitTest`, lint, 4 APKs, and security audits PASS).
- [x] Produce [docs/reports/PHASE_4_REPORT.md](docs/reports/PHASE_4_REPORT.md).
- [x] **Gate:** Phase 4 report committed (`db672fb`) and approved by user to proceed to Phase 5 and push for CI verification.

---

## Phase 5 — Offline Speech Engine (`:core:asr`)

- [x] `SpeechRecognitionEngine` interface, `ModelKind`, `EngineCapabilities`, `StreamingSession`, and zero-network `AsrError` taxonomy.
- [x] `SherpaOnnxSpeechEngine` adapter against verified `sherpa-onnx` `v2.0.4` (`Apache-2.0`, SHA-256 verified in CI, kept out of Git). Supports Whisper ONNX (incl. Hinglish auto-detect), AI4Bharat IndicConformer/NeMo CTC, and DataoceanAI Dolphin CTC.
- [x] `SileroVadAdapter` wrapper implementing `:core:audio`'s `VoiceActivityDetector` interface.
- [x] `ModelFileVerifier` (SHA-256 + path-traversal checks), `HallucinationFilter`, and `StreamingWithLocalFallback` (cancellation never falls back).
- [x] Synthetic JVM unit tests (`HallucinationFilterTest`, `StreamingWithLocalFallbackTest`, `ModelFileVerifierTest`).
- [x] Automated **16 KB ELF page-size alignment check** in CI — **20/20 64-bit `.so` files PASS (`p_align=16384`)**.
- [x] Verify green GitHub Actions CI run (`51095477874` on `2d94b04`, `3m 39s`).
- [x] Produce [docs/reports/PHASE_5_REPORT.md](docs/reports/PHASE_5_REPORT.md).
- [x] **Gate:** Phase 5 report committed (`d4f4559`) and approved by user to proceed to Phase 6 and push for CI verification.

---

## Phase 6 — Standalone Dictation Experience (`:feature:dictation`, `:app`)

- [x] Compose screens: `Onboarding`, `Offline Readiness`, `Dashboard`, `Dictation`, `Transcript Editor`, `About & Licenses` (honest offline statuses, Devanagari/Gujarati/Hinglish system fallback, zero fake transcripts).
- [x] `DictationSessionController` wired to `AudioCaptureSource` + `SpeechRecognitionEngine`, Navigation Compose host, `MainActivity` wiring with explicit permission launcher & explicit clipboard copy.
- [x] Accessible `WaveformIndicator`, `heading()`/`liveRegion` semantics, dynamic type, light/dark Material 3 theme.
- [x] JVM unit tests (`DictationSessionControllerTest` — 6 tests with explicit test-only fakes).
- [x] Verify green GitHub Actions CI run (`51097063246` on `8df6c9a`, `3m 10s` — tests, lint, 4 APKs, security audits, 20/20 16 KB ELF PASS).
- [x] Produce [docs/reports/PHASE_6_REPORT.md](docs/reports/PHASE_6_REPORT.md).
- [x] **Gate:** Phase 6 report committed (`ae13f38`) and approved by user to proceed to Phase 7 and push for CI verification.

---

## Phase 7 — Native Keyboard (`:feature:keyboard`)

- [x] Android `InputMethodService` (`NotypeInputMethodService`) with `FOREGROUND_SERVICE_MICROPHONE`, `BIND_INPUT_METHOD`, hold-to-talk / tap-to-toggle, language cycling (`EN`/`HI`/`GU`/`Hinglish`), Exact/Clean mode toggle, Cancel, Paste Again, Backspace, and Keyboard Switcher.
- [x] `KeyboardTriggerController` (incl. double-tap-to-latch) & `TriggerCleanupPreference` snapshot (ported from upstream MIT logic).
- [x] Safe `InputConnection` handling (`SafeTranscriptInserter` + editor session check) & `EditorInputPolicy` (password/PIN/OTP & `IME_FLAG_NO_PERSONALIZED_LEARNING` guards).
- [x] Compliant foreground-service microphone notification strictly while recording from visible IME; stops on `onFinishInputView`/`onDestroy`.
- [x] `KeyboardSetupScreen` wired into Dashboard + 4 JVM unit test suites + CI IME manifest verification.
- [x] Verify green GitHub Actions CI run (`51098631201` on `53fd101`, `3m 3s`).
- [x] Produce [docs/reports/PHASE_7_REPORT.md](docs/reports/PHASE_7_REPORT.md).
- [x] **Gate:** Phase 7 report committed (`1962b80`) and approved by user to proceed to Phase 8 and push for CI verification.

---

## Phase 8 — Text Processing and Vocabulary (`:core:text`, `:feature:vocabulary`)

- [x] Deterministic cleanup (`DeterministicTextProcessor`): exact-wording verbatim mode, whitespace/punctuation normalization (incl. Devanagari danda `।`), conservative hesitation-only filler removal, EN/HI/GU/Hinglish script preservation.
- [x] Safe custom vocabulary (`VocabularyMatcher` — never invents unspoken terms; `hi-en` matches `hi`/`en`/`hi-en`/`*`; Unicode boundaries; case-sensitivity toggle).
- [x] `TranscriptOutputSanitizer` (ported from upstream MIT logic) & optional `LocalLlmPostProcessor` boundary for Phase 10.
- [x] `VocabularyRepository` (in-memory until Phase 11 Room migration), zero-dependency bounded JSON `VocabularyCodec` (`256 KB` / `2,000` entries), and `VocabularyScreen` wired into Dashboard.
- [x] JVM unit tests (`DeterministicTextProcessorTest`, `TranscriptOutputSanitizerTest`, `VocabularyCodecAndRepositoryTest`).
- [x] Verify green GitHub Actions CI run (`51100731438` on `f4e5b13`, `3m 3s`).
- [x] Produce [docs/reports/PHASE_8_REPORT.md](docs/reports/PHASE_8_REPORT.md).
- [x] **Gate:** Phase 8 report committed (`570816a`) and approved by user to proceed to Phase 9 and push for CI verification.

---

## Phase 9 — Model Manager and Multilingual Support (`:feature:models`)

- [x] Curated EN / HI / GU / Hinglish `ModelCatalogue` (verified licenses, honest `UNKNOWN` benchmarks, fail-closed `CHECKSUM_PENDING` until hashes are pinned) & `DeviceCapabilityMatcher`.
- [x] Zip-Slip & size-bounded `SafeArchiveExtractor`, `ModelInstallPipeline` (`>= 2.2x` storage headroom, SHA-256 verification before/after extract, atomic promote/rollback, disk-only installed check, removal).
- [x] Flavor-isolated `ModelPackTransport` (`standard` stdlib HTTPS-only vs `offlineOnly` zero networking) + CI source audit blocking network APIs outside `standard` `:feature:models`.
- [x] `ModelManagerScreen` & `LanguagesScreen` wired into Dashboard.
- [x] JVM unit tests (`SafeArchiveExtractorTest`, `ModelInstallPipelineTest`, `ModelCatalogueAndMatcherTest`).
- [x] Verify green GitHub Actions CI run (`51103247410` on `cf6a1f3`, `2m 4s`).
- [x] Produce [docs/reports/PHASE_9_REPORT.md](docs/reports/PHASE_9_REPORT.md).
- [x] **Gate:** Phase 9 report committed (`2834b4b`) and approved by user to proceed to Phase 10 and push for CI verification.

---

## Phase 10 — Optional Local LLM

- [x] Feasibility-gated `LocalLlmCoordinator` & `NoOpLocalLlmPostProcessor` (disabled by default, refuses `LOW_MEMORY` & `< 1,536 MB` free RAM, zero `llama.cpp` binary bloat until justified).
- [x] Sanitized offline `LocalLlmPromptBuilder` preserving Devanagari, Gujarati, English, and Hinglish scripts.
- [x] Safety guards: prompt-echo, executed-instruction, untrusted `EMPTY` reply, and silent Devanagari/Gujarati stripping rejection → deterministic fallback to `DeterministicTextProcessor`.
- [x] JVM unit tests (`LocalLlmCoordinatorTest`).
- [x] Verify green GitHub Actions CI run (`51104392766` on `29ef24f`, `3m 56s`).
- [x] Produce [docs/reports/PHASE_10_REPORT.md](docs/reports/PHASE_10_REPORT.md).
- [x] **Gate:** Phase 10 report committed (`f15f16b`) and approved by user to proceed to Phase 11 and push for CI verification.

---

## Phase 11 — Storage, Security, and Privacy (`:core:database`, `:core:security`, `:feature:history`, `:feature:settings`)

- [x] Room `2.8.5` + KSP `2.2.20-2.0.4` entities/DAOs/singleton (`TranscriptHistoryEntity`, `DictionaryEntity`, `VocabularyEntryEntity`, `InstalledModelEntity`, `MIGRATIONS` hook, `RetentionPolicy`), DataStore Preferences `1.3.0` (`NotypePreferencesStore`), and `THIRD_PARTY_NOTICES.md` updates.
- [x] Android Keystore AES-256-GCM helper (`KeystoreCrypto`) and structural `ContentRedactor`.
- [x] `PipelineHistoryRetry` safety rule (ported from upstream MIT), `HistoryAndSearchScreen`, `SettingsScreen`, and `PrivacyScreen` (Delete All History, Delete All Vocabulary, Reset All App Data) wired into navigation and `MainActivity`.
- [x] Zero transcript/audio logging audit, `offlineOnly` zero-`INTERNET`, `allowBackup="false"`, and HTTP/network isolation audits PASS in CI.
- [x] JVM unit tests (`ContentRedactorTest`, `RetentionPolicyTest`, `PipelineHistoryRetryTest`) wired into CI.
- [x] Verify green GitHub Actions CI run (`51106991163` on `b4392f3`, `5m 37s` — all tests, lint, 4 APKs, security audits, and **24/24 16 KB ELF `.so` checks** PASS).
- [x] Produce [docs/reports/PHASE_11_REPORT.md](docs/reports/PHASE_11_REPORT.md).
- [x] **Gate:** Phase 11 report committed and approved by user to proceed to Phase 12 and push for CI verification. (Note: live dictation auto-save to Room, Room-backed `VocabularyRepository` swap, and runtime migration tests remain tracked as follow-up items.)

---

## Phase 12 — Testing and Optimization (`docs/testing/`)

- [x] Expanded JVM unit tests with synthetic fixtures (`DatabaseSchemaContractTest`, `PcmEdgeCaseTest`, `MultilingualEdgeCaseTest`, `BuildFlavorOfflineContractTest`).
- [x] Enabled Room `exportSchema = true` with KSP `room.schemaLocation` and CI upload of `core/database/schemas/**` and `app/build/reports/tests/**`.
- [x] Created [docs/testing/TEST_STRATEGY.md](docs/testing/TEST_STRATEGY.md), [docs/testing/BENCHMARK_CORPUS.md](docs/testing/BENCHMARK_CORPUS.md) (unmeasured values honestly marked `UNKNOWN`), [docs/testing/EMULATOR_VERIFICATION_PLAN.md](docs/testing/EMULATOR_VERIFICATION_PLAN.md) (emulator-only scope), and [docs/testing/ROOM_MIGRATION_PLAN.md](docs/testing/ROOM_MIGRATION_PLAN.md).
- [x] Verify green GitHub Actions CI run (`51108877242` on `336d12d`, `3m 4s` — all unit tests, lint, 4 APKs, security audits, 24/24 16 KB ELF `.so` checks, 104 report/schema files uploaded PASS).
- [x] Produce [docs/reports/PHASE_12_REPORT.md](docs/reports/PHASE_12_REPORT.md).
- [x] **Gate:** Phase 12 report committed and approved by user to proceed to Phase 13 and push for CI verification. (Note: emulator instrumentation, Room runtime migration tests, and real ASR WER/CER/RTF/RAM benchmarks remain `NOT RUN` / `UNKNOWN` by design.)

---

## Phase 13 — CI and Release Preparation (`docs/release/`)

- [x] Enabled per-ABI split APKs (`arm64-v8a` `45M` unsigned release, `x86_64` `49M`, `universal` `151M`) in [app/build.gradle.kts](app/build.gradle.kts).
- [x] Upgraded GitHub Actions `@v4` → `@v5` (4/5 actions clean on Node 24; `upload-artifact@v5` noted for future bump).
- [x] Added CI committed-keystore check, runtime dependency graph export (`dependencies-standard.txt`, `dependencies-offlineOnly.txt`), and copyleft/non-OSI/cloud/telemetry audit.
- [x] Refreshed [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and created [docs/release/RELEASE_CHECKLIST.md](docs/release/RELEASE_CHECKLIST.md), [docs/release/CHANGELOG.md](docs/release/CHANGELOG.md), and [docs/release/SIGNING_AND_DISTRIBUTION.md](docs/release/SIGNING_AND_DISTRIBUTION.md).
- [x] Verify green GitHub Actions CI run (`51110238832` on `9b6ddef`, `3m 10s` — all unit tests, lint, 12 APKs, security/keystore/dependency audits, **48/48 16 KB ELF `.so` checks**, and 105 report/schema/dependency files uploaded PASS).
- [x] Produce [docs/reports/PHASE_13_REPORT.md](docs/reports/PHASE_13_REPORT.md).
- [x] No Play Store deploy, GitHub Release publish, tag, signing key commit, or merge to `main` performed.
- [x] **Final Gate:** Phase 13 report committed; user explicitly authorized follow-up optimizations (trim universal APK, bump `upload-artifact`, wire Room vocabulary & history auto-save), opening a draft PR (without merging), and publishing an honest `v0.1.0-alpha.1` GitHub pre-release with APK artifacts.
