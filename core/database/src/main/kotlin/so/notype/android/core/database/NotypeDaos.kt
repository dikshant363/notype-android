package so.notype.android.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptHistoryDao {
    @Query("SELECT * FROM transcript_history ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<TranscriptHistoryEntity>>

    @Query(
        "SELECT * FROM transcript_history " +
            "WHERE finalTranscript LIKE '%' || :query || '%' OR rawTranscript LIKE '%' || :query || '%' " +
            "ORDER BY createdAtEpochMs DESC",
    )
    fun search(query: String): Flow<List<TranscriptHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TranscriptHistoryEntity)

    @Query("DELETE FROM transcript_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transcript_history WHERE createdAtEpochMs < :cutoffEpochMs")
    suspend fun deleteOlderThan(cutoffEpochMs: Long): Int

    @Query("DELETE FROM transcript_history")
    suspend fun deleteAll()
}

@Dao
interface VocabularyDao {
    @Query("SELECT * FROM dictionaries ORDER BY isDefault DESC, createdAtEpochMs ASC")
    fun observeDictionaries(): Flow<List<DictionaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDictionary(dictionary: DictionaryEntity)

    @Query("SELECT * FROM vocabulary_entries ORDER BY createdAtEpochMs ASC")
    fun observeAllEntries(): Flow<List<VocabularyEntryEntity>>

    @Query("SELECT * FROM vocabulary_entries WHERE dictionaryId = :dictionaryId ORDER BY createdAtEpochMs ASC")
    fun observeEntries(dictionaryId: String): Flow<List<VocabularyEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: VocabularyEntryEntity)

    @Query("DELETE FROM vocabulary_entries WHERE id = :id")
    suspend fun deleteEntry(id: String)

    @Query("DELETE FROM vocabulary_entries WHERE dictionaryId = :dictionaryId")
    suspend fun deleteEntriesForDictionary(dictionaryId: String)

    @Query("DELETE FROM vocabulary_entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM dictionaries WHERE isDefault = 0")
    suspend fun deleteCustomDictionaries()
}

@Dao
interface InstalledModelDao {
    @Query("SELECT * FROM installed_models ORDER BY installedAtEpochMs DESC")
    fun observeAll(): Flow<List<InstalledModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(model: InstalledModelEntity)

    @Query("DELETE FROM installed_models WHERE modelId = :modelId")
    suspend fun deleteById(modelId: String)

    @Query("DELETE FROM installed_models")
    suspend fun deleteAll()
}
