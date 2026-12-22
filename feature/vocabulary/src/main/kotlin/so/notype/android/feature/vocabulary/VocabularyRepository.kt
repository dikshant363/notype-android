package so.notype.android.feature.vocabulary

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import so.notype.android.core.text.DictionaryProfile
import so.notype.android.core.text.VocabularyEntry
import java.util.UUID

data class VocabularyState(
    val dictionaries: List<DictionaryProfile> = listOf(
        DictionaryProfile(
            id = VocabularyEntry.DEFAULT_DICTIONARY_ID,
            name = "Default",
            description = "Personal names and recurring terms",
            isDefault = true,
        ),
    ),
    val activeDictionaryId: String = VocabularyEntry.DEFAULT_DICTIONARY_ID,
    val entries: List<VocabularyEntry> = emptyList(),
) {
    val activeEntries: List<VocabularyEntry>
        get() = entries.filter { it.dictionaryId == activeDictionaryId }
}

/**
 * Vocabulary management repository. Currently backed in-memory for Phase 8 and
 * designed to swap cleanly onto Room persistence in Phase 11 without changing UI contracts.
 */
interface VocabularyRepository {
    val state: StateFlow<VocabularyState>
    fun addEntry(
        preferredText: String,
        spokenVariant: String? = null,
        languageCode: String = VocabularyEntry.ANY_LANGUAGE,
        caseSensitive: Boolean = false,
        pronunciationHint: String? = null,
    ): Boolean
    fun updateEntry(entry: VocabularyEntry): Boolean
    fun removeEntry(entryId: String)
    fun addDictionary(name: String, description: String = ""): DictionaryProfile?
    fun selectDictionary(dictionaryId: String)
    fun replaceEntriesForImport(entries: List<VocabularyEntry>): Int
    fun deleteAll()
}

class InMemoryVocabularyRepository : VocabularyRepository {
    private val _state = MutableStateFlow(VocabularyState())
    override val state: StateFlow<VocabularyState> = _state.asStateFlow()

    override fun addEntry(
        preferredText: String,
        spokenVariant: String?,
        languageCode: String,
        caseSensitive: Boolean,
        pronunciationHint: String?,
    ): Boolean {
        val cleanPreferred = sanitizeTerm(preferredText) ?: return false
        val cleanVariant = spokenVariant?.let(::sanitizeTerm)
        val cleanHint = pronunciationHint?.let(::sanitizeTerm)
        val cleanLang = normalizeLanguageCode(languageCode)

        _state.update { current ->
            if (current.entries.size >= VocabularyCodec.MAX_ENTRIES) return@update current
            val entry = VocabularyEntry(
                id = UUID.randomUUID().toString(),
                dictionaryId = current.activeDictionaryId,
                preferredText = cleanPreferred,
                spokenVariant = cleanVariant,
                languageCode = cleanLang,
                caseSensitive = caseSensitive,
                pronunciationHint = cleanHint,
            )
            current.copy(entries = current.entries + entry)
        }
        return true
    }

    override fun updateEntry(entry: VocabularyEntry): Boolean {
        val cleanPreferred = sanitizeTerm(entry.preferredText) ?: return false
        val sanitized = entry.copy(
            preferredText = cleanPreferred,
            spokenVariant = entry.spokenVariant?.let(::sanitizeTerm),
            pronunciationHint = entry.pronunciationHint?.let(::sanitizeTerm),
            languageCode = normalizeLanguageCode(entry.languageCode),
        )
        var updated = false
        _state.update { current ->
            val list = current.entries.map { existing ->
                if (existing.id == sanitized.id) {
                    updated = true
                    sanitized
                } else {
                    existing
                }
            }
            current.copy(entries = list)
        }
        return updated
    }

    override fun removeEntry(entryId: String) {
        _state.update { current ->
            current.copy(entries = current.entries.filterNot { it.id == entryId })
        }
    }

    override fun addDictionary(name: String, description: String): DictionaryProfile? {
        val cleanName = sanitizeTerm(name) ?: return null
        val profile = DictionaryProfile(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            description = sanitizeTerm(description).orEmpty(),
            isDefault = false,
        )
        _state.update { current ->
            current.copy(
                dictionaries = current.dictionaries + profile,
                activeDictionaryId = profile.id,
            )
        }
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
            val cleanPreferred = sanitizeTerm(raw.preferredText) ?: return@mapNotNull null
            raw.copy(
                id = raw.id.ifBlank { UUID.randomUUID().toString() },
                dictionaryId = targetDict,
                preferredText = cleanPreferred,
                spokenVariant = raw.spokenVariant?.let(::sanitizeTerm),
                pronunciationHint = raw.pronunciationHint?.let(::sanitizeTerm),
                languageCode = normalizeLanguageCode(raw.languageCode),
            )
        }
        _state.update { current ->
            val remaining = current.entries.filterNot { it.dictionaryId == targetDict }
            current.copy(entries = (remaining + bounded).take(VocabularyCodec.MAX_ENTRIES))
        }
        return bounded.size
    }

    override fun deleteAll() {
        _state.value = VocabularyState()
    }

    companion object {
        internal fun sanitizeTerm(raw: String): String? {
            val cleaned = raw
                .filter { ch -> ch >= ' ' && ch != '\u007F' }
                .trim()
                .take(VocabularyCodec.MAX_STRING_LENGTH)
            return cleaned.takeIf { it.isNotEmpty() }
        }

        internal fun normalizeLanguageCode(code: String): String {
            val trimmed = code.trim().lowercase()
            return if (trimmed in setOf("*", "en", "hi", "gu", "hi-en")) trimmed else VocabularyEntry.ANY_LANGUAGE
        }
    }
}
