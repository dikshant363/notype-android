# Phase 13 — CI and Release Preparation Report (`docs/release/`)

**Status:** COMPLETE — **GREEN on GitHub Actions CI (`ubuntu-latest`)** (final alpha preparation complete; awaiting explicit user decision before any merge, tag, or release)
**Date:** 2026-12-22
**Repository:** `https://github.com/dikshant363/notype-android`
**Branch:** `feature/android-native-offline` (HEAD pushed: `9b6ddef`)
**Local Tools Installed:** **NONE**
**Merged to `main` / Tagged / Published:** **NO**

---

## 1. Objective

Prepare the repository and GitHub Actions CI for honest alpha release readiness: enable per-ABI split APKs (`arm64-v8a`, `x86_64`) + universal fallback, upgrade GitHub Actions from `@v4` to `@v5`, add automated keystore-tracking and runtime dependency/license hygiene audits, refresh `THIRD_PARTY_NOTICES.md`, and produce release checklist, changelog, and signing documentation — **without** committing signing keys, pushing to `main`, tagging, or publishing releases.

## 2. Commits Pushed to `origin/feature/android-native-offline`

- `4e9a9b8` — `docs: add Phase 12 completion report and update task tracker`
- `9b6ddef` — `ci,release: Phase 13 ABI split APKs, Actions v5, dependency/keystore audit, and release docs`

## 3. Implemented Deliverables

- **Per-ABI Split APKs ([app/build.gradle.kts](../../app/build.gradle.kts)):** Replaced `defaultConfig.ndk.abiFilters` with `splits.abi` (`arm64-v8a`, `x86_64`, plus `isUniversalApk = true`).
- **CI Hardening ([.github/workflows/android-ci.yml](../../.github/workflows/android-ci.yml)):**
  - Upgraded `actions/checkout`, `actions/setup-java`, `gradle/actions/setup-gradle`, `actions/cache`, and `actions/upload-artifact` from `@v4` to `@v5`.
  - Added `Verify no signing credentials committed to Git` (`*.jks`, `*.keystore`, `*.p12`, `*.pfx`, `local.properties`).
  - Added `Export and audit runtime dependency graphs` saving `dependencies-standard.txt` & `dependencies-offlineOnly.txt` into `artifacts/reports/` and rejecting copyleft/non-OSI (`sayboard`, `futo`, `gpl`) and cloud/HTTP/analytics/telemetry SDKs in `offlineOnly`.
  - Added `artifacts/reports/**` to the reports artifact upload.
- **License & Attribution ([THIRD_PARTY_NOTICES.md](../../THIRD_PARTY_NOTICES.md)):** Updated dependency section headers and clearly separated bundled dependencies from unbundled catalogue/deferred items.
- **Release Documentation (`docs/release/`):**
  - [RELEASE_CHECKLIST.md](../release/RELEASE_CHECKLIST.md)
  - [CHANGELOG.md](../release/CHANGELOG.md)
  - [SIGNING_AND_DISTRIBUTION.md](../release/SIGNING_AND_DISTRIBUTION.md)

## 4. Verified GitHub Actions CI Evidence

- **Passing Run (`51110238832` on `9b6ddef`):** https://github.com/dikshant363/notype-android/actions/runs/51110238832 — **`success` in 3m 10s**

| Check | Status | Evidence |
|---|---|---|
| `sherpa-onnx-2.0.4.aar` SHA-256 verification | **PASS** | `PASS: sherpa-onnx-2.0.4.aar SHA-256 verified.` |
| Unit tests (all 14 tasks across 12 modules, incl. both `:app` flavors) | **PASS** | `BUILD SUCCESSFUL in 26s` |
| Android Lint (`lintStandardDebug`, `lintOfflineOnlyDebug`) | **PASS** | `BUILD SUCCESSFUL in 37s` |
| APK Assembly (12 APKs: 3 splits × 2 flavors × 2 build types) | **PASS** | `BUILD SUCCESSFUL in 40s` |
| `offlineOnly` zero-`INTERNET`, `allowBackup="false"`, IME manifest, HTTP/source isolation | **PASS** | All verified in CI |
| No keystores / `local.properties` tracked in Git | **PASS** | Verified in CI |
| Runtime dependency graph export & copyleft/cloud/telemetry audit | **PASS** | Verified in CI |
| 16 KB ELF page-size alignment (all 64-bit `.so` files across all 6 debug APKs) | **PASS** | **48 / 48 `.so` entries** (`PT_LOAD min p_align=16384`) |
| APK artifact upload (`notype-android-apks-9b6ddef...`) | **PASS** | 12 APKs uploaded (`491,426,925` bytes zip) |
| Report/schema/dependency artifact upload (`notype-android-reports-9b6ddef...`) | **PASS** | `105` files uploaded (`176,156` bytes zip) |

### Exact Verified APK Sizes (CI Artifacts)

| Variant | `arm64-v8a` | `x86_64` | `universal` |
|---|---|---|---|
| `standard` unsigned release | **45M** | **49M** | **151M** |
| `offlineOnly` unsigned release | **45M** | **49M** | **151M** |
| `standard` debug | **49M** | **53M** | **155M** |
| `offlineOnly` debug | **49M** | **53M** | **155M** |

> **Honest Finding — Universal APK Size:** Removing `defaultConfig.ndk.abiFilters` (required by AGP when enabling `splits.abi`) caused the `universal` APKs to bundle extra ABIs from `sherpa-onnx-2.0.4.aar` (growing from `85M–89M` to `151M–155M` and raising the CI artifact zip to `491 MB`). The targeted `arm64-v8a` phone APKs were nearly **halved** (`85M → 45M`). Setting `isUniversalApk = false` or adding ABI `packaging.jniLibs.excludes` in a future follow-up will trim CI storage if universal APKs are not needed.

### Remaining CI Annotation
- 4 of 5 actions are clean on Node 24. Only `actions/upload-artifact@v5` still emitted the Node.js 20 deprecation notice (can be bumped to `v6`/`v7` in a future CI maintenance commit).

## 5. Honest Status of Unverified / Follow-Up Items

This repository is now a complete, CI-verified, native Kotlin/Compose/IME **alpha source project** (`0.1.0-alpha.1`). Per the Definition of Done, it is **NOT** yet production-complete until the following are completed and authorized:
1. Pin verified SHA-256 checksums and URLs for EN / HI / GU / Hinglish model packs in `ModelCatalogue` (currently fail-closed `CHECKSUM_PENDING`).
2. Wire live dictation persistence to `TranscriptHistoryDao` (gated by `RetentionPolicy` + `EditorInputPolicy`) and swap `InMemoryVocabularyRepository` to Room-backed `VocabularyDao`.
3. Run emulator instrumentation & airplane-mode E2E tests (`docs/testing/EMULATOR_VERIFICATION_PLAN.md`) and physical ARM64 Android phone testing (`NOT TESTED`).
4. Measure real WER / CER / RTF / cold-load / RAM benchmarks (`UNKNOWN` in `docs/testing/BENCHMARK_CORPUS.md`).
5. Configure offline release signing outside Git (`docs/release/SIGNING_AND_DISTRIBUTION.md`) and verify R8 keep rules before enabling `isMinifyEnabled = true`.

## 6. Final Gate

STOP — awaiting explicit user authorization before committing `docs/reports/PHASE_13_REPORT.md` + `TASKS.md`, opening a PR, merging to `main`, tagging a release, or starting any follow-up work (e.g., pinning real model hashes, wiring Room-backed vocabulary/history auto-save, disabling `isUniversalApk`, bumping `upload-artifact`, or running opt-in emulator CI).
