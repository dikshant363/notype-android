package so.notype.android.core.text

import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode
import java.util.Locale

/**
 * Deterministic, strictly offline text cleanup processor.
 *
 * Guarantees:
 * - Never suppresses or strips Devanagari (Hindi / Hinglish) or Gujarati script.
 * - Never rewrites the speaker's meaning.
 * - Preserves exact wording verbatim when [CleanupMode.PRESERVE_EXACT_WORDING] is selected
 *   (applying only safe outer whitespace trim).
 * - Never inserts a vocabulary term that was not already spoken in the transcript.
 */
object DeterministicTextProcessor {
    // Deliberately conservative hesitation-only fillers (never removes meaningful words like "yes"/"like"/"so").
    private val conservativeFillerPattern = Regex(
        pattern = """(?iu)(?:^|(?<=[\s,.;:!?]))(?:um+|uh+|erm+|er+|hmm+)(?:,\s*|\s+|(?=$|[.;:!?]))""",
    )
    private val multiSpacePattern = Regex("""[ \t\u00A0]+""")
    private val spaceBeforePunctuationPattern = Regex("""[ \t]+([,.;:!?।])""")
    private val repeatedCommasPattern = Regex(""",(?:\s*,)+""")

    fun process(
        rawTranscript: String,
        options: TextCleanupOptions,
        vocabulary: List<VocabularyEntry> = emptyList(),
    ): TextCleanupResult {
        if (rawTranscript.isBlank()) {
            return TextCleanupResult(
                cleanedText = "",
                appliedVocabularyReplacements = 0,
                preservedExactWording = options.cleanupMode == CleanupMode.PRESERVE_EXACT_WORDING,
            )
        }

        if (options.cleanupMode == CleanupMode.PRESERVE_EXACT_WORDING) {
            return TextCleanupResult(
                cleanedText = rawTranscript.trim(),
                appliedVocabularyReplacements = 0,
                preservedExactWording = true,
            )
        }

        var text = rawTranscript.trim()

        if (options.removeFillers) {
            text = conservativeFillerPattern.replace(text, "")
        }

        text = multiSpacePattern.replace(text, " ").trim()

        var replacements = 0
        if (options.applyVocabulary && vocabulary.isNotEmpty()) {
            val vocabResult = VocabularyMatcher.apply(text, vocabulary, options.languageMode)
            text = vocabResult.text
            replacements = vocabResult.replacementCount
        }

        if (options.normalizePunctuation) {
            text = spaceBeforePunctuationPattern.replace(text, "$1")
            text = repeatedCommasPattern.replace(text, ",")
            text = multiSpacePattern.replace(text, " ").trim()
            if (options.languageMode == LanguageMode.EN && text.isNotEmpty() && text[0] in 'a'..'z') {
                text = text[0].uppercaseChar() + text.substring(1)
            }
        }

        return TextCleanupResult(
            cleanedText = text.trim(),
            appliedVocabularyReplacements = replacements,
            preservedExactWording = false,
        )
    }
}

data class VocabularyApplyResult(
    val text: String,
    val replacementCount: Int,
)

/**
 * Applies user-defined vocabulary strictly as spelling/casing corrections for terms
 * already present in the transcript. Never invents or appends unspoken words.
 */
object VocabularyMatcher {
    fun apply(
        input: String,
        entries: List<VocabularyEntry>,
        languageMode: LanguageMode,
    ): VocabularyApplyResult {
        if (input.isEmpty() || entries.isEmpty()) {
            return VocabularyApplyResult(input, 0)
        }

        var output = input
        var totalReplacements = 0

        val applicable = entries
            .filter { entry ->
                entry.preferredText.isNotBlank() && languageMatches(entry.languageCode, languageMode)
            }
            .sortedByDescending { (it.spokenVariant?.takeIf(String::isNotBlank) ?: it.preferredText).length }

        for (entry in applicable) {
            val needle = entry.spokenVariant?.takeIf(String::isNotBlank) ?: entry.preferredText
            val replacement = entry.preferredText
            val (updated, count) = replaceWholeToken(
                source = output,
                needle = needle,
                replacement = replacement,
                caseSensitive = entry.caseSensitive,
            )
            if (count > 0) {
                output = updated
                totalReplacements += count
            }
        }

        return VocabularyApplyResult(output, totalReplacements)
    }

    internal fun languageMatches(entryLanguageCode: String, activeMode: LanguageMode): Boolean {
        val code = entryLanguageCode.trim().lowercase(Locale.ROOT)
        if (code.isEmpty() || code == VocabularyEntry.ANY_LANGUAGE) return true
        if (code == activeMode.code) return true
        // Hinglish (hi-en) mixes Hindi and English, so both tag families apply cleanly.
        if (activeMode == LanguageMode.HI_EN && (code == LanguageMode.HI.code || code == LanguageMode.EN.code)) {
            return true
        }
        return false
    }

    private fun replaceWholeToken(
        source: String,
        needle: String,
        replacement: String,
        caseSensitive: Boolean,
    ): Pair<String, Int> {
        val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
        val escaped = Regex.escape(needle)
        // Use Unicode letter/digit lookarounds so Devanagari & Gujarati tokens match safely.
        val regex = Regex("""(?<![\p{L}\p{M}\p{N}])$escaped(?![\p{L}\p{M}\p{N}])""", options)
        var count = 0
        val replaced = regex.replace(source) { match ->
            if (match.value == replacement) {
                match.value
            } else {
                count += 1
                replacement
            }
        }
        return replaced to count
    }
}
