# Android Feasibility Study — NoType Android

**Phase:** 1 — Reuse Research and Feasibility
**Date:** 2026-12-22
**Build Environment:** GitHub Actions CI (`ubuntu-latest`) — **zero local tool installation**

---

## 1. Feasibility Verdict

| Area | Verdict | Key Constraints / Evidence |
|---|---|---|
| Native Kotlin + Jetpack Compose app | **FEASIBLE** | Standard AndroidX stack (`Lifecycle`, `Navigation`, `Room`, `DataStore`, `Material 3`, `Coroutines`). |
| Strictly offline on-device ASR | **FEASIBLE** | `sherpa-onnx` (Apache-2.0) runs ONNX Runtime locally with zero cloud dependency; supports streaming & non-streaming + Silero VAD. |
| English, Hindi & Gujarati offline support | **FEASIBLE (accuracy UNVERIFIED)** | Offline MIT/Apache-2.0 models exist (AI4Bharat IndicConformer, DataoceanAI Dolphin, OpenAI Whisper multilingual). Real-world accuracy, code-switching (Hinglish/Gujlish), and latency on low-end phones must be benchmarked — no fabricated claims. |
| System Keyboard (`InputMethodService`) + Mic | **FEASIBLE WITH OS CONSTRAINTS** | Must strictly obey Android 14/15/16+ `FOREGROUND_SERVICE_MICROPHONE` and while-in-use rules (see Section 3). |
| Separate downloadable model packs | **FEASIBLE** | APK stays lightweight; `INTERNET` permission isolated to model-manager downloader component; SHA-256 verification + atomic move before use. |
| Optional local LLM post-processing | **CONDITIONALLY FEASIBLE** | Only feasible on higher-RAM phones (typically 6–8 GB+ device RAM depending on model size/context); must be strictly optional and disabled by default. |
| **CI-only development (no local SDK/emulator)** | **FEASIBLE FOR BUILD & UNIT TESTS; LIMITED FOR INTERACTIVE QA** | Compilation, lint, unit tests, license/vulnerability checks, and APK packaging run cleanly on GitHub Actions `ubuntu-latest`. Interactive mic/IME/airplane-mode QA requires headless CI emulator runs (limited audio hardware) and/or separate manual device testing by the developer. |

---

## 2. Core Technical Constraints on Modern Android

### 2.1 `InputMethodService` + Microphone + Foreground Service Rules (Android 14 / 15 / 16+)
- `RECORD_AUDIO` is a **while-in-use permission**. Starting a `FOREGROUND_SERVICE_TYPE_MICROPHONE` service when the app/IME is NOT in an eligible foreground state throws `ForegroundServiceStartNotAllowedException` or `SecurityException`.
- An **actively visible and focused `InputMethodService`** is treated as foreground/top-app context for starting microphone capture **only** after an explicit user action (e.g., tapping/holding the mic button on the visible keyboard).
- When the keyboard is hidden, dismissed, or the device boots, microphone capture **must not** start and any active capture **must** stop cleanly.
- Required manifest declarations when targeting API 34+:
  - `android.permission.RECORD_AUDIO`
  - `android.permission.FOREGROUND_SERVICE`
  - `android.permission.FOREGROUND_SERVICE_MICROPHONE`
  - `android:foregroundServiceType="microphone"` on the declared service (or dedicated recording helper service started only from the visible IME).
  - Runtime call: `startForeground(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)` on API 34+.
- **Unrestricted background recording is impossible and explicitly prohibited by design.**

