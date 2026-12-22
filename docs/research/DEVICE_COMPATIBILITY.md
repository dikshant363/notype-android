# Device Compatibility & Capability Strategy — NoType Android

**Phase:** 1 — Reuse Research and Feasibility
**Date:** 2026-12-22

---

## 1. Minimum Android API & Target SDK Strategy

| Parameter | Preliminary Recommendation | Rationale (to finalize in Phase 2/3) |
|---|---|---|
| `minSdk` | **API 26 (Android 8.0)** *(evaluate API 24 vs 26 in Phase 3 against exact `sherpa-onnx` AAR & Jetpack Compose compatibility)* | Covers modern Android devices while enabling clean `AudioFormat` APIs, notification channels (required for foreground microphone service), `java.time` without core-library desugaring friction, and reliable `Android Keystore` support. Final choice must be verified against the pinned `sherpa-onnx` AAR `minSdkVersion` in Phase 3. |
| `targetSdk` / `compileSdk` | **API 35 or 36** *(latest stable Android SDK available on GitHub Actions `ubuntu-latest` in Phase 3)* | Required for modern Play Store / Android 15+ compliance, including explicit `FOREGROUND_SERVICE_MICROPHONE` declarations and 16 KB memory page-size compatibility. |

---

## 2. Native ABI Strategy

| ABI | Priority | Role | Notes |
|---|---|---|---|
| **`arm64-v8a`** | **PRIMARY (Required)** | Standard 64-bit ARM phones (vast majority of active Android devices) | Best SIMD (`NEON`, dotprod/i8mm where available) performance. Primary target for real device testing & benchmarks. Must satisfy **16 KB page-size alignment**. |
| **`x86_64`** | **DEV / CI (Required in debug/CI builds)** | GitHub Actions `ubuntu-latest` KVM emulator & desktop emulators | **Not** representative of ARM64 phone speed, RAM bandwidth, or thermals. Consider excluding from release universal splits (or shipping per-ABI split APKs) to cut release APK size. |
| **`armeabi-v7a`** | **OPTIONAL / EVALUATE IN PHASE 3** | Older 32-bit ARM budget devices | `sherpa-onnx` supports `armeabi-v7a`, **but** 32-bit process virtual address space (~2–3 GB max) severely restricts larger INT8 ASR models and rules out local LLMs. Keep only if tested models fit safely within 32-bit limits and APK size remains acceptable. |
| **`x86`** | **DROP (Not needed)** | Legacy 32-bit x86 emulators/devices | Negligible modern user base; adds unnecessary native binary bloat. |

**Compiler flags rule:** Do **not** hardcode CPU-specific flags (like `-march=armv8.4-a+dotprod` or `-mfpu=neon-fp16`) that crash older `arm64-v8a` phones with `SIGILL`. Let `sherpa-onnx` / NDK runtime dispatch handle optional SIMD instructions safely.

---

## 3. 16 KB Memory Page Size Compliance (Android 15+ / Google Play)

- **Deadline:** Google Play mandates 16 KB page-size compatibility for apps targeting API 35+ starting **February 1, 2027**.
- **Requirements:**
  1. AGP `>= 8.5.1` (uncompressed `.so` zip alignment).
  2. NDK `>= r28` (if building native C/C++ via CMake) or `-Wl,-z,max-page-size=16384`.
  3. Prebuilt `sherpa-onnx` AAR (`v1.12.10+` / `v2.x`, after PR #2520) verified directly on CI output APK.
  4. Automated CI check inspecting ELF `LOAD` segment alignments (`>= 16384` / `0x4000`) of every bundled `.so` in both Debug and Release APKs.

---

## 4. Capability-Aware Model Profiles

Because RAM, storage, and CPU vary drastically across Android phones, NoType Android will detect hardware capabilities at runtime (`ActivityManager.MemoryInfo`, `StatFs`, `Build.SUPPORTED_ABIS`, `Runtime.getRuntime().availableProcessors()`) and recommend (never silently force-download) a profile:

| Profile | Typical Device Class | Recommended ASR Profile | Optional Local LLM | Status / Benchmarks |
|---|---|---|---|---|
| **Low-Memory** | `<= 4 GB` RAM (or `armeabi-v7a`) | Smallest INT8 streaming English model, Dolphin-Base INT8 (~100–120 MB) or IndicConformer-Large INT8 (~132–190 MB) loaded lazily one language at a time; auto-unload on idle/IME hide | **DISABLED / Not recommended** | Peak RAM & RTF: `UNKNOWN` |
| **Balanced (Default)** | `6–8 GB` RAM, `arm64-v8a` | INT8 Zipformer EN + IndicConformer-Large INT8 (`hi`, `gu`) or Dolphin-Small INT8 (~239 MB); Silero VAD enabled | **Optional / Opt-in caution** (only ultra-small `< 1B` quantized models after memory check) | Peak RAM & RTF: `UNKNOWN` |
| **High-Performance** | `12+ GB` RAM, `arm64-v8a` flagship | User choice of IndicConformer-Large, Dolphin-Small, or Whisper-Small/Medium INT8 (for testing code-switching quality) | **Optional / Opt-in** (never loaded simultaneously with large ASR unless free RAM passes safety threshold) | Peak RAM & RTF: `UNKNOWN` |

> **Important:** Exact RAM thresholds will be tuned using actual measured PSS/RSS memory from the Phase 12 benchmark plan — not guessed constants.

---

## 5. Storage Headroom Guidelines (Model Packs)

- Keep models outside the APK in app-internal storage (`context.filesDir/models/<modelId>/<version>/`) so uninstall cleans up cleanly and other apps cannot tamper with verified weights.
- Require free disk headroom **>= 2.2 × compressed archive size** during atomic download + extraction + SHA-256 verification before promoting a model to `INSTALLED`.
- Show exact disk usage per model and allow one-tap deletion in Model Manager.

---

## 6. Compatibility Testing Matrix (Honest Current Status)

| Target | Planned Verification Method | Current Status |
|---|---|---|
| `x86_64` API 34/35 emulator | GitHub Actions `ubuntu-latest` + KVM (`reactivecircus/android-emulator-runner`) | **NOT TESTED** (Phase 3/12) |
| `arm64-v8a` low/mid/high physical phones | Manual developer QA + benchmark protocol (`ASR_COMPARISON.md` §4) | **NOT TESTED** (physical device testing prohibited automatically) |
| `arm64-v8a` 16 KB page-size environment | CI ELF alignment check + API 35 16 KB emulator image where available | **NOT TESTED** (Phase 3/12) |
| `armeabi-v7a` legacy device | Evaluate need & compile check only if enabled | **NOT TESTED** |
