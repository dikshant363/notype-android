# Reproducible Benchmark Corpus Plan — NoType Android

**Policy:** Keep all audio recordings **out of Git**. Never place private voice recordings or real transcripts into the repository. Record only verified measurements; every unmeasured value below is honestly marked **`UNKNOWN`**.

---

## 1. Corpus Licensing & Language Metadata

| Subset ID | Language / Mode | Target Script | Candidate Public Source | License (verify per dataset release) | Status |
|---|---|---|---|---|---|
| `en-clean` | English (`en`) | Latin | LibriSpeech `test-clean` (subset) | `CC-BY-4.0` | **NOT DOWNLOADED** |
| `hi-clean` | Hindi (`hi`) | Devanagari | AI4Bharat Shrutilipi / IndicVoices / FLEURS `hi_in` | Verify dataset-specific license (`CC-BY-4.0` / research terms) before redistribution | **NOT DOWNLOADED** |
| `gu-clean` | Gujarati (`gu`) | Gujarati | AI4Bharat IndicVoices / FLEURS `gu_in` | Verify dataset-specific license before redistribution | **NOT DOWNLOADED** |
| `hi-en-mixed` | Hinglish (`hi-en`) | Mixed (`Devanagari` + `Latin`) | Manually scripted synthetic prompts (open CC0 script) or verified open code-switch corpus | `CC0-1.0` (if synthetic) | **NOT CREATED** |
| `noise-mixed` | EN / HI / GU / `hi-en` + ambient noise | Same as base | Clean subset mixed programmatically with synthetic pink/babble noise at 5, 10, 15 dB SNR | Deterministic seed script | **NOT CREATED** |
| `edge-silence` | Zero / low-level room tone | Empty expected | Programmatically generated 16 kHz mono WAV (0s, 3s, 10s, 60s) | Synthetic | **NOT GENERATED** |
| `edge-commands` | Short commands (1–3 words) | EN / HI / GU / `hi-en` | Synthetic TTS or contributor-consented clips (kept outside Git) | TBD | **NOT CREATED** |
| `edge-long` | Continuous dictation (60–180s) | EN / HI / GU / `hi-en` | Concatenated clean utterances with brief pauses | Same as source subset | **NOT CREATED** |

---

## 2. Fault & Stress Cases

1. **Corrupt model archive / tampered SHA-256:** verify `ModelInstallPipeline` & `ModelFileVerifier` fail closed and clean staging directory.
2. **Zip Slip archive:** verify `SafeArchiveExtractor` rejects `../` and absolute entries before writing bytes.
3. **Speech interruption:** simulate focus loss / mid-stream cancel while recording & transcribing.
4. **Low-memory condition:** test with `DeviceProfile.LOW_MEMORY` (3 GB RAM class) and confirm `LocalLlmCoordinator` refuses LLM load and model matcher warns against oversized packs.

---

## 3. Metrics & Results Table (Unmeasured)

Metrics to capture per `(model_id, device_profile, language_subset)`:
- **WER** (Word Error Rate, lower is better) — primary for English (`en`).
- **CER** (Character Error Rate, lower is better) — primary for Hindi (`hi`), Gujarati (`gu`), and mixed Hinglish (`hi-en`).
- **RTF** (Real-Time Factor = `inference_ms / audio_duration_ms`; `< 1.0` means faster than real time).
- **Cold Load Time** (ms) — model init from local storage.
- **Peak PSS / Native RAM** (MB).
- **APK + Model Disk Footprint** (MB).

| Model ID | Subset | WER | CER | RTF | Cold Load (ms) | Peak RAM (MB) | Measured On |
|---|---|---|---|---|---|---|---|
| `indicconformer-hi-large-int8` | `hi-clean` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `NOT MEASURED` |
| `indicconformer-gu-large-int8` | `gu-clean` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `NOT MEASURED` |
| `dolphin-base-ctc-multi-int8` | `hi-en-mixed` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `NOT MEASURED` |
| `whisper-small-multi-int8` | `en-clean` / `hi-en-mixed` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` | `NOT MEASURED` |

---

## 4. Reproducibility Rules

1. Record exact SHA-256 hash of every dataset archive, model file, and normalization script version alongside results.
2. Never overwrite `UNKNOWN` with estimates copied from upstream papers or desktop CPU runs; label Apple Silicon / x86_64 CI emulator numbers separately from ARM64 Android phone numbers.
3. Preserve Devanagari and Gujarati Unicode normalization (`NFC`) when computing CER/WER so equivalent combining marks are scored fairly.
