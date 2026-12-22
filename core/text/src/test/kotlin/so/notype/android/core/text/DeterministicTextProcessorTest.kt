package so.notype.android.core.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode

class DeterministicTextProcessorTest {

    @Test
    fun exactWordingPreservesFillersAndCasingVerbatim() {
        val raw = "um  hello ,  world"
        val result = DeterministicTextProcessor.process(
            rawTranscript = raw,
            options = TextCleanupOptions(
                languageMode = LanguageMode.EN,
                cleanupMode = CleanupMode.PRESERVE_EXACT_WORDING,
                removeFillers = true,
            ),
            vocabulary = listOf(VocabularyEntry("1", preferredText = "NoType", spokenVariant = "hello")),
        )
        assertTrue(result.preservedExactWording)
        assertEquals(raw, result.cleanedText)
        assertEquals(0, result.appliedVocabularyReplacements)
    }

    @Test
    fun cleanupRemovesHesitationFillersWithoutDroppingMeaningfulWords() {
        val result = DeterministicTextProcessor.process(
            rawTranscript = "um, yes uh yeah  we should meet ,  okay",
            options = TextCleanupOptions(
                languageMode = LanguageMode.EN,
                cleanupMode = CleanupMode.CLEANUP,
                removeFillers = true,
            ),
        )
        assertEquals("Yes yeah we should meet, okay", result.cleanedText)
    }

    @Test
    fun hindiGujaratiAndHinglishScriptsArePreservedIntact() {
        val hi = DeterministicTextProcessor.process(
            rawTranscript = "नमस्ते  आप कैसे हैं ।",
            options = TextCleanupOptions(languageMode = LanguageMode.HI, cleanupMode = CleanupMode.CLEANUP),
        )
        assertEquals("नमस्ते आप कैसे हैं।", hi.cleanedText)

        val gu = DeterministicTextProcessor.process(
            rawTranscript = "નમસ્તે  તમે કેમ છો ?",
            options = TextCleanupOptions(languageMode = LanguageMode.GU, cleanupMode = CleanupMode.CLEANUP),
        )
        assertEquals("નમસ્તે તમે કેમ છો?", gu.cleanedText)

        val hinglish = DeterministicTextProcessor.process(
            rawTranscript = "कल morning meeting cancel कर दो",
            options = TextCleanupOptions(languageMode = LanguageMode.HI_EN, cleanupMode = CleanupMode.CLEANUP),
        )
        assertEquals("कल morning meeting cancel कर दो", hinglish.cleanedText)
    }

    @Test
    fun vocabularyCorrectsSpokenTermsAndNeverInventsUnspokenOnes() {
        val vocab = listOf(
            VocabularyEntry("1", preferredText = "NoType", spokenVariant = "no type", languageCode = "en"),
            VocabularyEntry("2", preferredText = "UnspokenTermXYZ", languageCode = "*"),
            VocabularyEntry("3", preferredText = "ગુજરાતી", spokenVariant = "gujrati", languageCode = "gu"),
        )

        val en = DeterministicTextProcessor.process(
            rawTranscript = "i built no type today",
            options = TextCleanupOptions(languageMode = LanguageMode.EN, cleanupMode = CleanupMode.CLEANUP),
            vocabulary = vocab,
        )
        assertEquals("I built NoType today", en.cleanedText)
        assertEquals(1, en.appliedVocabularyReplacements)
        assertFalse(en.cleanedText.contains("UnspokenTermXYZ"))

        // Hinglish matches both "hi" and "en" entries.
        val hiEn = DeterministicTextProcessor.process(
            rawTranscript = "no type ka demo",
            options = TextCleanupOptions(languageMode = LanguageMode.HI_EN, cleanupMode = CleanupMode.CLEANUP),
            vocabulary = vocab,
        )
        assertEquals("NoType ka demo", hiEn.cleanedText)

        // Gujarati entry applies in GU mode.
        val gu = DeterministicTextProcessor.process(
            rawTranscript = "gujrati text",
            options = TextCleanupOptions(languageMode = LanguageMode.GU, cleanupMode = CleanupMode.CLEANUP),
            vocabulary = vocab,
        )
        assertEquals("ગુજરાતી text", gu.cleanedText)
    }

    @Test
    fun caseSensitiveVocabularyEntryRespectsCasing() {
        val vocab = listOf(
            VocabularyEntry("1", preferredText = "OAuth", spokenVariant = "oauth", caseSensitive = true),
        )
        val mismatch = VocabularyMatcher.apply("use OAUTH here", vocab, LanguageMode.EN)
        assertEquals(0, mismatch.replacementCount)
        assertEquals("use OAUTH here", mismatch.text)

        val exact = VocabularyMatcher.apply("use oauth here", vocab, LanguageMode.EN)
        assertEquals(1, exact.replacementCount)
        assertEquals("use OAuth here", exact.text)
    }
}
