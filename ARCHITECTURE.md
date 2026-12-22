# Architecture — NoType Android

**Status:** Approved Phase 2 Architecture Specification (implementation starts in Phase 3)
**Last Updated:** 2026-12-22
**Primary ASR Engine:** `sherpa-onnx` (`Apache-2.0`) with bundled Silero VAD (`MIT`)
**Benchmark Engine Path:** `whisper.cpp` (`MIT`) behind the same `SpeechRecognitionEngine` interface
**Build Environment:** GitHub Actions CI (`ubuntu-latest`) — **zero local Android/SDK tool installation**

---

## 1. Product Principles & Non-Negotiables

1. **Strictly Offline Inference:** Audio capture, VAD, speech recognition, deterministic text cleanup, vocabulary correction, history, and optional local LLM run 100% on-device. Zero cloud ASR, zero cloud LLM, zero API keys, zero analytics, zero telemetry, zero ads.
2. **Native Android Stack:** Kotlin, Jetpack Compose (Material 3), AndroidX Lifecycle/Navigation, Coroutines/Flow, Room, DataStore, Android Keystore, `AudioRecord`, and `InputMethodService`.
3. **Standalone App + System Keyboard:** Both surfaces share the exact same `:core:*` pipeline — zero duplicated ASR or cleanup logic.
4. **Honest Multilingual Support:** First-class language/mode design for **English (`en`)**, **Hindi (`hi`)**, **Gujarati (`gu`)**, and **Hinglish (`hi-en` / Hindi-English code-switching)**, plus other verified supported languages via model packs. Unverified accuracy is never overstated.
5. **Two Build Flavors:**
   - **`standard`:** Includes `:feature:models` HTTP downloader (isolated strictly to that module) for downloading SHA-256-verified model packs.
   - **`offlineOnly`:** Excludes the HTTP downloader and omits `android.permission.INTERNET` from the merged manifest entirely. Models are imported manually via Android Storage Access Framework (SAF) and verified with SHA-256.

---

## 2. Gradle Module Architecture

Keep modules cohesive and avoid excessive micro-modules. Final planned layout:

```text
:app                       (Application shell, DI wiring, Navigation host, flavors: standard / offlineOnly)
 │
 ├── :feature:dictation    (Standalone Dictation, Dashboard, Transcript Edit, Onboarding, Offline Readiness)
 ├── :feature:keyboard     (InputMethodService, foreground-service mic coordinator, IME Compose/View UI, Paste Again)
 ├── :feature:history      (History list, Search, Retry state, Retention controls, Delete All)
 ├── :feature:vocabulary   (Custom terms, case rules, language tags, pronunciation hints, dictionaries, JSON import/export)
 ├── :feature:models       (Catalogue, capability check, SHA-256 verify, atomic install, SAF import; HTTP isolated to standard flavor)
 ├── :feature:settings     (Settings, Languages & Script Modes, Keyboard Setup, Privacy, About & Licenses)
 │
 ├── :core:designsystem    (Material 3 theme, Notype palette, typography w/ Indic fallback, waveform composable)
 ├── :core:audio           (AudioRecord capture, format validation, resampling to 16kHz mono PCM, RMS normalizer, timing guard)
 ├── :core:asr             (SpeechRecognitionEngine interface, sherpa-onnx adapter, Silero VAD wrapper, fallback orchestrator)
 ├── :core:text            (Deterministic cleanup, hallucination/credit filter, vocabulary matcher, EN/HI/GU/Hinglish script rules, optional LocalLlmPostProcessor interface)
 ├── :core:database        (Room database, entities, DAOs, migrations, DataStore preferences)
 ├── :core:security        (Android Keystore helpers, SHA-256 streaming verifier, Zip Slip safe extractor, sensitive-field/backup guards)
 └── :core:common          (Result types, coroutine dispatchers, session trigger/cleanup state machine, LanguageProfile/ScriptMode models, device capability detector)
```

*Planned future optional modules (NOT created until their phase is approved):*
- `:core:asr-whisper` — benchmark-only `whisper.cpp` implementation of `SpeechRecognitionEngine`.
- `:core:llm` — optional Phase 10 `llama.cpp` implementation of `LocalLlmPostProcessor`.

