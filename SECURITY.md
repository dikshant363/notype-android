# Security Policy — NoType Android

**Status:** Phase 2 Baseline Specification
**Last Updated:** 2026-12-22

---

## 1. Core Security Guarantees (Design Invariants)

1. **Strictly Offline Inference:** Audio and dictated text are processed strictly on-device. No remote transcription, no remote LLM, no API keys, no network fallback, no analytics, no telemetry, and no advertising SDKs.
2. **Dual Flavor Network Boundary:**
   - **`standard` flavor:** Contains an HTTP client strictly inside `:feature:models` for explicitly user-triggered model-pack downloads over HTTPS. No other module may import HTTP/networking libraries.
   - **`offlineOnly` flavor:** Omits `android.permission.INTERNET` entirely from the merged manifest. Models are imported locally via Android Storage Access Framework (SAF).
3. **Verified Model Integrity:** Model packs are never loaded unless verified by **SHA-256** checksums before atomic installation into app-private storage (`context.filesDir/models/`). Archive extraction rejects path traversal (`..`), absolute paths, symlinks, and unexpected file counts/sizes (Zip Slip protection).
4. **Microphone Safety:** Recording never starts automatically on boot, app launch, or IME focus. Explicit user action on a visible screen or visible keyboard is required, complying with Android 14/15/16+ `FOREGROUND_SERVICE_MICROPHONE` while-in-use restrictions.
5. **Sensitive Input Protection:** Password/PIN/OTP fields (`EditorInfo.inputType`) and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields never record transcripts into history or vocabulary.
6. **No Content Logging:** Production and debug builds must never log raw audio, partial/final transcripts, vocabulary entries, clipboard data, or identifying paths.
7. **Cloud Backup Disabled:** `android:allowBackup="false"` and explicit `dataExtractionRules` prevent Android Auto Backup from uploading private transcripts or databases.
8. **Untrusted Output Handling:** All ASR and optional local LLM outputs are treated strictly as untrusted plain text — never executed, rendered as HTML/WebView, or allowed to silently alter meaning.
9. **No Secrets in Git:** Signing keystores (`*.jks`, `*.keystore`), `local.properties`, credentials, real voice recordings, real transcripts, and large model files are strictly prohibited in source control.

---

## 2. CI Security Controls (GitHub Actions)

Planned automated checks starting Phase 3–13:
- Merged `AndroidManifest.xml` permission audit (`offlineOnly` must have zero `INTERNET` permission).
- Module dependency/import audit preventing network libraries outside `:feature:models` (`standard`).
- Static log-statement hygiene check and whitespace/secret pattern scan.
- Dependency vulnerability analysis and license compliance report.
- Native `.so` **16 KB ELF page-size alignment** verification (Android 15+ / Google Play requirement).

---

## 3. Reporting a Vulnerability

Please **do not** open a public issue containing sensitive transcripts, audio, or exploit details. Report security issues privately to the repository maintainer via GitHub Private Vulnerability Reporting on `https://github.com/dikshant363/notype-android` (Security tab) once enabled, or contact the maintainer privately before public disclosure.
