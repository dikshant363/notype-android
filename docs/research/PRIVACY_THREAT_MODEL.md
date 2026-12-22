# Privacy & Security Threat Model — NoType Android

**Phase:** 1 — Reuse Research and Feasibility
**Date:** 2026-12-22
**Core Invariant:** Audio and dictated text **never** leave the device. Zero cloud ASR, zero cloud LLM, zero API keys, zero analytics, zero ads, zero telemetry.

---

## 1. Protected Assets

1. **Raw microphone audio (PCM buffers)** — transient, sensitive biometric/content data.
2. **Draft & final transcripts** — potentially passwords, messages, emails, financial or medical notes.
3. **Custom vocabulary & history database** — reveals user's contacts, projects, terminology, and past speech.
4. **Downloaded model weights & checksum manifests** — integrity-critical executable-adjacent assets (malformed ONNX/GGUF files could exploit parser bugs).
5. **User preferences & keystore-wrapped keys** (if local DB/export encryption is enabled).

---

## 2. Trust Boundaries

```text
[Microphone / AudioRecord]
        │  (explicit user action + visible UI + RECORD_AUDIO)
        ▼
[Offline Audio & ASR Boundary — ZERO NETWORK CODE]
  :core:audio ──► :core:asr (sherpa-onnx + Silero VAD) ──► :core:text
        │                                                       │
        ▼                                                       ▼
[Zero persistent raw audio by default]             [InputConnection / Room DB / UI]
                                                    (no password-field persistence)

[Separate Model Acquisition Boundary — ONLY component with HTTP client]
  :feature:models ──► HTTPS download ──► SHA-256 verify ──► atomic rename ──► filesDir/models/
```

> **Android platform caveat (honest disclosure):** Android grants `android.permission.INTERNET` to the entire APK, not per Gradle module. Therefore, strict isolation is enforced by (a) restricting HTTP libraries exclusively to `:feature:models`, (b) automated CI dependency/import audits, and (c) evaluating an optional `offlineOnly` build flavor with **no `INTERNET` permission** (manual SAF local import only) in Phase 2.

---

## 3. Threats & Concrete Mitigations

| # | Threat | Severity | Concrete Mitigation Plan |
|---|---|---|---|
| T1 | **Accidental cloud fallback / hidden telemetry** | CRITICAL | Zero cloud SDKs, zero analytics/crash-reporting libraries (no Firebase/Sentry/Play Analytics). Enforce via Gradle dependency allowlist/audit in CI. Reject Android `SpeechRecognizer` as default/offline engine. |
| T2 | **Microphone recording without user intent / background eavesdropping** | CRITICAL | No auto-start on boot, focus change, or IME open. Require explicit tap/hold on visible UI or keyboard. Comply with Android 14/15/16+ `FOREGROUND_SERVICE_MICROPHONE` while-in-use rules. Stop capture immediately on `onFinishInputView`, screen off, or cancellation. Show persistent active recording indicator. |
| T3 | **Password / sensitive field dictation & leakage** | HIGH | Inspect `EditorInfo.inputType` for password/PIN/OTP variations; block automatic persistence/history recording and warn/disable mic in password fields. Respect `IME_FLAG_NO_PERSONALIZED_LEARNING` (never write to history or vocabulary automatically). |
| T4 | **Tampered / corrupted / spoofed model files** | HIGH | Never load unverified files. Pin exact model download URLs + expected **SHA-256** checksums in a curated manifest. Stream to temporary `.part` file, verify hash **before** extracting/moving atomically into app-private `context.filesDir/models/`. Reject path traversal (`..`, symlinks, absolute paths) during archive extraction (Zip Slip protection). |
| T5 | **Transcript / audio leakage via logs or crash reports** | HIGH | Strict ban on logging raw PCM, partial/final transcripts, clipboard contents, vocabulary terms, or file paths containing user text (even in debug builds by default; synthetic markers only in tests). Enforce with code review + lint/grep check in CI. |
| T6 | **Backup / extraction of private history DB** | MEDIUM | Configure `android:allowBackup="false"` and explicit `dataExtractionRules` / `fullBackupContent` excluding Room DB, DataStore prefs, and models so cloud Auto Backup cannot silently upload transcripts to Google Drive! |
| T7 | **Wrong-field text insertion / clipboard exposure** | MEDIUM | Track editor/session identity; if `InputConnection` changes or closes during transcription, hold result in memory for **Paste Again** rather than committing into a newly opened app. Avoid writing transcripts to the global Android clipboard automatically unless the user taps Copy. |
| T8 | **Untrusted ASR / LLM output interpreted as commands or markup** | MEDIUM | Treat all transcripts and model outputs strictly as plain untrusted text. Never render transcripts as HTML/WebView/Markdown with executable links. Preserve `echoesPrompt` / `appearsToHaveExecutedInstruction` guards from upstream `TranscriptTextCore.swift`. |
| T9 | **Malicious dictionary / vocabulary import** | LOW–MEDIUM | Parse imports strictly as size-bounded plain JSON/text with schema validation, length caps, and character sanitization; reject oversized files and binary payloads; never execute imported content. |
| T10 | **Disk exhaustion / DoS via large audio or failed downloads** | MEDIUM | Enforce maximum single-recording duration cap / streaming chunking, free-space check (`>= 2.2x` archive size) before download, atomic temp-file cleanup on cancellation/failure. |
| T11 | **Data retention / inability to delete user history** | MEDIUM | Default to zero raw audio persistence. User-configurable history retention (including "Do not save history" mode) and one-tap **Delete All History** / **Delete All Vocabulary** / **Reset All App Data**. |
| T12 | **Native parser vulnerability (`onnxruntime` / `llama.cpp`)** | MEDIUM | Keep `sherpa-onnx` and optional `llama.cpp` pinned to maintained releases, track security advisories via Dependabot/CI, load only SHA-256-verified models from curated sources (or explicit user-warning for custom local imports). |

---

## 4. Verification Plan (Privacy & Offline Assurance)

1. **Manifest audit in CI:** Dump merged `AndroidManifest.xml` for every build variant; fail if unexpected permissions appear (e.g., `READ_CONTACTS`, `ACCESS_FINE_LOCATION`, `READ_SMS`, `CAMERA`, `WRITE_EXTERNAL_STORAGE`, or `INTERNET` in any `offlineOnly` variant).
2. **Dependency/import audit in CI:** Fail if `:core:audio`, `:core:asr`, `:core:text`, `:feature:dictation`, `:feature:keyboard`, or `:core:database` reference HTTP clients (`okhttp`, `ktor`, `retrofit`, `HttpURLConnection`).
3. **Logging audit in CI:** Static check ensuring `Log.*` / `println` calls do not emit transcript/audio fields.
4. **Backup check:** Automated test/manifest check verifying `allowBackup="false"` and extraction exclusions.
5. **Archive extraction (Zip Slip) & checksum unit tests:** Test corrupt hash, truncated download, symlink/path-traversal tar/zip entries, and atomic rollback.
6. **Airplane-mode runtime test:** `NOT TESTED` (requires Android runtime/device — must be executed & recorded before any release sign-off).
