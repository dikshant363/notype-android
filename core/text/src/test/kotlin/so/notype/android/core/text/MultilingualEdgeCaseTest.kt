package so.notype.android.core.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode

class MultilingualEdgeCaseTest {

    @Test
    fun blankOrFillerOnlyInputDoesNotThrowOrEmitOrphanPunctuation() {
        val blank = DeterministicTextProcessor.process(
            rawTranscript = "   \n\t  ",
            options = TextCleanupOptions(languageMode = LanguageMode.EN, cleanupMode = CleanupMode.CLEANUP),
        )
        assertEquals("", blank.cleanedText)

        val fillersOnly = DeterministicTextProcessor.process(
            rawTranscript = "um, uh hmm",
            options = TextCleanupOptions(
                languageMode = LanguageMode.EN,
                cleanupMode = CleanupMode.CLEANUP,
                removeFillers = true,
            ),
        )
        assertFalse(
            "Filler-only input must not emit stray punctuation: '${fillersOnly.cleanedText}'",
            fillersOnly.cleanedText.contains(",") || fillersOnly.cleanedText.contains("."),
        )
    }

    @Test
    fun vocabularyDoesNotCorruptSubstringsInsideUnrelatedWords() {
        val vocab = listOf(
            VocabularyEntry("1", preferredText = "NoType AI", spokenVariant = "ai", languageCode = "en"),
        )
        val result = VocabularyMatcher.apply("I said wait and explain daily", vocab, LanguageMode.EN)
        assertEquals(0, result.replacementCount)
        assertEquals("I said wait and explain daily", result.text)
    }

    @Test
    fun longMultilingualParagraphPreservesDevanagariGujaratiAndEnglish() {
        val paragraph = buildString {
            repeat(5) {
                append("आज   हम  NoType  build  कर  रहे  हैं ।  ")
                append("આજે  આપણે  test  કરી  રહ્યા  છીએ .  ")
            }
        }
        val result = DeterministicTextProcessor.process(
            rawTranscript = paragraph,
            options = TextCleanupOptions(
                languageMode = LanguageMode.HI_EN,
                cleanupMode = CleanupMode.CLEANUP,
            ),
        )
        assertTrue(result.cleanedText.contains("आज हम NoType build कर रहे हैं।"))
        assertTrue(result.cleanedText.contains("આજે આપણે test કરી રહ્યા છીએ."))
        assertFalse(result.cleanedText.contains("   "))
    }
}
