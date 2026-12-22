# Third-Party Notices — NoType Android

This file is the canonical third-party attribution and license inventory for **NoType Android** (`https://github.com/dikshant363/notype-android`).
The original upstream macOS file [ThirdPartyNotices.md](ThirdPartyNotices.md) is preserved intact for compatibility with the upstream `Makefile`.

---

## 1. Currently Present in This Repository

### NoType (Upstream Base)
- **License:** MIT License (full text in [LICENSE](LICENSE))
- **Copyright:**
  - `Copyright (c) 2026 Nishant Tiwari`
  - `Copyright (c) 2026 Zach Latta`

### Airband (Reference Only — macOS Swift Source)
- **Source:** `https://tangled.org/kaeden.codes/airband`
- **Role:** Bluetooth microphone warmup reference in preserved macOS `Sources/` (not used in Android app)
- **License:** MIT License — `Copyright (c) 2026 Kaeden Murphy` (full text in [ThirdPartyNotices.md](ThirdPartyNotices.md))

### Bundled Fonts (`Resources/Fonts/`)
*(Note: These fonts cover Latin scripts only and do not cover Devanagari or Gujarati.)*

1. **Special Elite** (`SpecialElite-Regular.ttf`)
   - **Author:** Astigmatic (Brian J. Bonislawsky)
   - **License:** Apache License 2.0 — [Resources/Fonts/LICENSE-SpecialElite.txt](Resources/Fonts/LICENSE-SpecialElite.txt)
2. **EB Garamond** (`EBGaramond.ttf`, `EBGaramond-Italic.ttf`) *(gap remediated from Phase 0 audit)*
   - **Authors:** `Copyright 2017 The EB Garamond Project Authors` (`https://github.com/octaviopardo/EBGaramond12`)
   - **License:** SIL Open Font License 1.1 — [Resources/Fonts/OFL-EBGaramond.txt](Resources/Fonts/OFL-EBGaramond.txt)
3. **Figtree** (`Figtree.ttf`) *(gap remediated from Phase 0 audit)*
   - **Authors:** `Copyright 2022 The Figtree Project Authors` (`https://github.com/erikdkennedy/figtree`)
   - **License:** SIL Open Font License 1.1 — [Resources/Fonts/OFL-Figtree.txt](Resources/Fonts/OFL-Figtree.txt)

---

## 2. Added Android Build Dependencies (Phase 3)

| Dependency | Version | License | Role |
|---|---|---|---|
| AndroidX (`core-ktx`, `activity-compose`, `lifecycle-*`, `navigation-compose`) | See [gradle/libs.versions.toml](gradle/libs.versions.toml) | Apache License 2.0 | Core Android & Compose UI |
| Jetpack Compose BOM (`ui`, `foundation`, `material3`) | `2025.12.00` | Apache License 2.0 | Declarative UI & Material 3 |
| Kotlin stdlib & Compose Compiler plugin | `2.2.20` | Apache License 2.0 | Primary language & compiler |
| `kotlinx-coroutines` (`core`, `test`) | `1.11.0` | Apache License 2.0 | Structured concurrency |
| JUnit 4 | `4.13.2` | Eclipse Public License 1.0 | JVM unit tests (test-only) |
| `sherpa-onnx` | `2.0.4` (fetched in CI; SHA-256 `1a0408dd0b315e20c2f7a340476c56e5581e923f44e0dc38e9f7750640905efc`) | Apache License 2.0 (+ bundled ONNX Runtime MIT notice) | Primary offline ASR & Silero VAD runtime (Phase 5) |
| AndroidX Room (`room-runtime`, `room-ktx`, `room-compiler`) | `2.8.5` | Apache License 2.0 | Local SQLite persistence (Phase 11) |
| AndroidX DataStore Preferences | `1.3.0` | Apache License 2.0 | Local app preferences (Phase 11) |
| Google KSP | `2.2.20-2.0.4` | Apache License 2.0 | Compile-time Room codegen (Phase 11) |

## 3. Planned Android Dependencies & Models (NOT YET BUNDLED / ADDED)

The entries below are planned for Phases 3–10. Exact versions, transitive dependency licenses (e.g., AndroidX, Compose, Room, DataStore, Coroutines, ONNX Runtime, Kotlin stdlib), and pinned model checksums will be verified and appended **as each dependency is actually added**.

| Component | Upstream | License | Planned Role |
|---|---|---|---|
| `sherpa-onnx` | `https://github.com/k2-fsa/sherpa-onnx` | Apache-2.0 (+ ONNX Runtime MIT notice) | Primary offline ASR/VAD runtime (Phase 5) |
| Silero VAD (ONNX) | `https://github.com/snakers4/silero-vad` | MIT | Bundled quantized VAD (Phase 5) |
| `whisper.cpp` | `https://github.com/ggml-org/whisper.cpp` | MIT | Secondary / benchmark ASR path (optional) |
| `llama.cpp` | `https://github.com/ggml-org/llama.cpp` | MIT | Optional local LLM post-processing (Phase 10) |
| AI4Bharat IndicConformer (`hi`, `gu`) | AI4Bharat (IIT Madras) / verified ONNX export | MIT *(verify per exact HF repo/revision)* | Separate downloadable model packs (Phase 9) |
| DataoceanAI Dolphin (`multi`) | `DataoceanAI/Dolphin` via `sherpa-onnx` | Apache-2.0 *(verify archive `LICENSE`)* | Separate downloadable model pack (Phase 9) |
| OpenAI Whisper (`tiny`/`base`/`small`/`medium`) | OpenAI / `sherpa-onnx` / `whisper.cpp` | MIT | Separate downloadable multilingual/Hinglish packs (Phase 9) |

---

## 4. Explicitly Excluded Projects (Do NOT Copy Code)

- **Sayboard** (`GPL-3.0-only`) — copyleft incompatible with MIT licensing.
- **FUTO Keyboard / Voice Input** (`FUTO Source First`) — non-OSI license restricting commercial use.
