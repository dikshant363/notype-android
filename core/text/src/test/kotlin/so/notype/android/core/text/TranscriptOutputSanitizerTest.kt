package so.notype.android.core.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranscriptOutputSanitizerTest {

    @Test
    fun stripsOuterQuotesAndHandlesEmptySentinel() {
        assertEquals("hello", TranscriptOutputSanitizer.postProcessedTranscript("\"hello\""))
        assertEquals("", TranscriptOutputSanitizer.postProcessedTranscript("EMPTY"))
        assertEquals("", TranscriptOutputSanitizer.postProcessedTranscript("   "))
    }

    @Test
    fun distrustsEmptyCleanupForLongRealSpeech() {
        assertTrue(TranscriptOutputSanitizer.shouldDistrustEmptyCleanup("a".repeat(60)))
        assertFalse(TranscriptOutputSanitizer.shouldDistrustEmptyCleanup("hello world"))
    }

    @Test
    fun echoesPromptDetectsCopiedTwelveWordPassage() {
        val prompt = "You are a strict literal dictation cleanup layer for short messages and replies"
        val raw = "I will be late to the meeting"
        val echoed = "You are a strict literal dictation cleanup layer for short messages and replies"
        assertTrue(TranscriptOutputSanitizer.echoesPrompt(echoed, raw, listOf(prompt)))
        assertFalse(TranscriptOutputSanitizer.echoesPrompt(raw, raw, listOf(prompt)))
    }

    @Test
    fun detectsExecutedInstructionByAssistantPreamble() {
        assertTrue(
            TranscriptOutputSanitizer.appearsToHaveExecutedInstruction(
                rawTranscript = "write a message to Sam saying I am late",
                cleanedTranscript = "Sure! Here is a message you can send to Sam.",
            ),
        )
        assertFalse(
            TranscriptOutputSanitizer.appearsToHaveExecutedInstruction(
                rawTranscript = "write a message to Sam saying I am late",
                cleanedTranscript = "Write a message to Sam saying I am late.",
            ),
        )
    }
}
