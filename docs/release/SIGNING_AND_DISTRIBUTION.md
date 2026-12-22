# Signing & Distribution Guide — NoType Android

**CRITICAL:** Never commit `.jks`, `.keystore`, `.p12`, `.pfx`, keystore passwords, or `local.properties` into Git. GitHub Actions CI enforces this check on every run.

---

## 1. Distribution Flavors & ABI Splits

| Flavor | Application ID | Network Permission | Intended Distribution |
|---|---|---|---|
| `standard` | `so.notype.android` | `INTERNET` isolated strictly to `:feature:models` HTTPS model pack downloads | Direct APK / optional GitHub Release / store |
| `offlineOnly` | `so.notype.android.offline` | **NONE** (verified on merged manifest in CI) | Maximum-privacy builds; SAF local model import only (e.g., F-Droid-style users) |

Each flavor builds three APKs per build type (`debug` and `release`):
- `arm64-v8a` — recommended for modern Android phones (smallest install size).
- `x86_64` — recommended for Android emulators and x86_64 devices.
- `universal` — fallback containing both ABIs.

---

## 2. Creating a Local Release Keystore (Developer-Only)

Generate the upload/release keystore strictly **outside** the repository directory (and back it up safely offline):

```bash
keytool -genkeypair -v \
  -keystore "$HOME/.android-keys/notype-release.jks" \
  -alias notype-release \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

Never copy this file into the repo or share it in chat/issues/PRs.

---

## 3. Signing via GitHub Actions Secrets (When Approved)

When ready for signed release builds (explicit user authorization required), store these as encrypted **GitHub Repository Secrets** (never in workflow YAML):
- `NOTYPE_KEYSTORE_BASE64` — `base64` of the `.jks` file
- `NOTYPE_KEYSTORE_PASSWORD`
- `NOTYPE_KEY_ALIAS`
- `NOTYPE_KEY_PASSWORD`

Keep the default CI workflow (`android-ci.yml`) producing **unsigned** release APKs for pull requests and untrusted branches so signing secrets are never exposed on PR builds.

---

## 4. Publishing Policy

- Do not enable Google Play upload, F-Droid metadata submission, or GitHub Releases publication without:
  1. Completed [RELEASE_CHECKLIST.md](RELEASE_CHECKLIST.md) gates.
  2. Explicit written authorization from the repository owner.