### 2.2 `InputConnection` Safety Constraints
- `currentInputConnection` can be `null`, stale, or invalidated mid-dictation when the user switches apps, locks the screen, or closes an editor.
- Password fields (`InputType.TYPE_TEXT_VARIATION_PASSWORD`, `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`, `TYPE_TEXT_VARIATION_WEB_PASSWORD`, `TYPE_NUMBER_VARIATION_PASSWORD`) must **never** record, log, store in history, or send transcripts to history/clipboard silently; warn or disable dictation gracefully (or require explicit user intent for visible fields without persisting).
- Selection replacement, cursor position updates (`commitText` inside `beginBatchEdit`/`endBatchEdit`), multiline editors, and `IME_FLAG_NO_PERSONALIZED_LEARNING` must be honored.
- If `InputConnection` is lost when transcription finishes, preserve the transcript briefly in memory/Paste Again (never silently drop the user's speech, never paste into a wrong newly-focused field automatically).

### 2.3 16 KB Memory Page Size Mandate (Android 15+ / Google Play)
- Devices using **16 KB memory page sizes** are supported starting Android 15 (API 35).
- Google Play enforces **16 KB page-size support** for apps targeting API 35+ starting **February 1, 2027** (native `.so` ELF alignment + zip alignment).
- Tooling requirements:
  - **AGP 8.5.1+** (recommended: latest stable compatible AGP verified in Phase 3) for automatic uncompressed `.so` 16 KB zip alignment.
  - **NDK r28+** (default 16 KB ELF alignment) if compiling C/C++ natively via CMake (e.g., `whisper.cpp` / `llama.cpp`), or explicit `-Wl,-z,max-page-size=16384`.
  - Prebuilt third-party native AARs (`sherpa-onnx` `v1.12.10+` / `v2.x`; `vosk-android:0.3.75` + `jna:5.18.1` if ever benchmarked) must be verified with `readelf`/`zipalign` in CI once Phase 3 builds produce APKs.

### 2.4 Process Lifecycle & Memory Limits for IME
- Android kills IME processes aggressively under memory pressure, and an IME **must never** stall the UI thread or cause ANR during typing or switching.
- Large ASR models loaded inside the keyboard process compete with the foreground app (browser, camera, game) for RAM.
- Mitigation plan:
  1. Lazy-load the selected ASR model on first dictation action (or opt-in preload with memory check).
  2. Support unloading model weights automatically after configurable idle timeout (`onTrimMemory` / `onFinishInputView`).
  3. Default keyboard profile selects smaller quantized models based on detected device RAM (`ActivityManager.MemoryInfo`).
  4. Never load a local LLM simultaneously with a large ASR model on devices with limited memory.

---

## 3. Feasibility of Separate Model Packs & Strict Offline Operation

- **APK size stays small** because ASR/VAD/LLM model weights are NOT bundled inside the APK (exception: optionally verify whether tiny Silero VAD ~629 KB should be bundled or downloaded — bundling vs downloading will be finalized in Phase 2).
- **Network permission tradeoff (honest disclosure):**
  - Android enforces `INTERNET` at the **application manifest level**, not per Kotlin module.
  - Therefore, if the app downloads model packs in-app, `android.permission.INTERNET` will exist in the APK manifest.
  - **Architectural isolation:** Only `:feature:models` (model downloader) holds an HTTP client dependency; `:core:audio`, `:core:asr`, `:core:text`, `:feature:dictation`, `:feature:keyboard`, and `:core:database` contain zero networking code and run with zero network calls.
  - **Alternative flavor option (Phase 2 decision):** Consider a compile-time `offlineOnly` build variant with **zero `INTERNET` permission** (models imported manually from local storage via Android Storage Access Framework) alongside the standard model-downloader variant. This gives power users a cryptographically verifiable zero-internet APK!

---

## 4. Feasibility of GitHub Actions CI-Only Workflow

Per developer constraint, **no Android tools are installed on the local Mac**.

| Capability | On GitHub Actions `ubuntu-latest` | Notes / Caveats |
|---|---|---|
| Kotlin formatting (`ktlint` / `spotless`) & static analysis (`detekt` / Android Lint) | **YES** | Fast, deterministic, no emulator needed. |
| JVM unit tests (`testDebugUnitTest`) | **YES** | Covers text cleanup, vocabulary, session state machine, PCM DSP math, model integrity verifier, DB/logic via Robolectric or pure JVM. |
| Debug & unsigned Release APK build (`assembleDebug`, `assembleRelease`) | **YES** | Uploaded as workflow artifacts; no signing keys committed. |
| Dependency vulnerability & license audit | **YES** | Gradle dependency report / OWASP / license plugin. |
| 16 KB ELF alignment verification | **YES** | Can inspect `.so` files inside built APK with `llvm-objdump` / `readelf` / `zipalign` directly in CI. |
| Headless instrumentation tests (`connectedAndroidTest`) | **YES (with KVM)** | `reactivecircus/android-emulator-runner@v2` with KVM udev rules supports API 34/35 `x86_64` images on `ubuntu-latest`. **Caveat:** emulated microphone is synthetic/silent unless injected; `x86_64` performance does NOT represent `arm64-v8a` phone latency or RAM pressure. |
| Real microphone / Bluetooth / thermal / battery / ARM64 latency / airplane-mode QA | **NO (in CI alone)** | Must be marked `NOT TESTED` until executed on a physical device by the developer. |

---

## 5. Risks & Impossibilities

- **Impossibility #1 — Guaranteed unrestricted background recording:** Blocked by Android 14/15/16+ `while-in-use` rules. Mitigation: explicit user-initiated recording from visible app or visible IME only.
- **Impossibility #2 — Guaranteeing per-module OS network isolation inside a single APK with `INTERNET`:** Android grants `INTERNET` per UID/APK. Mitigation: code-level isolation + CI import/dependency audit + optional zero-`INTERNET` sideload-import build variant (to confirm in Phase 2).
- **Risk #3 — Code-switching (Hinglish / Gujlish) accuracy:** Unverified until benchmarked on a licensed corpus; users must be told honestly where models excel vs struggle.
- **Risk #4 — CI-only debugging overhead:** Compose visual tweaks and IME layout edge cases iterate slower without a local emulator. Mitigation: Compose previews/snapshot/Robolectric checks + clean modular architecture + targeted CI emulator jobs.
