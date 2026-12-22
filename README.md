# NoType Android

**Stop typing. Start talking — completely offline on Android.**

NoType Android is a planned native, multilingual, privacy-first, **strictly offline** Android voice-dictation application and system keyboard (`InputMethodService`), inspired by the open-source [NoType](https://github.com/nishant-Tiwari24/notype) project.

> **Current Project Status (2026-12-22): Phase 2 — Requirements & Architecture Complete**
>
> No Android application source code or APK exists yet. Gradle/Kotlin implementation begins in **Phase 3** and will build via **GitHub Actions CI (`ubuntu-latest`)**.
> The existing `Sources/`, `Tests/`, `Resources/`, and `Makefile` in this repository are preserved macOS Swift reference files from the upstream fork (`dikshant363/notype-android` @ `5d6608f`). Original macOS documentation is archived at [docs/reference/MACOS_README.md](docs/reference/MACOS_README.md).

---

## Key Product Decisions

- **Platform:** Native Kotlin, Jetpack Compose (Material 3), Android `InputMethodService`, `AudioRecord`, Room, DataStore, Android Keystore.
- **Strictly Offline:** Audio and dictated text stay on-device. Zero cloud ASR, zero cloud LLM, zero API keys, zero analytics, zero ads, zero telemetry.
- **Languages:** English (`en`), Hindi (`hi`, Devanagari default), Gujarati (`gu`, Gujarati script default), and **Hinglish (`hi-en`, Hindi-English code-switching)** — plus future verified model packs. *(Recognition accuracy and latency are currently `UNKNOWN` until benchmarked.)*
- **Offline Engines:**
  - Primary: **`sherpa-onnx`** (`Apache-2.0`) + bundled quantized **Silero VAD** (`MIT`) behind `SpeechRecognitionEngine`.
  - Benchmark path: **`whisper.cpp`** (`MIT`).
  - Optional local post-processing: **`llama.cpp`** (`MIT`, Phase 10, disabled by default).
- **Two Build Flavors:**
  - `standard` — isolates HTTP model-pack downloads strictly inside `:feature:models` with SHA-256 verification and atomic install.
  - `offlineOnly` — omits `android.permission.INTERNET` completely; models are imported locally via Storage Access Framework (SAF).
- **CI Strategy:** Built, linted, tested, and packaged as APK artifacts via **GitHub Actions (`ubuntu-latest`)** — zero local Android toolchain installation required.

---

## Documentation Map

| Document | Purpose |
|---|---|
| [TASKS.md](TASKS.md) | Phase 0–13 checklist, prerequisites, acceptance criteria, and evidence |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Module layout, `SpeechRecognitionEngine` contract, Hinglish/multilingual script policy, model manifest, DB schema |
| [SECURITY.md](SECURITY.md) | Offline boundaries, dual-flavor isolation, SHA-256/Zip Slip protection, 16 KB alignment checks |
| [PRIVACY.md](PRIVACY.md) | Plain-language data retention, storage, permissions, deletion controls |
| [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) | Canonical attribution & license inventory |
| [AGENTS.md](AGENTS.md) | Engineering rules for contributors and coding agents |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Contribution guidelines and PR checklist |
| `docs/research/` | Phase 1 research (reuse audit, Android feasibility, ASR comparison, licensing, device compatibility, threat model) |
| `docs/reports/` | Phase-by-phase completion and audit reports |
| `docs/reference/` | Archived upstream macOS README, AGENTS, and CONTRIBUTING docs |

---

## License

MIT License — see [LICENSE](LICENSE). Upstream copyrights: `Copyright (c) 2026 Nishant Tiwari`, `Copyright (c) 2026 Zach Latta`.
Additional third-party licenses and notices are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
