# Phase 0 — Repository Audit & Baseline Report (NoType Android)

**Status:** COMPLETE (awaiting user review & approval to begin Phase 1)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Local Workspace:** `/Users/dikshantagarwal/Desktop/NOTYPE ANDROID`
**Branch:** `feature/android-native-offline` (created from `main` at `5d6608f`)
**Build & CI Strategy:** **GitHub Actions CI (`ubuntu-latest`)** — zero local Android/JDK/SDK/NDK tool installation on the developer's Mac.

---

## 1. Executive Summary

- `https://github.com/dikshant363/notype-android.git` has been cloned into `/Users/dikshantagarwal/Desktop/NOTYPE ANDROID` without installing any tools or modifying global macOS configuration.
- Branch `feature/android-native-offline` was created from `main` (`5d6608fb92fa2f369d42a68952aec34d96b427de`). No commits were pushed to `main`, no PR was opened, no release was published, and no physical device was touched.
- The repository currently holds **100% macOS Swift source code** (`74` Swift files, `26,402` LOC in `Sources/`; `33` Swift test files, `5,645` LOC in `Tests/`), macOS build scripts (`Makefile`), macOS GitHub Actions workflows, and a landing page (`website/`). **No Android/Kotlin/Gradle code exists yet.**
- The existing macOS app is **cloud-dependent** (Groq/OpenAI HTTP APIs) and contains **zero** offline ASR/LLM engine references (`sherpa-onnx`, `whisper.cpp`, `Vosk`, `llama.cpp`, `ggml`, etc.).
- Per user instruction, **no tools will be installed on the local Mac**; Android compilation, static analysis, unit tests, license checks, and APK artifact packaging will run on **GitHub Actions (`ubuntu-latest`)** once the Android project is configured in Phase 3+.
- All existing upstream files (`Sources/`, `Tests/`, `Resources/`, `LICENSE`, `ThirdPartyNotices.md`, `AGENTS.md`, `README.md`, `CONTRIBUTING.md`, `Makefile`, `.github/`) were preserved unmodified in Phase 0.

---

## 2. Git & GitHub Baseline

| Field | Verified Value |
|---|---|
| `origin` remote | `https://github.com/dikshant363/notype-android.git` (fetch & push) |
| Upstream parent | `https://github.com/nishant-Tiwari24/notype` (MIT License) |
| Default branch | `main` |
| Active working branch | `feature/android-native-offline` |
| Base commit SHA | `5d6608fb92fa2f369d42a68952aec34d96b427de` (`2026-12-21T12:10:27Z`) |
| Total commits in history | `41` |
| Fork vs upstream divergence | `ahead_by: 1` (`5d6608f`), `behind_by: 29` (`b1b1378`), `status: diverged` |
| Clean clone status | Clean before adding Phase 0 docs |
| GitHub CLI auth | Logged in as `dikshant363` (HTTPS; scopes: `gist`, `read:org`, `repo`, `workflow`) |

### Recent Commits (`main` / `feature/android-native-offline` base)

```text
5d6608f Show a repost message instead of the download link
b5c8653 Merge branch 'fix/website-download'
c48b2e2 Download Notype from the site itself
c6ccef4 Merge branch 'fix/launch-hang'
40efc5f Start the sound engine lazily and the mini typewriter after launch
a980d50 Merge branch 'feature/mini-typewriter'
f4c6915 Add a floating mini typewriter and make the paper texture fast
bae75c0 Merge branch 'design/retro-onboarding'
0a9201a Restyle onboarding as paper and typewriter type
e9d787d Merge branch 'fix/english-and-backspace'
```

---

## 3. Discrepancies Found

