# Offline ASR & Local LLM Comparison — NoType Android

**Phase:** 1 — Reuse Research and Feasibility
**Date:** 2026-12-22
**Honesty Policy:** No benchmark numbers are fabricated. All unmeasured latency, RTF (real-time factor), WER/CER, peak RAM, and battery figures are explicitly marked **`UNKNOWN`** pending the reproducible benchmark plan in Section 6.

---

## 1. Offline ASR Engine Comparison Matrix

| Criterion | A. `sherpa-onnx` (`k2-fsa/sherpa-onnx`) | B. `whisper.cpp` (`ggml-org/whisper.cpp`) | C. `Vosk` (`alphacep/vosk-android`) |
|---|---|---|---|
| **Strict offline operation** | Yes (ONNX Runtime local) | Yes (GGML local C/C++) | Yes (Kaldi local) |
| **License (code)** | **Apache-2.0** | **MIT** | **Apache-2.0** |
| **Maintenance status (2025–2026)** | Very active (`v2.x` releases in 2026; frequent model additions) | Very active (under `ggml-org`) | Moderate (`vosk-android:0.3.75` Dec 2025; slower model updates) |
| **Android / Kotlin integration** | First-class Kotlin/Java API, Android samples, JitPack/prebuilt `.aar` & `.tar.bz2` | Official CMake/NDK Android sample; requires maintaining custom Kotlin+JNI wrapper | Prebuilt Maven AAR (`com.alphacephei:vosk-android:0.3.75@aar`) + transitive JNA dependency |
| **Supported ABIs** | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` | `arm64-v8a`, `armeabi-v7a`, `x86_64` (via CMake/NDK) | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` (verify per AAR) |
| **16 KB page-size support** | Yes — merged via PR #2520 (`v1.12.10+` / `v2.x`); verify exact AAR `.so` alignment in CI | Yes — build with NDK r28+ or `-Wl,-z,max-page-size=16384` | Yes in `0.3.75` **only if** transitive `net.java.dev.jna:jna` is forced to `>= 5.16.0` (e.g., `5.18.1`) |
| **Streaming ASR support** | **Yes** (Zipformer, Paraformer, etc.) | **No native streaming** (sliding-window chunking risks CPU spikes / ANRs / repeated tokens) | **Yes** (native streaming recognizer) |
| **Non-streaming / utterance ASR** | **Yes** (Whisper ONNX, IndicConformer CTC, Dolphin CTC, NeMo) | **Yes** (core strength) | Yes (utterance finalization) |
| **Built-in VAD** | **Yes** (Silero VAD integrated) | Optional / separate integration | Basic endpointing |
| **Quantization** | INT8 ONNX (`model.int8.onnx`) | GGML (`q4_0`, `q4_1`, `q5_0`, `q5_1`, `q8_0`, `f16`) | Kaldi quantized/small mobile graphs |
| **English model availability** | Strong (streaming Zipformer, Paraformer, Whisper EN/multi) | Strong (`tiny.en`, `base.en`, `small.en`, multilingual) | Good (`vosk-model-small-en-us` / large) |
| **Hindi (`hi`) model availability** | **Strong:** AI4Bharat **IndicConformer** Large INT8 (`~132–190 MB`), Dolphin Base/Small INT8, Whisper multilingual ONNX | Multilingual Whisper (`tiny`–`medium`; `tiny`/`base` weaker on Indic scripts; `small`/`medium` preferred) | `vosk-model-small-hi-0.22` (`~42 MB`), `vosk-model-hi-0.22` (`~1.5 GB`) |
| **Gujarati (`gu`) model availability** | **Strongest candidate:** AI4Bharat **IndicConformer** Large INT8 (`~132–190 MB`), Dolphin Base/Small INT8 (`~100–239 MB` multi), Whisper multilingual ONNX | Multilingual Whisper (`tiny`–`medium`; `.en` models cannot transcribe GU) | **Heavy for mobile:** `vosk-model-gu-0.42` (`~700 MB`); no small mobile GU model listed |
| **Code-switching (Hinglish / Gujlish)** | `UNKNOWN` (Whisper multilingual / Dolphin likely stronger than monolingual IndicConformer CTC — must benchmark) | `UNKNOWN` (Whisper handles mixed English-Indic phrases qualitatively better in literature, often writing English in Devanagari — must benchmark) | `UNKNOWN` (monolingual Kaldi graphs typically struggle with code-switching — must benchmark) |
| **Model disk sizes** | IndicConformer-Large INT8: ~132–190 MB/lang; IndicConformer-600M masked INT8: ~659 MB/lang; Dolphin-Base INT8: ~100–120 MB; Dolphin-Small INT8: ~239 MB (FP32 ~783 MB); Whisper ONNX INT8: `UNKNOWN` (exact archive bytes to verify at download manifest creation) | Multilingual GGML: `tiny` ~31–75 MiB (`q5_1`/F16, `q8_0` ~42 MiB); `base` ~57–142 MiB (`q8_0` ~78 MiB); `small` ~181–466 MiB (`q8_0` ~252 MiB); `medium` ~514 MiB–1.5 GiB (`q8_0` ~785 MiB) | HI small: ~42 MB; HI big: ~1.5 GB; GU: ~700 MB |
| **Peak runtime RAM** | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` |
| **Recognition latency / RTF (ARM64)** | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` |
| **WER / CER (EN / HI / GU / mixed)** | `UNKNOWN` | `UNKNOWN` | `UNKNOWN` |

