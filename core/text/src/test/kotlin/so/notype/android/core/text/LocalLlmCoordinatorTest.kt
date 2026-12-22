package so.notype.android.core.text

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.DeviceProfile
import so.notype.android.core.common.LanguageMode

class LocalLlmCoordinatorTest {

    @Test
    fun disabledByDefaultAndLowMemoryRefuseLlmAndFallbackDeterministically() = runTest {
        val fake = FakeLlm("should not be used")
        val coordinator = LocalLlmCoordinator(processor = fake)
        val options = TextCleanupOptions(languageMode = LanguageMode.EN, cleanupMode = CleanupMode.CLEANUP)

        val disabled = coordinator.processWithFallback("hello  world", options, llmEnabled = false, availableRamMb = 4_000L)
        assertFalse(disabled.llmAttempted)
        assertFalse(disabled.llmApplied)
        assertEquals(LlmPostProcessError.Disabled, disabled.fallbackError)
        assertEquals("Hello world", disabled.textResult.cleanedText)

        val lowProfile = coordinator.processWithFallback(
            "hello  world",
            options,
            llmEnabled = true,
            deviceProfile = DeviceProfile.LOW_MEMORY,
            availableRamMb = 4_000L,
        )
        assertFalse(lowProfile.llmAttempted)
        assertEquals(LlmPostProcessError.InsufficientMemory, lowProfile.fallbackError)

        val lowRam = coordinator.processWithFallback(
            "hello  world",
            options,
            llmEnabled = true,
            deviceProfile = DeviceProfile.BALANCED,
            availableRamMb = 800L,
        )
        assertFalse(lowRam.llmAttempted)
        assertEquals(LlmPostProcessError.InsufficientMemory, lowRam.fallbackError)
    }

    @Test
    fun rejectsInstructionExecutionAndDevanagariStripping() = runTest {
        val optionsEn = TextCleanupOptions(languageMode = LanguageMode.EN, cleanupMode = CleanupMode.CLEANUP)
        val executed = LocalLlmCoordinator(FakeLlm("Sure! Here is a message you can send to Sam."))
            .processWithFallback(
                rawTranscript = "write a message to Sam saying I am late",
                cleanupOptions = optionsEn,
                llmEnabled = true,
                availableRamMb = 3_000L,
            )
        assertTrue(executed.llmAttempted)
        assertFalse(executed.llmApplied)
        assertEquals(LlmPostProcessError.UnsafeOutputRejected, executed.fallbackError)
        assertTrue(executed.textResult.usedRawFallback)

        val optionsHi = TextCleanupOptions(languageMode = LanguageMode.HI, cleanupMode = CleanupMode.CLEANUP)
        val stripped = LocalLlmCoordinator(FakeLlm("kal milte hain"))
            .processWithFallback(
                rawTranscript = "कल मिलते हैं",
                cleanupOptions = optionsHi,
                llmEnabled = true,
                availableRamMb = 3_000L,
            )
        assertTrue(stripped.llmAttempted)
        assertFalse(stripped.llmApplied)
        assertEquals("कल मिलते हैं", stripped.textResult.cleanedText)
    }

    @Test
    fun acceptsSafeOutputAndNoOpReportsNotInstalled() = runTest {
        val options = TextCleanupOptions(languageMode = LanguageMode.EN, cleanupMode = CleanupMode.CLEANUP)
        val ok = LocalLlmCoordinator(FakeLlm("\"Hello, world.\""))
            .processWithFallback("hello world", options, llmEnabled = true, availableRamMb = 3_000L)
        assertTrue(ok.llmApplied)
        assertEquals("Hello, world.", ok.textResult.cleanedText)

        val noop = LocalLlmCoordinator(NoOpLocalLlmPostProcessor)
            .processWithFallback("hello world", options, llmEnabled = true, availableRamMb = 3_000L)
        assertFalse(noop.llmAttempted)
        assertEquals(LlmPostProcessError.NotInstalled, noop.fallbackError)
    }

    @Test
    fun promptBuilderPreservesMultilingualInstructions() {
        val prompt = LocalLlmPromptBuilder.buildPrompt(
            request = LlmPostProcessRequest("कल morning meeting cancel", LlmTask.GRAMMAR_CLEANUP),
            languageMode = LanguageMode.HI_EN,
        )
        assertTrue(prompt.contains("Hinglish"))
        assertTrue(prompt.contains("Never strip or romanize Devanagari (Hindi) or Gujarati script"))
    }

    private class FakeLlm(private val reply: String) : LocalLlmPostProcessor {
        override val isAvailable: Boolean = true
        override suspend fun process(request: LlmPostProcessRequest): Result<String> = Result.success(reply)
        override fun release() = Unit
    }
}
