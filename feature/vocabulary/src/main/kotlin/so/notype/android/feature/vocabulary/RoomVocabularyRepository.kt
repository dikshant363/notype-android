package so.notype.android.feature.vocabulary

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import so.notype.android.core.database.DictionaryEntity
import so.notype.android.core.database.VocabularyDao
import so.notype.android.core.database.VocabularyEntryEntity
import so.notype.android.core.text.DictionaryProfile
import so.notype.android.core.text.VocabularyEntry
import java.util.UUID

/**
 * Room-backed [VocabularyRepository] that persists dictionaries and custom vocabulary
 * entries strictly on-device in SQLite while keeping synchronous [VocabularyRepository]
 * contracts intact for Compose UI and dictation.
 */
class RoomVocabularyRepository(
    private val vocabularyDao: VocabularyDao,
    private val scope: CoroutineScope,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) : VocabularyRepository {

    private val defaultDictionary = DictionaryProfile(
        id = VocabularyEntry.DEFAULT_DICTIONARY_ID,
        name = "Default",
        description = "Personal names and recurring terms",
        isDefault = true,
    )

    private val _state = MutableStateFlow(VocabularyState())
    override val state: StateFlow<VocabularyState> = _state.asStateFlow()

    init {
        scope.launch {
            vocabularyDao.upsertDictionary(defaultDictionary.toEntity(clockEpochMs()))
            combine(
                vocabularyDao.observeDictionaries(),
                vocabularyDao.observeAllEntries(),
            ) { dictionaries, entries ->
                val profiles = dictionaries
                    .map { it.toProfile() }
                    .ifEmpty { listOf(defaultDictionary) }
                val mappedEntries = entries.map { it.toDomain() }
                Pair(profiles, mappedEntries)
            }.collect { (profiles, mappedEntries) ->
                _state.update { current ->
                    val activeId = if (profiles.any { it.id == current.activeDictionaryId }) {
                        current.activeDictionaryId
                    } else {
                        profiles.first().id
                    }
                    current.copy(
                        dictionaries = profiles,
                        activeDictionaryId = activeId,
                        entries = mappedEntries,
                    )
                }
            }
        }
    }

    override fun addEntry(
        preferredText: String,
        spokenVariant: String?,
        languageCode: String,
        caseSensitive: Boolean,
        pronunciationHint: String?,
    ): Boolean {
        val cleanPreferred = InMemoryVocabularyRepository.sanitizeTerm(preferredText) ?: return false
        val cleanVariant = spokenVariant?.let(InMemoryVocabularyRepository::sanitizeTerm)
        val cleanHint = pronunciationHint?.let(InMemoryVocabularyRepository::sanitizeTerm)
        val cleanLang = InMemoryVocabularyRepository.normalizeLanguageCode(languageCode)

        val current = _state.value
        if (current.entries.size >= VocabularyCodec.MAX_ENTRIES) return false

        val entry = VocabularyEntry(
            id = UUID.randomUUID().toString(),
            dictionaryId = current.activeDictionaryId,
            preferredText = cleanPreferred,
            spokenVariant = cleanVariant,
            languageCode = cleanLang,
            caseSensitive = caseSensitive,
            pronunciationHint = cleanHint,
        )
        _state.update { it.copy(entries = it.entries + entry) }
        scope.launch { vocabularyDao.upsertEntry(entry.toEntity(clockEpochMs())) }
        return true
    }

    override fun updateEntry(entry: VocabularyEntry): Boolean {
        val cleanPreferred = InMemoryVocabularyRepository.sanitizeTerm(entry.preferredText) ?: return false
        val sanitized = entry.copy(
            preferredText = cleanPreferred,
            spokenVariant = entry.spokenVariant?.let(InMemoryVocabularyRepository::sanitizeTerm),
            pronunciationHint = entry.pronunciationHint?.let(InMemoryVocabularyRepository::sanitizeTerm),
            languageCode = InMemoryVocabularyRepository.normalizeLanguageCode(entry.languageCode),
        )
        if (_state.value.entries.none { it.id == sanitized.id }) return false
        _state.update { current ->
            current.copy(entries = current.entries.map { if (it.id == sanitized.id) sanitized else it })
        }
        scope.launch { vocabularyDao.upsertEntry(sanitized.toEntity(clockEpochMs())) }
        return true
    }

    override fun removeEntry(entryId: String) {
        _state.update { current ->
            current.copy(entries = current.entries.filterNot { it.id == entryId })
        }
        scope.launch { vocabularyDao.deleteEntry(entryId) }
    }

    override fun addDictionary(name: String, description: String): DictionaryProfile? {
        val cleanName = InMemoryVocabularyRepository.sanitizeTerm(name) ?: return null
        val profile = DictionaryProfile(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            description = InMemoryVocabularyRepository.sanitizeTerm(description).orEmpty(),
            isDefault = false,
        )
        _state.update { current ->
            current.copy(
                dictionaries = current.dictionaries + profile,
                activeDictionaryId = profile.id,
            )
        }
        scope.launch { vocabularyDao.upsertDictionary(profile.toEntity(clockEpochMs())) }
        return profile
    }

    override fun selectDictionary(dictionaryId: String) {
        _state.update { current ->
            if (current.dictionaries.any { it.id == dictionaryId }) {
                current.copy(activeDictionaryId = dictionaryId)
            } else {
                current
            }
        }
    }

    override fun replaceEntriesForImport(entries: List<VocabularyEntry>): Int {
        val targetDict = _state.value.activeDictionaryId
        val bounded = entries.take(VocabularyCodec.MAX_ENTRIES).mapNotNull { raw ->
            val cleanPreferred = InMemoryVocabularyRepository.sanitizeTerm(raw.preferredText) ?: return@mapNotNull null
            raw.copy(
                id = raw.id.ifBlank { UUID.randomUUID().toString() },
                dictionaryId = targetDict,
                preferredText = cleanPreferred,
                spokenVariant = raw.spokenVariant?.let(InMemoryVocabularyRepository::sanitizeTerm),
                pronunciationHint = raw.pronunciationHint?.let(InMemoryVocabularyRepository::sanitizeTerm),
                languageCode = InMemoryVocabularyRepository.normalizeLanguageCode(raw.languageCode),
            )
        }
        _state.update { current ->
            val remaining = current.entries.filterNot { it.dictionaryId == targetDict }
            current.copy(entries = (remaining + bounded).take(VocabularyCodec.MAX_ENTRIES))
        }
        scope.launch {
            vocabularyDao.deleteEntriesForDictionary(targetDict)
            val now = clockEpochMs()
            bounded.forEachIndexed { idx, entry ->
                vocabularyDao.upsertEntry(entry.toEntity(now + idx))
            }
        }
        return bounded.size
    }

    override fun deleteAll() {
        _state.value = VocabularyState(dictionaries = listOf(defaultDictionary))
        scope.launch {
            vocabularyDao.deleteAllEntries()
            vocabularyDao.deleteCustomDictionaries()
            vocabularyDao.upsertDictionary(defaultDictionary.toEntity(clockEpochMs()))
        }
    }

    private fun DictionaryProfile.toEntity(createdAtEpochMs: Long) = DictionaryEntity(
        id = id,
        name = name,
        description = description,
        isDefault = isDefault,
        createdAtEpochMs = createdAtEpochMs,
    )

    private fun DictionaryEntity.toProfile() = DictionaryProfile(
        id = id,
        name = name,
        description = description,
        isDefault = isDefault,
    )

    private fun VocabularyEntry.toEntity(createdAtEpochMs: Long) = VocabularyEntryEntity(
        id = id,
        dictionaryId = dictionaryId,
        spokenVariant = spokenVariant,
        preferredText = preferredText,
        languageCode = languageCode,
        caseSensitive = caseSensitive,
        pronunciationHint = pronunciationHint,
        createdAtEpochMs = createdAtEpochMs,
    )

    private fun VocabularyEntryEntity.toDomain() = VocabularyEntry(
        id = id,
        dictionaryId = dictionaryId,
        preferredText = preferredText,
        spokenVariant = spokenVariant,
        languageCode = languageCode,
        caseSensitive = caseSensitive,
        pronunciationHint = pronunciationHint,
    )
}