*(Source note: Model sizes above come from official Hugging Face / `k2-fsa` / `alphacephei` documentation retrieved in Phase 1 research; exact SHA-256 checksums and exact byte lengths will be recorded before inclusion in the Phase 9 model catalogue.)*

---

## 2. Primary Engine Selection

### Decision: **`sherpa-onnx` as Primary Engine** (behind `SpeechRecognitionEngine`)

**Why `sherpa-onnx`:**
1. **Single runtime, multiple model families:** Supports streaming Zipformer for English, utterance-level AI4Bharat IndicConformer for native Hindi/Gujarati, multilingual DataoceanAI Dolphin, Whisper ONNX, and Silero VAD — all inside one Kotlin/JNI integration.
2. **Best Gujarati + Hindi offline footprint:** Unlike Vosk (~700 MB Gujarati model), `sherpa-onnx` can run ~132–190 MB INT8 IndicConformer Large models per language or ~100–120 MB Dolphin Base INT8 multilingual.
3. **Permissive Apache-2.0 license** and active Android maintenance (`v2.x`, 16 KB page alignment merged).
4. **Native streaming support** for real-time partial transcripts where models support it, plus chunk/VAD-segmented non-streaming mode.
5. **Avoids maintaining a second custom C++/JNI runtime** during early phases (zero local NDK setup needed if consuming prebuilt 16 KB-aligned AARs in CI).

### Secondary / Benchmark Path: **`whisper.cpp`**
- Kept behind the exact same `SpeechRecognitionEngine` interface contract so a `:core:asr-whisper` benchmark module can be added later without modifying UI, audio, keyboard, or text layers.
- Particularly relevant if benchmarking shows quantized `whisper-small` (`q5_1`/`q8_0`) outperforms `sherpa-onnx` IndicConformer/Dolphin on Hinglish/Gujlish code-switching.

### Why NOT `Vosk` as Primary
- No small mobile Gujarati model (~700 MB `vosk-model-gu-0.42`).
- Requires pinning/forcing transitive JNA (`5.18.1`) solely for 16 KB page-size safety.
- Older Kaldi decoding pipeline is weaker for modern multilingual/code-switched dictation than Conformer/Whisper architectures.

---

## 3. Optional Local LLM Evaluation (`llama.cpp` — Phase 10)

| Aspect | Verified Finding |
|---|---|
| Engine | `ggml-org/llama.cpp` (**MIT License**), official `examples/llama.android` Kotlin/JNI + Flow reference, 16 KB page size via NDK r28+ / `-Wl,-z,max-page-size=16384`. |
| Candidate small GGUF families | `SmolLM` / `SmolLM2` (135M, 360M, 1.7B — **Apache-2.0**), `Qwen 2.5/3.5` (0.8B/2B — **verify exact model card license**), `Llama 3.2` (1B/3B — **Llama Community License**), `Gemma` (E2B/E4B — **Gemma Terms of Use**). |
| Mobile RAM & latency | `UNKNOWN` on representative target devices (depends on quant, context length, SoC bandwidth, thermal throttling). Generally unsuitable for <= 4 GB phones while ASR is loaded. |
| Hindi / Gujarati rewrite quality | `UNKNOWN` — small LLMs (<2B) risk corrupting Devanagari/Gujarati morphology or altering meaning. |
| **Architectural Decision** | **STRICTLY OPTIONAL (Phase 10, disabled by default).** Deterministic text cleanup (`:core:text`) handles punctuation, whitespace, exact-wording, filler removal, and custom vocabulary without any LLM. The app must be fully useful without installing an LLM. |

---

## 4. Reproducible Benchmark Plan (No Fabricated Results)

All `UNKNOWN` cells above will be populated only after executing this protocol and archiving raw JSON/Markdown outputs under `docs/testing/`:

1. **Test Hardware Profiles (record exact SoC, RAM, OS, Android API, ABI, page size `getconf PAGE_SIZE`):**
   - Low-memory ARM64 device (4 GB RAM)
   - Balanced ARM64 device (6–8 GB RAM)
   - High-performance ARM64 device (12+ GB RAM)
   - CI `x86_64` emulator (smoke/regression only — **never** cited as ARM64 phone performance)
2. **Licensed Synthetic / Open Evaluation Corpus (no private recordings):**
   - English (clean, noisy, short commands, long dictation 60–120s)
   - Hindi (Devanagari reference transcripts — clean & noisy)
   - Gujarati (Gujarati script reference transcripts — clean & noisy)
   - Code-switched Hinglish / Gujlish (where openly licensed datasets exist — record exact dataset name & license)
   - Silence & non-speech background noise (measure hallucination rate)
3. **Models to Benchmark:**
   - `sherpa-onnx` English streaming Zipformer (INT8)
   - `sherpa-onnx` IndicConformer Large INT8 (`hi`, `gu`)
   - `sherpa-onnx` Dolphin Base/Small INT8 (multilingual)
   - `sherpa-onnx` Whisper `tiny` / `base` / `small` INT8 (multilingual)
   - `whisper.cpp` `base` (`q5_1`/`q8_0`) and `small` (`q5_1`/`q8_0`) (comparison baseline)
4. **Metrics Collected (3 warmup-free cold runs + 5 warm runs per clip):**
   - Cold model load time (ms)
   - Peak RSS / PSS RAM (MB)
   - Real-Time Factor (`RTF = inference_time / audio_duration`)
   - Time-to-first-partial (streaming only, ms)
   - WER (English) & CER/WER (Hindi, Gujarati)
   - Hallucination rate on silence clips (%)
   - Thermal/throttling behavior after 5 minutes continuous dictation
   - Storage size on disk (compressed archive + extracted bytes)
