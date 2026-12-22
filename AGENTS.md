# AGENTS.md — NoType Android Engineering Guide

Durable operating rules for AI coding agents and contributors working in `https://github.com/dikshant363/notype-android`.
The archived macOS upstream guide is preserved at [docs/reference/MACOS_AGENTS.md](docs/reference/MACOS_AGENTS.md).

## 1. Mission & Non-Negotiables

- Build **NoType Android**: a native **Kotlin + Jetpack Compose + `InputMethodService`** voice-dictation app and system keyboard.
- **Strictly offline inference:** zero cloud ASR, zero cloud LLM, zero API keys, zero network fallback, zero analytics, zero telemetry, zero ads.
- **Primary languages:** English (`en`), Hindi (`hi`, Devanagari default), Gujarati (`gu`, Gujarati script default), and **Hinglish (`hi-en`, Hindi-English code-switching)**. Never silently suppress Devanagari or Gujarati script.
- **Engines:** `sherpa-onnx` (`Apache-2.0`) + bundled Silero VAD (`MIT`) behind `SpeechRecognitionEngine`; `whisper.cpp` (`MIT`) as benchmark path; `llama.cpp` (`MIT`) strictly optional in Phase 10.
- **Build flavors:** `standard` (HTTP isolated strictly to `:feature:models`) and `offlineOnly` (zero `INTERNET` permission in merged manifest; SAF local import only).

## 2. Local Mac & GitHub Actions Rules

- **DO NOT install tools, SDKs, JDKs, NDKs, or packages on the developer's local Mac.**
- All Android compilation, formatting, static analysis, unit tests, license audits, 16 KB ELF checks, and APK packaging run on **GitHub Actions (`ubuntu-latest`)**.
- **DO NOT** connect to, deploy to, or install an APK on any physical Android phone.
- **DO NOT** push directly to `main`, merge PRs, tag releases, publish to Google Play, delete branches, or rewrite Git history without explicit user authorization.
- Work strictly on a feature branch (currently `feature/android-native-offline`).

## 3. Repository Hygiene & Preservation

- Do not blindly delete preserved macOS Swift source (`Sources/`, `Tests/`, `Resources/`, `Makefile`, `ThirdPartyNotices.md`).
- Do not translate Swift files line-by-line into Kotlin; reuse only proven algorithms/specs per [docs/research/REUSE_AUDIT.md](docs/research/REUSE_AUDIT.md).
- Keep large model files, APKs, keystores, credentials, `local.properties`, and real voice recordings/transcripts strictly **out of Git**.
- Update `THIRD_PARTY_NOTICES.md` whenever adding a dependency, font, or model pack.
- Never copy code from `GPL-3.0` (`Sayboard`) or non-OSI source-available (`FUTO Keyboard`) projects.

## 4. Security, Privacy & Platform Rules

- Never log raw audio, partial/final transcripts, vocabulary terms, or clipboard content.
- Never auto-start the microphone on boot, launch, or IME open; require explicit user action on visible UI/IME complying with Android 14/15/16+ `FOREGROUND_SERVICE_MICROPHONE`.
- Guard password/PIN/OTP fields and `IME_FLAG_NO_PERSONALIZED_LEARNING` against history/vocabulary persistence.
- Never load unverified model files (require SHA-256 verification + Zip Slip safe extraction + atomic rename).
- Keep `android:allowBackup="false"` and exclude DB/prefs/models from cloud backup.
- Maintain **16 KB memory page-size compatibility** for all native `.so` libraries (NDK r28+ / AGP 8.5.1+ / verified alignment in CI).

## 5. Verification & Honesty

- Follow the phase order in [TASKS.md](TASKS.md); **never skip a phase gate or mark incomplete work `[x]`**.
- Never fabricate benchmarks, test passes, emulator runs, or physical-device claims. Mark unmeasured values `UNKNOWN` and unexecuted checks `NOT TESTED` / `NOT RUN`.
- Use synthetic fixtures in all automated tests.
- Run `git diff --check` and inspect `git status` before finishing any phase.