| # | Item | Evidence | Action / Decision |
|---|---|---|---|
| 1 | Repository URL mismatch in prompt | Top prompt lists `https://github.com/dikshant363/notype-android`; Add-on Section 8 lists `https://github.com/dikshant363/notype`. | `gh repo view` verified **`dikshant363/notype-android` exists**; **`dikshant363/notype` does not exist**. Use `dikshant363/notype-android`. |
| 2 | Fork diverged from upstream | `5d6608f` (1 ahead) vs `nishant-Tiwari24/notype:main` `b1b1378` (29 behind, which added Windows/Linux releases and Run Log docs). | Baseline remains pinned at `5d6608f` for Phase 0. Phase 1 may inspect upstream read-only if helpful; no merge performed. |
| 3 | Incomplete `ThirdPartyNotices.md` | `Resources/Fonts/` includes `EBGaramond.ttf`, `EBGaramond-Italic.ttf` (`OFL-EBGaramond.txt`) and `Figtree.ttf` (`OFL-Figtree.txt`), but `ThirdPartyNotices.md` only lists **Airband** (MIT) and **Special Elite** (Apache 2.0). | Record and remediate in `THIRD_PARTY_NOTICES.md` during repository restructuring (Phase 2/3). |
| 4 | Devanagari suppression in Typewriter Composer | Commit `2e694bf` modified `Sources/TypewriterComposer.swift` to force Latin-only output (*"Never output Devanagari or any other non-Latin script"*) with a `latinized()` fallback. | Conflicts with NoType Android's native **Hindi** (Devanagari) and **Gujarati** support. Must be redesigned as an explicit user-controlled script/transliteration option in Phase 2, never forced suppression. |
| 5 | Zero Gujarati support upstream | `Sources/AppState.swift:250-278` lists 29 languages including `("hi", "Hindi")`; grep for `gujarati` returned zero matches across `Sources/` and `Tests/`. | Gujarati ASR models and script/text handling must be researched from scratch in Phase 1. |
| 6 | Misleading `README.md` | `README.md` describes a macOS-only app requiring a Groq API key and a "500 reposts" waitlist message. | Preserve as historical reference and replace with honest Android README during repository restructuring (Phase 2/3). |
| 7 | Broken system JDK 17 symlink (non-blocking under CI strategy) | `/Library/Java/JavaVirtualMachines/openjdk-17.jdk` points to a missing Homebrew `openjdk@17` path. | **Not fixed locally** per user's strict no-local-install rule. GitHub Actions will provision JDK 17/21 and Android SDK on runners. |

---

## 4. Environment & Build Strategy Audit

### Local Machine (macOS Development Workstation — Read-Only Inspection)

| Component | Status | Verified Detail |
|---|---|---|
| OS / Architecture | PRESENT | macOS `27.3` (`26C62`), `arm64` |
| RAM / Disk Free | PRESENT | 16 GB unified memory; `118Gi` available of `228Gi` on `/` |
| `git` | PRESENT | `2.56.1` |
| `gh` | PRESENT | Authenticated as `dikshant363` |
| `cmake` | PRESENT | `4.5.1` (pre-existing) |
| `python3` / `node` | PRESENT | `3.12.16` / `v22.23.5` (pre-existing) |
| `openjdk` (Homebrew) | PRESENT (unlinked) | `27.0.1.1` (`JAVA_HOME=UNSET`; `/usr/bin/java` finds no runtime) |
| Xcode CLI Tools | PRESENT | `/Library/Developer/CommandLineTools` |
| Android Studio / SDK / NDK / Gradle / Kotlin / `adb` / `emulator` / `ninja` | ABSENT | **Intentionally NOT installed** per user instruction |

### CI Build Strategy (GitHub Actions)

Because no tools are to be installed locally:
- **Authoritative build/test/packaging environment:** GitHub Actions (`ubuntu-latest` runners).
- **Planned CI jobs (Phase 13, scaffolded when Android project starts in Phase 3):**
  - Kotlin formatting (`ktlint` / `spotless`) and static analysis (`detekt` / Android Lint)
  - JVM unit tests (`./gradlew testDebugUnitTest`)
  - Debug & unsigned release APK compilation (`assembleDebug`, `assembleRelease`)
  - Dependency vulnerability & license reporting
  - APK artifact upload (no signing keys in Git; no auto-publishing or Play Store deploy)
- **Known limitation of CI-only development (honest disclosure):**
  - Interactive Android emulator testing, airplane-mode runtime verification, microphone capture, and `InputMethodService` visual/behavioral QA cannot run on the local Mac without an Android SDK/emulator.
  - Headless emulator tests (e.g., `reactivecircus/android-emulator-runner` on GitHub Actions `ubuntu-latest` with KVM or macOS runners) or explicit manual QA by the developer on a separate device/emulator will be required before claiming runtime/offline/keyboard verification.
  - No physical-device install or claim will ever be made automatically.

---

## 5. Repository Inventory & Disk Usage

