package so.notype.android.core.text

import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.common.ScriptMode

data class VocabularyEntry(
    val id: String,
    val dictionaryId: String = DEFAULT_DICTIONARY_ID,
    val preferredText: String,
    val spokenVariant: String? = null,
    val languageCode: String = ANY_LANGUAGE,
    val caseSensitive: Boolean = false,
    val pronunciationHint: String? = null,
) {
    companion object {
        const val DEFAULT_DICTIONARY_ID = "default"
        const val ANY_LANGUAGE = "*"
    }
}

data class DictionaryProfile(
    val id: String,
    val name: String,
    val description: String = "",
    val isDefault: Boolean = false,
)

data class TextCleanupOptions(
    val languageMode: LanguageMode = LanguageMode.EN,
    val scriptMode: ScriptMode = languageMode.defaultScript,
    val cleanupMode: CleanupMode = CleanupMode.PRESERVE_EXACT_WORDING,
    val removeFillers: Boolean = false,
    val normalizePunctuation: Boolean = true,
    val applyVocabulary: Boolean = true,
)

data class TextCleanupResult(
    val cleanedText: String,
    val appliedVocabularyReplacements: Int,
    val preservedExactWording: Boolean,
    val usedRawFallback: Boolean = false,
)
