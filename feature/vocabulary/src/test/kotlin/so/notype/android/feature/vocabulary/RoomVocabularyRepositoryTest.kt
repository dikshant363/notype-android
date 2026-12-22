package so.notype.android.feature.vocabulary

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import so.notype.android.core.database.DictionaryEntity
import so.notype.android.core.database.VocabularyDao
import so.notype.android.core.database.VocabularyEntryEntity
import so.notype.android.core.text.VocabularyEntry

private class FakeVocabularyDao : VocabularyDao {
    private val dictionaries = MutableStateFlow<List<DictionaryEntity>>(emptyList())
    private val entries = MutableStateFlow<List<VocabularyEntryEntity>>(emptyList())

    override fun observeDictionaries(): Flow<List<DictionaryEntity>> = dictionaries

    override suspend fun upsertDictionary(dictionary: DictionaryEntity) {
        dictionaries.update { list -> list.filterNot { it.id == dictionary.id } + dictionary }
    }

    override fun observeAllEntries(): Flow<List<VocabularyEntryEntity>> = entries

    override fun observeEntries(dictionaryId: String): Flow<List<VocabularyEntryEntity>> =
        entries.map { list -> list.filter { it.dictionaryId == dictionaryId } }

    override suspend fun upsertEntry(entry: VocabularyEntryEntity) {
        entries.update { list -> list.filterNot { it.id == entry.id } + entry }
    }

    override suspend fun deleteEntry(id: String) {
        entries.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun deleteEntriesForDictionary(dictionaryId: String) {
        entries.update { list -> list.filterNot { it.dictionaryId == dictionaryId } }
    }

    override suspend fun deleteAllEntries() {
        entries.value = emptyList()
    }

    override suspend fun deleteCustomDictionaries() {
        dictionaries.update { list -> list.filter { it.isDefault } }
    }

    fun snapshotEntries(): List<VocabularyEntryEntity> = entries.value
    fun snapshotDictionaries(): List<DictionaryEntity> = dictionaries.value
}

@OptIn(ExperimentalCoroutinesApi::class)
class RoomVocabularyRepositoryTest {

    @Test
    fun persistsAddUpdateRemoveAndDeleteAllToDao() = runTest {
        val dao = FakeVocabularyDao()
        val repoScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = RoomVocabularyRepository(dao, repoScope) { 1_000L }
        repoScope.advanceUntilIdle()

        assertTrue(repo.addEntry("NoType", spokenVariant = "no type", languageCode = "en"))
        repoScope.advanceUntilIdle()
        assertEquals(1, dao.snapshotEntries().size)
        assertEquals("NoType", dao.snapshotEntries().first().preferredText)

        val added = repo.state.value.activeEntries.first()
        assertTrue(repo.updateEntry(added.copy(preferredText = "NoType Android")))
        repoScope.advanceUntilIdle()
        assertEquals("NoType Android", dao.snapshotEntries().first().preferredText)

        val workDict = repo.addDictionary("Work", "Engineering terms")
        assertNotNull(workDict)
        repoScope.advanceUntilIdle()
        assertEquals(2, dao.snapshotDictionaries().size)

        val imported = repo.replaceEntriesForImport(
            listOf(VocabularyEntry("imp-1", preferredText = "ગુજરાતી", spokenVariant = "gujrati", languageCode = "gu")),
        )
        repoScope.advanceUntilIdle()
        assertEquals(1, imported)
        assertEquals(2, dao.snapshotEntries().size)

        repo.deleteAll()
        repoScope.advanceUntilIdle()
        assertTrue(dao.snapshotEntries().isEmpty())
        assertEquals(1, dao.snapshotDictionaries().size)
        assertTrue(dao.snapshotDictionaries().first().isDefault)
    }
}
