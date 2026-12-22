# Phase 2 — Requirements & Architecture Report (NoType Android)

**Status:** COMPLETE (awaiting user review & approval to begin Phase 3)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (base Phase 1 commit `bcb8fee`)
**Build Strategy:** GitHub Actions CI (`ubuntu-latest`) — **zero local tool installation**

---

## 1. Objective & Approved Decisions Incorporated

All decisions approved after Phase 1 are locked into the canonical Phase 2 specs:

1. **Primary Offline ASR Engine:** `sherpa-onnx` (`Apache-2.0`) behind `SpeechRecognitionEngine`, with **`whisper.cpp`** (`MIT`) as benchmark path.
2. **Silero VAD:** Default plan bundles quantized Silero VAD (~629 KB ONNX, `MIT`) in `:core:asr` assets (exact file/checksum verified in Phase 5; user-toggleable).
3. **Dual Build Flavors:**
   - `standard` — HTTP client isolated strictly to `:feature:models` for user-initiated model downloads.
   - `offlineOnly` — zero `INTERNET` permission in merged manifest; manual local SAF import only.
4. **Languages & Script Policy (incl. Hinglish):**
   - English (`en`, `LATIN` default)
   - Hindi (`hi`, `DEVANAGARI` default — supersedes upstream `2e694bf` forced-Latin rule)
   - Gujarati (`gu`, `GUJARATI` default)
   - **Hinglish (`hi-en`, `MIXED_AUTO` default)** with optional user-controlled `DEVANAGARI` or `LATIN_ROMANIZED` modes (explicitly flagged as `UNKNOWN` accuracy/quality until benchmarked in Phases 8/12).
5. **Non-Destructive Repository Normalization:** Original macOS `README.md`, `AGENTS.md`, and `CONTRIBUTING.md` archived under `docs/reference/` before replacing root docs with accurate NoType Android documentation. All Swift source, tests, `LICENSE`, and `ThirdPartyNotices.md` preserved untouched.

## 2. Deliverables Created / Updated

### Created
- [ARCHITECTURE.md](../../ARCHITECTURE.md) — module graph, `SpeechRecognitionEngine` contract, Hinglish/multilingual script spec, model manifest JSON schema, Room/DataStore schema, non-destructive transition plan.
- [SECURITY.md](../../SECURITY.md) — strict offline guarantees, dual-flavor isolation, Zip Slip/SHA-256 rules, password-field rules, CI security checks.
- [PRIVACY.md](../../PRIVACY.md) — plain-language storage/retention/deletion/permission inventory.
- [THIRD_PARTY_NOTICES.md](../../THIRD_PARTY_NOTICES.md) — canonical notices (remediating missing OFL 1.1 entries for **EB Garamond** and **Figtree**; listing planned Android components clearly as *not yet bundled*).
- `docs/reference/MACOS_README.md`, `docs/reference/MACOS_AGENTS.md`, `docs/reference/MACOS_CONTRIBUTING.md` (archived verbatim originals).
- This report: `docs/reports/PHASE_2_ARCHITECTURE_REPORT.md`.

### Updated
- [AGENTS.md](../../AGENTS.md) — Android + GitHub Actions engineering rules.
- [CONTRIBUTING.md](../../CONTRIBUTING.md) — Android + CI-first contribution guide.
- [README.md](../../README.md) — accurate, honest NoType Android README (replacing misleading macOS/Groq waitlist README).
- [TASKS.md](../../TASKS.md) — Phase 1 marked committed (`bcb8fee`), Phase 2 marked complete awaiting Phase 3 gate.

## 3. Verification & Honesty Check

- **App / Gradle code written:** NONE (starts in Phase 3).
- **Local tools installed:** NONE.
- **Upstream Swift files deleted or modified:** NONE.
- **Benchmarks fabricated:** NONE (Hinglish, Hindi, Gujarati, and English runtime accuracy/RAM/RTF remain `UNKNOWN`).
- **Tests run:** `git status` and `git diff --check` only.
- **Push / PR / Release / Phone:** NONE.

## 4. Next Phase Gate (Phase 3)

**Phase 3 — Android Project Configuration and Design System** will scaffold:
- Updated Android `.gitignore` (protecting `.gradle/`, `local.properties`, `*.apk`, `*.aab`, `*.jks`, `*.keystore`, `.cxx/`, `artifacts/`, model caches).
- Reproducible Gradle Kotlin DSL project (`settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, Gradle wrapper JAR/scripts) with `standard` and `offlineOnly` flavors and modules defined in `ARCHITECTURE.md`.
- GitHub Actions workflow `.github/workflows/android-ci.yml` (`ubuntu-latest`) for formatting, static analysis, unit tests, merged-manifest `INTERNET` check (`offlineOnly`), Debug & unsigned Release APK packaging, and artifact upload.
- `:core:common` baseline types (`LanguageMode`, `ScriptMode`, `Result`/dispatcher helpers) and `:core:designsystem` Material 3 theme (light/dark, dynamic type, Notype palette with Indic font fallback, accessible components).
- **Note:** Because no Gradle/JDK is installed locally, Phase 3 build/test verification will execute on **GitHub Actions** once you authorize pushing the branch (until pushed, Gradle compilation will be honestly marked `NOT RUN`).
