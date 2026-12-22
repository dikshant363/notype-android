package so.notype.android.core.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HallucinationFilterTest {

    @Test
    fun stockPhraseSuppressedOnlyWhenEverySegmentHasHighNoSpeechProb() {
        assertTrue(
            HallucinationFilter.shouldSuppress(
                rawText = "Thank you for watching.",
                segments = listOf(TranscriptSegment("Thank you for watching.", noSpeechProbability = 0.25)),
            ),
        )
        assertFalse(
            HallucinationFilter.shouldSuppress(
                rawText = "Thank you for watching.",
                segments = listOf(TranscriptSegment("Thank you for watching.", noSpeechProbability = 0.02)),
            ),
        )
        assertFalse(
            HallucinationFilter.shouldSuppress(
                rawText = "Thank you.",
                segments = listOf(TranscriptSegment("Thank you.", noSpeechProbability = null)),
            ),
        )
        assertFalse(
            HallucinationFilter.shouldSuppress(
                rawText = "Thank you for watching.",
                segments = emptyList(),
            ),
        )
    }

    @Test
    fun realShortSpeechIsNeverSuppressed() {
        assertFalse(
            HallucinationFilter.shouldSuppress(
                rawText = "Kal morning meeting cancel kar do",
                segments = listOf(TranscriptSegment("Kal morning meeting cancel kar do", noSpeechProbability = 0.9)),
            ),
        )
        assertFalse(
            HallucinationFilter.shouldSuppress(
                rawText = "Please turn on the subtitles",
                segments = listOf(TranscriptSegment("Please turn on the subtitles", noSpeechProbability = 0.9)),
            ),
        )
    }

    @Test
    fun subtitleCreditMatchesExactLineWithOptionalYear() {
        assertTrue(HallucinationFilter.isSubtitleCredit("Subtitles by the Amara.org community"))
        assertTrue(HallucinationFilter.isSubtitleCredit("Untertitel im Auftrag des ZDF, 2017"))
        assertFalse(HallucinationFilter.isSubtitleCredit("Untertitel im Auftrag des ZDF, 2017 hello"))
        assertFalse(HallucinationFilter.isSubtitleCredit("This video has subtitles by someone"))
    }
}