### Dependency Rules
- `:core:common` has zero Android UI/network dependencies.
- `:core:audio`, `:core:asr`, `:core:text`, `:core:database`, `:core:security`, `:feature:dictation`, `:feature:keyboard`, `:feature:history`, `:feature:vocabulary`, `:feature:settings` **MUST NOT** depend on any HTTP/network library.
- Only the `standard` source set of `:feature:models` may depend on an HTTP client for explicitly user-triggered model downloads.

---

## 3. Core Engine Contract (`:core:asr`)

```kotlin
package so.notype.android.core.asr

interface SpeechRecognitionEngine {
    val engineId: String
    val capabilities: EngineCapabilities

    /** Loads and validates verified local model files from disk. Never downloads. */
    suspend fun initialize(config: ModelLoadConfig): Result<Unit>

    /** Non-streaming utterance transcription over 16 kHz mono Float32 PCM in [-1f, 1f]. */
    suspend fun transcribe(
        pcm16kMono: FloatArray,
        options: TranscriptionOptions,
    ): Result<TranscriptionResult>

    /** Optional streaming session when capabilities.supportsStreaming == true. */
    fun startStream(options: TranscriptionOptions): Result<StreamingSession>

    /** Releases native/ONNX resources deterministically. Idempotent. */
    fun release()
}

interface StreamingSession {
    val events: Flow<StreamingTranscriptEvent> // Partial(text), Final(text, segments), Error(failure)
    suspend fun acceptWaveform(pcm16kMono: FloatArray)
    suspend fun finish(): Result<TranscriptionResult>
    suspend fun cancel()
}
```

### Key Value Types
- `EngineCapabilities`: `supportsStreaming`, `supportsAutoLanguageDetect`, `supportsNoSpeechProbability`, `supportedLanguages: Set<String>`, `requiredSampleRateHz: Int`, `supportsVadChunking`.
- `ModelLoadConfig`: `modelId`, `version`, `modelDir: File`, `expectedSha256ByFile: Map<String, String>`, `numThreads: Int`, `languageMode: LanguageMode`.
- `TranscriptionOptions`: `languageMode: LanguageMode`, `scriptMode: ScriptMode`, `preserveExactWording: Boolean`, `vocabularyHints: List<String>`.
- `TranscriptionResult`: `rawText: String`, `detectedLanguage: String?`, `segments: List<TranscriptSegment>`, `durationMs: Long`, `inferenceMs: Long`, `engineId: String`, `modelId: String`.
- **Error Taxonomy (`AsrError`):** `ModelNotInstalled`, `ModelIntegrityFailed`, `UnsupportedAbi`, `InsufficientMemory`, `InvalidAudioFormat`, `EngineNotInitialized`, `Cancelled`, `InferenceFailed`. *(Zero network error variants.)*

### Silero VAD Delivery
- **Default Phase 2 Decision:** Bundle quantized **Silero VAD** (~629 KB ONNX, **MIT License**) inside `:core:asr` assets (exact file, version, and SHA-256 verified before committing in Phase 5; `THIRD_PARTY_NOTICES.md` updated). Provides instant offline silence detection without forcing an extra download. Remains toggleable in settings.

---

## 4. Multilingual & Hinglish Architecture

Upstream NoType macOS commit `2e694bf` forced Latin-only stripping of Devanagari (`TypewriterComposer.swift`). **NoType Android explicitly supersedes that rule.**

### First-Class Language Modes (`LanguageMode`)

| Mode ID | Display Name | Default `ScriptMode` | Primary Candidate Offline Models | Status |
|---|---|---|---|---|
| `en` | English | `LATIN` | `sherpa-onnx` Zipformer EN (streaming INT8) or Whisper EN/multi INT8 | Planned; accuracy/RTF `UNKNOWN` |
| `hi` | Hindi | `DEVANAGARI` (default) | AI4Bharat IndicConformer-Large `hi` INT8 or Dolphin INT8 | Planned; accuracy/RTF `UNKNOWN` |
| `gu` | Gujarati | `GUJARATI` (default) | AI4Bharat IndicConformer-Large `gu` INT8 or Dolphin INT8 | Planned; accuracy/RTF `UNKNOWN` |
| `hi-en` | **Hinglish (Hindi + English)** | `MIXED_AUTO` (default; user may choose `DEVANAGARI` or `LATIN_ROMANIZED` when supported) | Multilingual Whisper (`small`/`base` INT8 via `sherpa-onnx`, benchmarked against `whisper.cpp`) and/or Dolphin multilingual INT8 | **Planned; Hinglish code-switching & romanization quality `UNKNOWN` until benchmarked** |
| `other` | Verified pack languages | Model default | Added only after model license + disk/RAM + accuracy check | Future packs |

