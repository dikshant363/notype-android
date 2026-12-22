# Model & Asset Licensing Audit — NoType Android

**Phase:** 1 — Reuse Research and Feasibility
**Date:** 2026-12-22
**Policy:** Every bundled dependency, font, VAD model, ASR model, and optional LLM model must have a verified license, copyright notice, and attribution entry in `THIRD_PARTY_NOTICES.md` **before** adoption or distribution. Unknown or ambiguous licenses are **blocked** until cleared.

---

## 1. Repository & Upstream Code Licenses

| Component | Source | License | Obligations / Action |
|---|---|---|---|
| Notype Android / upstream base | `dikshant363/notype-android` (`nishant-Tiwari24/notype`) | **MIT License** | Retain `Copyright (c) 2026 Nishant Tiwari` and `Copyright (c) 2026 Zach Latta` + full MIT text in root `LICENSE`. |
| Airband reference notice | `ThirdPartyNotices.md` | **MIT License** | Retain `Copyright (c) 2026 Kaeden Murphy` while upstream Swift files remain in repo. |
| `SpecialElite-Regular.ttf` | `Resources/Fonts/` | **Apache-2.0** | Retain `LICENSE-SpecialElite.txt` and notice (Astigmatic / Brian J. Bonislawsky) if shipped. |
| `EBGaramond.ttf`, `EBGaramond-Italic.ttf` | `Resources/Fonts/` | **SIL OFL 1.1** | **GAP FOUND IN PHASE 0:** `OFL-EBGaramond.txt` exists but is missing from `ThirdPartyNotices.md`. Add in Phase 2/3 if retained; note Latin-only glyph coverage. |
| `Figtree.ttf` | `Resources/Fonts/` | **SIL OFL 1.1** | **GAP FOUND IN PHASE 0:** `OFL-Figtree.txt` exists but is missing from `ThirdPartyNotices.md`. Add in Phase 2/3 if retained. |
| Indic UI Fonts (planned if bundled) | e.g., Noto Sans Devanagari / Gujarati (Google Fonts) | **SIL OFL 1.1** *(verify exact archive before bundling)* | Only bundle if system fallback is inadequate; include full OFL text. |

---

## 2. Native Inference Engines

| Engine | Repository | License | Commercial Use | Notice Requirement |
|---|---|---|---|---|
| `sherpa-onnx` + ONNX Runtime | `k2-fsa/sherpa-onnx` | **Apache-2.0** (verify transitive `onnxruntime` MIT license in AAR) | Permitted | Include Apache-2.0 + MIT notices & any `NOTICE` file. |
| `whisper.cpp` + `ggml` (benchmark option) | `ggml-org/whisper.cpp` | **MIT** | Permitted | Retain copyright & MIT text. |
| `vosk-android` (not primary) | `alphacep/vosk-api` | **Apache-2.0** (note transitive `JNA` is dual **LGPL-2.1 / Apache-2.0** — must document Apache-2.0 election) | Permitted | Include Apache-2.0 notices. |
| `llama.cpp` (optional Phase 10) | `ggml-org/llama.cpp` | **MIT** | Permitted | Retain copyright & MIT text. |

---

## 3. Candidate ASR & VAD Model Licenses

*(Models are downloaded separately from the APK. License text and SHA-256 checksum must be displayed inside the Model Manager before download.)*

| Model Family | Languages | Upstream Origin | License | Verification Status |
|---|---|---|---|---|
| **Silero VAD** (ONNX) | Language-agnostic | `snakers4/silero-vad` | **MIT** | Verified from upstream repo; confirm exact packaged file checksum before shipping. |
| **AI4Bharat IndicConformer** (Large hybrid / CTC INT8) | `hi`, `gu` (+ up to 22 Indic) | `ai4bharat` (IIT Madras); community ONNX exports on Hugging Face (`udyogmandir`, `meetsync`, `parismitaglobalsolutions`) | **MIT** (upstream weights; some wrapper repos state Apache-2.0 for export scripts) | **Verify per exact Hugging Face repo & commit revision** before pinning download URLs in Phase 9 (never blindly trust anonymous re-uploads without checking hashes/provenance). |
| **DataoceanAI Dolphin** (Base / Small CTC INT8) | Multilingual incl. `hi`, `gu`, other Indic | `DataoceanAI/Dolphin` (via `k2-fsa/sherpa-onnx` releases) | **Apache-2.0** | Upstream model card verified Apache-2.0; confirm `LICENSE` inside exact `.tar.bz2` archive downloaded in Phase 9. |
| **OpenAI Whisper** (multilingual `tiny`/`base`/`small`/`medium`, ONNX or GGML) | EN, HI, GU, 90+ languages | OpenAI Whisper (`k2-fsa/sherpa-onnx` / `ggerganov/whisper.cpp` conversions) | **MIT** | Verified MIT upstream. |
| **sherpa-onnx Zipformer English** | `en` (streaming) | `k2-fsa/sherpa-onnx` `asr-models` | **VERIFY PER CHECKPOINT** (training dataset terms vary; some are Apache-2.0, some CC-BY-4.0 / LibriSpeech) | Must verify exact checkpoint model card before adding to catalogue. |
| **Vosk HI / GU** (reference only) | `hi`, `gu` | `alphacephei.com/vosk/models` | **Apache-2.0** | Listed on Alpha Cephei model page; not primary due to ~700 MB GU size. |

---

## 4. Candidate Optional Local LLM Licenses (Phase 10 Only)

| Model Family | Typical License | Risk / Restrictions to Flag |
|---|---|---|
| **SmolLM / SmolLM2** (Hugging Face) | **Apache-2.0** | Simplest permissive option; verify exact model card before adoption. |
| **Qwen 2.5 / Qwen 3.x** (Alibaba) | **Apache-2.0 or Qwen/Tongyi License** *(varies by checkpoint size!)* | **Verify exact checkpoint card** — do not assume all Qwen sizes share the same license. |
| **Llama 3.2 (1B / 3B)** (Meta) | **Llama Community License** | Custom license (not OSI open source); attribution (*"Built with Meta Llama"*), MAU cap (700M), acceptable-use policy. |
| **Gemma (edge variants)** (Google) | **Gemma Terms of Use** | Custom license (not OSI open source); redistribution & prohibited-use terms apply. |

**Rule:** Phase 10 must **NOT** bundle any LLM weights. If a user opts in, the Model Manager must display the exact license and require explicit acceptance before download.

---

## 5. Excluded Incompatible Reference Projects

- **`Sayboard`** (`GPL-3.0-only`): Copyleft — **do not copy code** into MIT-licensed NoType Android.
- **`FUTO Keyboard / Voice Input`** (`FUTO Source First`): Non-OSI, commercial restrictions — **do not copy code**.
- **Third-party community model mirrors without provenance:** Always pin exact revision/tag + SHA-256 checksum and record the conversion script/source repo.
