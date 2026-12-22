# Contributing to NoType Android

Thank you for contributing to **NoType Android** — a native, multilingual, strictly offline Android voice-dictation app and keyboard.
The archived macOS upstream guide is preserved at [docs/reference/MACOS_CONTRIBUTING.md](docs/reference/MACOS_CONTRIBUTING.md).

---

## Development & Build Model

- **Repository:** `https://github.com/dikshant363/notype-android`
- **Active branch:** `feature/android-native-offline` (never push directly to `main`)
- **CI-first builds:** Android builds, formatting, static analysis, unit tests, and APK packaging run on **GitHub Actions (`ubuntu-latest`)** so contributors do not need to install heavy toolchains locally (and AI agents must not install tools locally on the developer's Mac).
- Once Phase 3 introduces the Gradle project, contributors who prefer local Android Studio builds may use the committed Gradle wrapper (`./gradlew`).

## Contribution Rules

1. **Stay strictly offline:** Do not add cloud ASR/LLM SDKs, API keys, analytics, telemetry, ads, or network fallback. Keep HTTP code isolated to the `standard` flavor of `:feature:models`.
2. **Respect scripts & languages:** Preserve native Devanagari (`hi`), Gujarati (`gu`), Latin (`en`), and mixed Hinglish (`hi-en`) support. Never force-strip non-Latin scripts.
3. **Privacy first:** Never commit real recordings, real transcripts, credentials, keystores, `local.properties`, or large model files. Never log user audio or text.
4. **License hygiene:** Verify third-party library and model licenses before adding them, and update [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Do not copy code from GPL-3.0 or non-OSI source-available projects.
5. **Follow phases:** Check [TASKS.md](TASKS.md) and [ARCHITECTURE.md](ARCHITECTURE.md) before opening changes.

## Pull Request Checklist

- Clear summary, motivation, changed files, and risk assessment (privacy, permissions, migrations, 16 KB alignment).
- Focused regression tests using **synthetic** audio/text fixtures.
- `git diff --check` clean; GitHub Actions checks green (once Phase 3 CI is active).
- Any unexecuted manual/physical-device verification is explicitly marked **NOT TESTED**.

## License

By contributing, you agree that your contributions are licensed under the [MIT License](LICENSE).