### Script Output Policy (`ScriptMode`)
- **`DEVANAGARI`:** Native Hindi script (`नमस्ते`). Default for `hi`.
- **`GUJARATI`:** Native Gujarati script (`નમસ્તે`). Default for `gu`.
- **`LATIN`:** Standard English Latin alphabet. Default for `en`.
- **`MIXED_AUTO`:** Default for **Hinglish (`hi-en`)** — preserves whatever script the multilingual model emits for Hindi vs English without silently destroying native script.
- **`LATIN_ROMANIZED` (Optional, Phase 8+):** User-opted deterministic transliteration/romanization for Hindi/Hinglish/Gujarati *only when explicitly enabled*. Never forced, and always disclosed as lossy/approximate compared to native script.
- **Typography Requirement:** Bundled upstream fonts (`Figtree`, `EB Garamond`, `Special Elite`) do **not** cover Devanagari or Gujarati glyphs. Compose typography MUST configure Android system Indic fallback (or OFL `Noto Sans Devanagari` / `Noto Sans Gujarati` if evaluated in Phase 3) so Indic scripts never render tofu/broken conjuncts.

---

## 5. Audio Capture & Native Keyboard (`:core:audio`, `:feature:keyboard`)

### Pipeline Flow
1. Explicit user tap/hold on visible Standalone Dictation screen **or** visible `InputMethodService` keyboard.
2. Verify `RECORD_AUDIO` permission and active foreground state (Android 14/15/16+ `FOREGROUND_SERVICE_MICROPHONE`).
3. Start `AudioRecord` (prefer 16 kHz mono PCM 16-bit; validate & resample cleanly if hardware requires e.g. 44.1/48 kHz).
4. Compute live RMS → `LiveAudioLevelNormalizer` (port of upstream algorithm) → waveform UI (`WaveformAmplitude`).
5. Optional Silero VAD segmentation / silence trimming.
6. Feed `FloatArray` PCM to `SpeechRecognitionEngine` (streaming partial results where supported; strict sequential streaming → local non-streaming fallback adapted from upstream `RealtimeTranscriptFallback`).
7. Run deterministic `:core:text` cleanup (preserving exact wording when toggled; hallucination filter; custom vocabulary correction; never inventing unspoken words).
8. Deliver transcript:
   - Standalone: display in Dictation / Transcript Editor.
   - Keyboard: validate current `InputConnection` matches session target → `beginBatchEdit()` / `commitText()` / `endBatchEdit()`. If editor changed or closed, retain text in memory for **Paste Again** (no silent drop, no wrong-app paste).
9. Deterministically stop & release `AudioRecord`, stop foreground service, cancel coroutines, and schedule idle ASR model unload on memory pressure.

### Password & Sensitive Fields
- Inspect `EditorInfo.inputType` (`TYPE_TEXT_VARIATION_PASSWORD`, `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`, `TYPE_TEXT_VARIATION_WEB_PASSWORD`, `TYPE_NUMBER_VARIATION_PASSWORD`). Disable recording (or block history/vocabulary persistence) with a clear, plain-language message.
- Respect `EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING` (no automatic history/vocabulary writes).

### Mic Trigger State Machine
- Reuse upstream `DictationShortcutSessionController` semantics in Kotlin: `HoldToTalk`, `TapToToggle`, optional `DoubleTapToLatch` (`300 ms`), and per-trigger cleanup mode snapshot (`ShortcutCleanupPreference` semantics: `Inherit` / `PreserveExactWording` / `Cleanup`).

---

## 6. Offline Model Pack Manifest Schema (`:feature:models`)

Models live in app-internal storage: `context.filesDir/models/<modelId>/<version>/`.

