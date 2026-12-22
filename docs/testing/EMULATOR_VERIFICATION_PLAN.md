# Headless CI Emulator Verification Plan — NoType Android

> **Scope Disclaimer:** Any result produced by a GitHub Actions `ubuntu-latest` emulator is strictly **emulator verification (`x86_64`)** — **NOT** universal Android device compatibility, **NOT** ARM64 inference performance, and **NOT** physical-phone microphone/thermal verification.

---

## 1. Why CI Emulator Is Deferred to a Dedicated Opt-In Workflow

- Standard push CI (`.github/workflows/android-ci.yml`) currently runs in ~3–6 minutes without KVM emulator boot overhead.
- Running Android emulators reliably on GitHub Actions requires enabling KVM permissions on `ubuntu-latest` runners and adds ~5–12 minutes per matrix entry.
- Recommended workflow: a separate manually triggered (`workflow_dispatch`) or nightly `.github/workflows/android-emulator.yml` job using `x86_64` `google_apis` system images (`API 34` and `API 35`/`36`).

---

## 2. Planned Emulator Test Matrix

| Check | Flavors | API Target (`x86_64`) | Expected Outcome | Status |
|---|---|---|---|---|
| App launch & Onboarding → Dashboard navigation | `standard`, `offlineOnly` | API 34, API 35 | No crash; honest "Setup Needed" / no fake model | **NOT RUN** |
| `offlineOnly` airplane mode (`svc wifi disable && svc data disable`) | `offlineOnly` | API 35 | All screens, settings, history, vocabulary work without network | **NOT RUN** |
| Room DB persistence, search, retention prune & Delete All | `offlineOnly` | API 35 | Rows persist across process kill; Delete All empties tables | **NOT RUN** |
| Room migration (`MigrationTestHelper`, when `v2` exists) | `:core:database` | API 34 | Schema matches exported JSON without data loss | **NOT RUN** (only `v1` exists) |
| DataStore preferences persistence & `resetAll()` | `offlineOnly` | API 35 | Defaults restored after reset | **NOT RUN** |
| `KeystoreCrypto` encrypt/decrypt round-trip & tamper rejection | `:core:security` | API 34 | Round-trip matches; modified ciphertext throws AEAD error | **NOT RUN** |
| `NotypeInputMethodService` enable, input view render, password-field guard | `offlineOnly` | API 35 | No crash; no history saved for password/OTP `EditorInfo` | **NOT RUN** |
| `sherpa-onnx` JNI load check (`System.loadLibrary`) on `x86_64` | `standard`, `offlineOnly` | API 35 | Native libraries load cleanly with zero `UnsatisfiedLinkError` | **NOT RUN** |
| Accessibility contrast, TalkBack semantics & dynamic type (`font_scale 1.3`) | `offlineOnly` | API 35 | No clipped primary controls | **NOT RUN** |

---

## 3. Prerequisites Before Enabling the Workflow

1. Add `androidx.test:runner`, `androidx.test.ext:junit`, `androidx.room:room-testing`, and `androidx.compose.ui:ui-test-junit4` strictly under `androidTestImplementation` (updating `THIRD_PARTY_NOTICES.md`).
2. Add synthetic Compose / Room / Keystore instrumentation tests under `androidTest/`.
3. Require explicit user approval before activating emulator CI minutes or claiming any runtime verification PASS.