| Path | Size | File Count | Role |
|---|---|---|---|
| Total checkout (incl. `.git`) | `17M` | `155` blobs (`16` dirs) before Phase 0 docs | Git history alone is `13M` |
| `Sources/` | `1.2M` | `74` `.swift` (`26,402` lines; incl. `ShortcutCore/`) | macOS SwiftUI / AppKit source |
| `Tests/` | `332K` | `33` `.swift` (`5,645` lines) + `2` `.rb` harness scripts | Standalone macOS Swift test suite |
| `Resources/` | `2.3M` | `14` files | Icons (`.icns`, `.png`), DMG backgrounds, 4 TTF fonts, 3 font license files |
| `website/` | `164K` | `9` files | Marketing site (`notype.so`), Docker/nginx config |
| `.github/` | `48K` | `10` files | macOS workflows (`check.yml`, `release.yml`, `dev-release.yml`, `labeler.yml`), `dependabot.yml`, templates, `changelog-section.sh` |
| `.agents/` | `16K` | `3` files | `notype-release` macOS release skill |
| Root files | — | `10` files | `.gitignore`, `AGENTS.md`, `CHANGELOG.md`, `CONTRIBUTING.md`, `Info.plist`, `LICENSE`, `Makefile`, `Notype.entitlements`, `README.md`, `ThirdPartyNotices.md` |

---

## 6. Security, Privacy & Offline Audit

| Check | Command / Scope | Result |
|---|---|---|
| Secret pattern scan | Regex scan for Groq (`gsk_`), OpenAI (`sk-`), AWS (`AKIA`), GitHub (`ghp_`/`gho_`), PEM private keys, hardcoded `API_KEY`/`PRIVATE_KEY` across repo (excl. `.git`) | **NO SECRET PATTERNS MATCHED** |
| Cloud / network API scan (`Sources/`) | `api.groq.com`, `api.openai.com`, `URLSession`, `NWPathMonitor` | **9 files matched:** `AppContextService.swift`, `LLMAPITransport.swift`, `ModelConfiguration.swift`, `NetworkMonitor.swift`, `PostProcessingService.swift`, `RealtimeTranscriptionService.swift`, `SetupView.swift`, `TranscriptionService.swift`, `UpdateManager.swift` |
| Offline ASR / LLM engine scan (`Sources/`) | `sherpa`, `onnx`, `vosk`, `whisper.cpp`, `llama.cpp`, `ggml`, `coreml`, `speech.framework`, `SFSpeechRecognizer` | **NONE FOUND** |
| Devanagari / Hindi / Gujarati scan (`Sources/`, `Tests/`) | Case-insensitive grep | `Hindi` listed in `Sources/AppState.swift:262`; Devanagari forced-latinization in `Sources/TypewriterComposer.swift` + `Tests/TypewriterComposerTests.swift`; **zero** `Gujarati`, `Marathi`, `Bengali`, or `Tamil` references |
| `.gitignore` Android readiness | Inspected root `.gitignore` (6 lines) | **INADEQUATE:** ignores only `build/`, `.DS_Store`, `*.swp`, `.env`, `.build`, `website/Notype.dmg`. Missing `.gradle/`, `local.properties`, `*.apk`, `*.aab`, `*.jks`, `*.keystore`, `.cxx/`, `artifacts/`, model caches, IDE files. |

---

## 7. Preliminary Licensing Audit

| Component | License | Copyright / Attribution | Present in `ThirdPartyNotices.md`? |
|---|---|---|---|
| Upstream Notype source (`LICENSE`) | MIT License | Copyright (c) 2026 Nishant Tiwari; Copyright (c) 2026 Zach Latta | Root `LICENSE` present |
| Airband Bluetooth warmup technique | MIT License | Copyright (c) 2026 Kaeden Murphy | Yes (not applicable to Android) |
| `Resources/Fonts/SpecialElite-Regular.ttf` | Apache License 2.0 | Astigmatic (Brian J. Bonislawsky) | Yes (`Resources/Fonts/LICENSE-SpecialElite.txt`) |
| `Resources/Fonts/EBGaramond.ttf`, `EBGaramond-Italic.ttf` | SIL OFL 1.1 | Copyright 2017 The EB Garamond Project Authors | **NO** — license file exists (`OFL-EBGaramond.txt`) |
| `Resources/Fonts/Figtree.ttf` | SIL OFL 1.1 | Copyright 2022 The Figtree Project Authors | **NO** — license file exists (`OFL-Figtree.txt`) |

---

## 8. Preliminary Reuse Preview (Formal Matrix in Phase 1)

