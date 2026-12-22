# Room Schema Export & Migration Plan — NoType Android

**Database:** `notype_offline.db` (`so.notype.android.core.database.NotypeDatabase`)
**Current Version:** `1` (`SCHEMA_VERSION = 1`)
**Schema Export:** `exportSchema = true` (KSP arg `room.schemaLocation = "$projectDir/schemas"`)

---

## 1. Current Tables (`v1`)

1. `transcript_history` — local transcript text, language/script/cleanup modes, model/engine IDs, duration, status. **Intentionally excludes** raw audio paths, screenshots, window titles, prompts, clipboard content, and password text (enforced by `DatabaseSchemaContractTest`).
2. `dictionaries` — user-defined dictionary profiles (`isDefault` marks the built-in profile).
3. `vocabulary_entries` — per-dictionary spoken variant, preferred replacement, language code, case sensitivity, optional hint.
4. `installed_models` — on-disk verified model pack metadata (`modelId`, `version`, `installedAtEpochMs`, `diskBytes`, `manifestSha256`, `verificationStatus`).

---

## 2. Exported Schema Artifact Policy

- Starting in Phase 12, CI runs KSP with `exportSchema = true` and uploads `core/database/schemas/**` in the `notype-android-reports-<sha>` artifact.
- Before bumping `SCHEMA_VERSION` from `1` to `2`:
  1. Download and commit `core/database/schemas/so.notype.android.core.database.NotypeDatabase/1.json` as the immutable baseline.
  2. Never overwrite historical version JSON files.

---

## 3. Migration Rules (No Destructive Fallbacks)

- **Forbidden:** `.fallbackToDestructiveMigration()` on user history or custom vocabulary tables.
- Every bump `N → N+1` MUST:
  1. Add a tested `Migration(N, N + 1)` object to `NotypeDatabase.MIGRATIONS`.
  2. Keep `DatabaseSchemaContractTest` invariant (`MIGRATIONS.size == SCHEMA_VERSION - 1`) passing.
  3. Add an `androidTest` using `androidx.room.testing.MigrationTestHelper` that creates the DB at schema `N`, inserts realistic EN / HI (Devanagari) / GU (Gujarati) / Hinglish rows, executes `runMigrationsAndValidate(DB, N + 1, true, MIGRATION_N_N1)`, and asserts all rows and Unicode characters survive intact.
  4. Preserve `android:allowBackup="false"` so migrated local data is never uploaded to cloud backup.

---

## 4. Known Follow-Up Wiring

- Live dictation auto-persistence into `TranscriptHistoryDao` (gated strictly by `RetentionPolicy.savesHistory` and `EditorInputPolicy`) is **not yet wired**.
- `VocabularyRepository` is currently `InMemoryVocabularyRepository`; swapping it to a Room-backed repository using `VocabularyDao` is tracked as a follow-up item.
