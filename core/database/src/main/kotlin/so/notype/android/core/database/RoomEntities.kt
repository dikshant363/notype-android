package so.notype.android.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local transcript history record. Intentionally omits raw audio paths, screenshots,
 * window titles, and prompts (`ARCHITECTURE.md` §7 & `PRIVACY.md`).
 */
@Entity(tableName = "transcript_history")
data class TranscriptHistoryEntity(
    @PrimaryKey val id: String,
    val createdAtEpochMs: Long,
    val rawTranscript: String,
    val finalTranscript: String,
    val languageMode: String,
    val scriptMode: String,
    val cleanupMode: String,
    val modelId: String,
    val engineId: String,
    val durationMs: Long,
    val status: String,
)

@Entity(tableName = "dictionaries")
data class DictionaryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val isDefault: Boolean,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "vocabulary_entries")
data class VocabularyEntryEntity(
    @PrimaryKey val id: String,
    val dictionaryId: String,
    val spokenVariant: String?,
    val preferredText: String,
    val languageCode: String,
    val caseSensitive: Boolean,
    val pronunciationHint: String?,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "installed_models")
data class InstalledModelEntity(
    @PrimaryKey val modelId: String,
    val version: String,
    val installedAtEpochMs: Long,
    val diskBytes: Long,
    val manifestSha256: String,
    val verificationStatus: String,
)