```json
{
  "schemaVersion": 1,
  "modelId": "indicconformer-hi-large-int8",
  "displayName": "Hindi — IndicConformer Large (INT8)",
  "version": "1.0.0",
  "engineType": "sherpa_onnx_ctc",
  "languages": ["hi"],
  "defaultScript": "DEVANAGARI",
  "supportsStreaming": false,
  "supportsCodeSwitching": false,
  "profile": "BALANCED",
  "archiveFormat": "tar.bz2",
  "downloadUrl": "https://example.invalid/replace-in-phase-9",
  "archiveBytes": 0,
  "extractedBytes": 0,
  "estimatedRamMb": null,
  "archiveSha256": "REPLACE_WITH_VERIFIED_64_HEX_CHARS",
  "files": [
    { "relativePath": "model.int8.onnx", "sha256": "REPLACE_WITH_VERIFIED_64_HEX_CHARS", "bytes": 0 },
    { "relativePath": "tokens.txt", "sha256": "REPLACE_WITH_VERIFIED_64_HEX_CHARS", "bytes": 0 }
  ],
  "license": {
    "spdxId": "MIT",
    "name": "MIT License",
    "attribution": "AI4Bharat (IIT Madras)",
    "url": "https://example.invalid/license-url"
  },
  "minAbi": ["arm64-v8a", "x86_64"],
  "benchmarkStatus": "UNKNOWN"
}
```

**Install Safety State Machine:**
`AVAILABLE` → `CHECKING_SPACE` (`>= 2.2x archiveBytes`) → `DOWNLOADING` (`.part`, cancellable) → `VERIFYING_SHA256` → `EXTRACTING_SAFE` (Zip Slip / symlink / size-cap guarded into `.staging/`) → `VERIFYING_FILES` → `ATOMIC_RENAME` → `INSTALLED`.
Any failure or cancellation wipes `.part` / `.staging/` and transitions cleanly to `FAILED` without corrupting any previously installed model.

---

## 7. Data Storage Schema (`:core:database`)

### Room Entities (initial v1 plan; migrations required from v2 onward)
1. **`TranscriptHistoryEntity`:** `id` (UUID String PK), `createdAtEpochMs`, `rawTranscript`, `finalTranscript`, `languageMode`, `scriptMode`, `cleanupMode`, `modelId`, `durationMs`, `engineId`, `status` (`SAVED`, `RAW_FALLBACK`, `FAILED`). *(No raw audio stored by default; no screenshots/window titles.)*
2. **`VocabularyEntryEntity`:** `id`, `dictionaryId`, `spokenVariant` (nullable), `preferredText`, `languageCode` (`en`, `hi`, `gu`, `hi-en`, `*`), `caseSensitive: Boolean`, `pronunciationHint` (nullable), `createdAtEpochMs`.
3. **`DictionaryEntity`:** `id`, `name`, `description`, `isDefault`, `createdAtEpochMs`.
4. **`InstalledModelEntity`:** `modelId` (PK), `version`, `installedAtEpochMs`, `diskBytes`, `manifestSha256`, `verificationStatus`.

### Preferences (`DataStore`)
- Active `LanguageMode`, `ScriptMode`, default `cleanupMode`, `preserveExactWording`, filler-removal toggle, hold/tap trigger behavior, history retention policy (`NONE`, `7_DAYS`, `30_DAYS`, `UNLIMITED`), selected model IDs per language, idle model unload timeout, optional local LLM enabled flag (`false` by default).

### Security & Backup
- `android:allowBackup="false"` and explicit `dataExtractionRules` excluding Room DB, DataStore, and model files.
- Android Keystore (`:core:security`) reserved for encrypting sensitive exports/metadata or optional DB key wrapping if adopted in Phase 11 (never storing API keys — there are none).

---

## 8. Repository Transition Plan (Non-Destructive)

Existing macOS Swift files (`Sources/`, `Tests/`, `Resources/`, `Makefile`, `Info.plist`, `Notype.entitlements`, `website/`) remain **intact in Phase 2–3** as reference material without rewriting Git history or blind deletion:
- Original macOS docs are already archived at `docs/reference/MACOS_README.md`, `docs/reference/MACOS_AGENTS.md`, and `docs/reference/MACOS_CONTRIBUTING.md`.
- Android Gradle project files (`settings.gradle.kts`, `build.gradle.kts`, `gradle/`, `app/`, `core/`, `feature/`) will be added cleanly in Phase 3.
- Original macOS CI workflows remain untouched or clearly isolated until Phase 3 adds Android `ubuntu-latest` workflows (`android-ci.yml`).
- Any later archival move of `Sources/`/`Tests/` into `legacy-macos/` requires explicit user review and approval.
