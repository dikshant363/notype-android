# Phase 9 — Model Manager & Multilingual Support Report (`:feature:models`)

**Status:** COMPLETE — **GREEN on GitHub Actions CI (`ubuntu-latest`)** (awaiting user approval for Phase 10)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (HEAD pushed: `cf6a1f3`)
**Local Tools Installed:** **NONE**

---

## 1. Objective

Implement `:feature:models` with curated English / Hindi / Gujarati / Hinglish model catalogue metadata (honest `UNKNOWN` benchmarks and fail-closed `CHECKSUM_PENDING` until exact release checksums are pinned), device-capability profile matching, Zip-Slip & size-bounded archive extraction, atomic SHA-256-verified installation with `>= 2.2x` storage headroom, flavor-isolated `ModelPackTransport` (`standard` HTTPS-only vs `offlineOnly` zero networking), `ModelManagerScreen` + `LanguagesScreen` wired into the Dashboard, and security/integrity JVM unit tests — verified on GitHub Actions CI.

## 2. Commits Pushed to `origin/feature/android-native-offline`

- `570816a` — `Add Phase 8 completion report and update task tracker`
- `5d32c70` — `Implement Phase 9 model manager, Zip-Slip safe installer, and flavor transports`
- `cf6a1f3` — `Exclude build/ and libs/ from network API source audit grep` *(fixed CI audit step scanning `build/` binaries)*

## 3. Implemented Components (`:feature:models` & wiring)

- `ModelCatalogue.kt` — descriptors for `indicconformer-hi-large-int8` (`MIT`), `indicconformer-gu-large-int8` (`MIT`), `dolphin-base-ctc-multi-int8` (`Apache-2.0`), and `whisper-small-multi-int8` (`MIT`, multilingual/Hinglish); `DeviceCapabilityMatcher` (`LOW_MEMORY` / `BALANCED` / `HIGH_PERFORMANCE`). Unpinned URLs/checksums stay `null` and `benchmarkStatus = "UNKNOWN"` (zero fabricated hashes or numbers).
- `SafeArchiveExtractor.kt` — Zip-Slip (`..`, absolute paths, Windows drive letters, null bytes, canonical escape), entry count (`256`), and byte size (`2 GiB`) protected ZIP extractor.
- `ModelInstallPipeline.kt` — fail-closed atomic install state machine: rejects missing checksums, checks `>= 2.2x` disk headroom, verifies archive SHA-256 before extraction, extracts to `.staging/`, verifies per-file SHA-256 via `:core:asr`'s `ModelFileVerifier`, atomically renames into `models/<id>/<version>/`, reports installed strictly from disk, and supports clean removal.
- Flavor-isolated `ModelPackTransport.kt`:
  - `src/standard/...` — stdlib `HttpsURLConnection` (HTTPS-only, zero OkHttp/Retrofit deps, `.part` cleanup on failure/cancel, progress callback).
  - `src/offlineOnly/...` — zero networking imports or code.
- `ModelManagerScreens.kt` — `ModelManagerScreen` (real `ActivityManager.MemoryInfo` RAM + `Build.SUPPORTED_ABIS`) and `LanguagesScreen` (`EN` / `HI` / `GU` / `Hinglish` native script defaults), wired into `NotypeAppNavHost` & `DashboardScreen`.
- 3 JVM unit test suites: `SafeArchiveExtractorTest`, `ModelInstallPipelineTest`, `ModelCatalogueAndMatcherTest`.

## 4. Verified GitHub Actions CI Evidence

- **Initial Run (`51102139156`):** Unit tests, lint, 4 APKs, `offlineOnly` zero-`INTERNET`, `allowBackup="false"`, and IME manifest checks all passed; the new source-audit `grep` matched `build/` outputs because `--exclude-dir=build` was omitted (fixed in `cf6a1f3`).
- **Passing Run (`51103247410`):** https://github.com/dikshant363/notype-android/actions/runs/51103247410 — **`success` in 2m 4s**

| Check | Status | Evidence |
|---|---|---|
| `sherpa-onnx-2.0.4.aar` SHA-256 verification | **PASS** | Verified in CI |
| Unit tests (all 9 modules, both flavors of `:feature:models` & `:app`) | **PASS** | `BUILD SUCCESSFUL in 17s` |
| Android Lint (`lintStandardDebug`, `lintOfflineOnlyDebug`) | **PASS** | `BUILD SUCCESSFUL in 18s` |
| APK Assembly (4 variants) | **PASS** | `BUILD SUCCESSFUL in 23s` |
| `offlineOnly` zero-`INTERNET`, `allowBackup="false"`, IME manifest checks | **PASS** | All verified in CI |
| Zero HTTP deps & zero network APIs outside `standard` `:feature:models` | **PASS** | Source audit passed cleanly |
| 16 KB ELF page-size alignment (all 64-bit `.so` files) | **PASS** | **20 / 20 `.so` files** (`PT_LOAD min p_align=16384`) |
| Live pinned model archive downloads & on-device inference | **NOT TESTED** | Exact upstream model release hashes remain to be pinned before enabling downloads |

### Uploaded CI Artifacts
- `notype-android-apks-cf6a1f3cfaf431e2764041cff8e4979e82783470` (`161,020,479` bytes): `app-offlineOnly-debug.apk` (`88M`), `app-offlineOnly-release-unsigned.apk` (`84M`), `app-standard-debug.apk` (`88M`), `app-standard-release-unsigned.apk` (`84M`).
- `notype-android-reports-cf6a1f3cfaf431e2764041cff8e4979e82783470` (`127,353` bytes).

## 5. Next Phase Gate (Phase 10)

Awaiting explicit user approval to commit `docs/reports/PHASE_9_REPORT.md` + `TASKS.md`, proceed to **Phase 10 — Optional Local LLM** (feasibility-gated `LocalLlmPostProcessor` design/contract for `llama.cpp`, device-memory safety gate refusing low-memory phones, disabled-by-default preference, sanitized prompt templates adapted from upstream MIT rules without cloud assumptions, graceful no-LLM fallback to `DeterministicTextProcessor`, and unit tests — without pulling heavy `llama.cpp` native binaries until explicitly justified), and push `feature/android-native-offline` to verify on GitHub Actions CI.