- **Strong logic/test-case reference candidates (rewrite idiomatically in Kotlin, do NOT translate line-by-line):**
  - `Sources/TranscriptTextCore.swift` + `Tests/TranscriptTextCoreTests.swift` (Whisper hallucination phrase filter, `no_speech_prob` threshold `0.1`, multilingual `SubtitleCreditMatcher`)
  - `Sources/PostProcessingService.swift` + `Tests/PostProcessingServiceTests.swift` (cleanup prompt rules, exact-wording vs cleanup outcomes)
  - `Sources/LiveAudioLevelNormalizer.swift`, `Sources/WaveformAmplitude.swift` + tests (waveform math)
  - `Sources/RecordingCaptureTiming.swift` + tests (recording timer logic)
  - `Sources/RealtimeFinalizationAwaiter.swift`, `Sources/RealtimeTranscriptFallback.swift` + tests (timeout/cancellation semantics for streaming→batch fallback)
  - `Sources/TranscriptionErrorPresentationCore.swift` + tests (user-facing error presentation)
  - `Sources/ShortcutCore/DictationShortcutSessionController.swift` + tests (hold-to-talk / tap-to-toggle / latch state machine)
  - `Sources/PipelineHistoryItem.swift` (history data schema concepts, stripping cloud-context fields)
  - `Sources/Brand.swift` + `Resources/Fonts/` (brand palette and OFL/Apache fonts pending Phase 1/2 mobile typography review)
- **macOS-only / cloud-only (preserve as reference; exclude from Android runtime):**
  - `TranscriptionService.swift`, `RealtimeTranscriptionService.swift`, `LLMAPITransport.swift`, `APIConfigurationDraft.swift`, `LLMCooldownManager.swift`, `TemperatureCapabilityCache.swift`, `ModelConfiguration.swift` (cloud APIs)
  - `BluetoothMicHardware.swift`, `BluetoothMicWarmup.swift`, `GlobalShortcutBackend.swift`, `HotkeyManager.swift`, `LazyAccessibilityActivation.swift`, `AppContextService.swift`, `KeychainStorage.swift`, `UpdateManager.swift`, `MenuBarView.swift`, `Info.plist`, `Notype.entitlements`, `Makefile`, `Resources/*.icns`, `Resources/dmg-background*`
  - Existing `.github/workflows/check.yml`, `release.yml`, `dev-release.yml` (all `macos-*` Swift/Make jobs)

---

## 9. Testing & Verification Baseline

| Check | Status | Notes |
|---|---|---|
| Local `make check` (macOS Swift) | NOT RUN | macOS Swift baseline untouched; not applicable to Android target |
| Android Gradle build | NOT RUN | No Android project yet; CI-only build starts in Phase 3 |
| Kotlin unit / lint / static analysis | NOT RUN | No Kotlin modules yet |
| Emulator / instrumentation tests | NOT RUN | Local emulator not installed by design; CI/manual strategy defined in Phase 1/12 |
| Physical device tests | NOT RUN | Prohibited without explicit authorization |
| Airplane-mode offline test | NOT RUN | No Android app yet |

---

## 10. Remaining Risks & Blockers

1. **No local runtime execution:** Without local Android SDK/emulator, all compilation runs via GitHub Actions; interactive IME/microphone QA will require headless CI instrumentation tests and/or explicit manual verification by the developer.
2. **Gujarati ASR & code-switching quality:** Zero Gujarati reference exists upstream; Phase 1 must verify actual offline model availability, licenses, RAM footprint, and accuracy for English, Hindi, Gujarati, and code-switching without fabricating numbers.
3. **Existing macOS CI workflows:** `.github/workflows/check.yml` runs on `main` and PRs using `macos-15` and `make check`. When Android modules are introduced (Phase 3), CI must be carefully scoped so macOS checks don't block Android PRs once the repo transitions.
4. **Git history & repo size:** Repo is only `17M` now; Android builds must keep downloaded models, APKs, and caches strictly out of Git.

---

## 11. Next Phase Gate

**Phase 0 is complete.** No application code has been written and no tools were installed locally.

Awaiting explicit user approval to proceed to **Phase 1 — Reuse Research and Feasibility**, which will produce (documentation only, no app coding):
- `docs/research/REUSE_AUDIT.md`
- `docs/research/ANDROID_FEASIBILITY.md`
- `docs/research/ASR_COMPARISON.md` (sherpa-onnx vs whisper.cpp vs Vosk + optional llama.cpp evaluation)
- `docs/research/MODEL_LICENSING.md`
- `docs/research/DEVICE_COMPATIBILITY.md`
- `docs/research/PRIVACY_THREAT_MODEL.md`
