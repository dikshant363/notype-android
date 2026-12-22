# Release Checklist — NoType Android (`0.1.0-alpha.1`)

**Status:** Pre-release preparation only — **NO release tagged, NO APK signed, NO Play Store/GitHub Release published.**

---

## 1. Automated CI Gates (Current Branch)

- [x] `sherpa-onnx-2.0.4.aar` SHA-256 verified before build.
- [x] All JVM unit test suites pass across `core/*`, `feature/*`, and both `:app` flavors (`standard`, `offlineOnly`).
- [x] Android Lint passes on `standardDebug` and `offlineOnlyDebug`.
- [x] Per-ABI split APKs (`arm64-v8a`, `x86_64`) + universal APKs assemble for both flavors (unsigned release).
- [x] `offlineOnly` merged manifests omit `android.permission.INTERNET`.
- [x] All merged manifests declare `android:allowBackup="false"`.
- [x] IME declares `android:foregroundServiceType="microphone"` and `android.permission.BIND_INPUT_METHOD`.
- [x] No HTTP dependencies or forbidden network APIs outside `standard` `:feature:models`.
- [x] No signing keystores (`*.jks`, `*.keystore`, `*.p12`, `*.pfx`) or `local.properties` tracked in Git.
- [x] Runtime dependency graphs exported & audited (no copyleft/non-OSI/analytics/telemetry SDKs).
- [x] 16 KB ELF page-size alignment verified for all 64-bit native `.so` libraries (`PT_LOAD min p_align >= 16384`).
- [x] Room schema JSON exported (`exportSchema = true`) and uploaded in CI reports artifact.

---

## 2. Mandatory Pre-Public-Release Gates (NOT YET COMPLETE)

- [ ] **Pin real verified SHA-256 hashes & download URLs** for EN / HI / GU / Hinglish model packs in `ModelCatalogue` (currently fail-closed `CHECKSUM_PENDING`).
- [ ] **Wire live dictation persistence** to `TranscriptHistoryDao` (gated by `RetentionPolicy` and `EditorInputPolicy`) and swap `InMemoryVocabularyRepository` to Room-backed `VocabularyDao`.
- [ ] **Run airplane-mode E2E & IME verification** on emulator (`docs/testing/EMULATOR_VERIFICATION_PLAN.md`) AND representative physical Android phones (ARM64, Android 14/15/16+, 16 KB page-size kernel).
- [ ] **Measure real benchmarks** (WER/CER/RTF/RAM/cold load) per `docs/testing/BENCHMARK_CORPUS.md` and replace `UNKNOWN` entries.
- [ ] **Commit baseline Room `1.json` schema** before bumping `SCHEMA_VERSION` above `1`.
- [ ] **Verify third-party licenses** inside every distributed model archive + transitive dependency artifact (`artifacts/reports/dependencies-*.txt`).
- [ ] **Configure release signing** strictly outside Git (see [SIGNING_AND_DISTRIBUTION.md](SIGNING_AND_DISTRIBUTION.md)).
- [ ] **Enable R8 shrinking/obfuscation (`isMinifyEnabled = true`)** only after adding & testing ProGuard/R8 keep rules for `sherpa-onnx` JNI and Room entities.
- [ ] **Explicit user authorization** required before merging to `main`, tagging a release, publishing GitHub Releases, or submitting to Google Play / F-Droid.
