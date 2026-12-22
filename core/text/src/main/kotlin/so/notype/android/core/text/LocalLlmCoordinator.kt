package so.notype.android.core.text

import kotlinx.coroutines.CancellationException
import so.notype.android.core.common.DeviceProfile
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.common.ScriptMode

/**
 * Explicit fail-closed default when no optional local LLM (`llama.cpp`) is installed.
 */
object NoOpLocalLlmPostProcessor : LocalLlmPostProcessor {
    override val isAvailable: Boolean = false

    override suspend fun process(request: LlmPostProcessRequest): Result<String> =
        Result.failure(LlmPostProcessException(LlmPostProcessError.NotInstalled))

    override fun release() = Unit
}

class LlmPostProcessException(val error: LlmPostProcessError, cause: Throwable? = null) :
    Exception(error.toString(), cause)

data class LlmCoordinationOutcome(
    val textResult: TextCleanupResult,
    val llmAttempted: Boolean,
    val llmApplied: Boolean,
    val fallbackError: LlmPostProcessError? = null,
)

/**
 * Feasibility-gated coordinator that keeps the optional local LLM strictly secondary to
 * [DeterministicTextProcessor].
 *
 * Guarantees:
 * - Disabled by default; never runs on [DeviceProfile.LOW_MEMORY] or low free RAM.
 * - Rejects prompt echoes, executed instructions, untrusted `EMPTY` replies on long speech,
 *   and silent stripping of Devanagari / Gujarati scripts.
 * - Falls back cleanly and deterministically on every refusal or error.
 */
class LocalLlmCoordinator(
    private val processor: LocalLlmPostProcessor = NoOpLocalLlmPostProcessor,
    private val minAvailableRamMb: Long = DEFAULT_MIN_AVAILABLE_RAM_MB,
) {
    suspend fun processWithFallback(
        rawTranscript: String,
        cleanupOptions: TextCleanupOptions,
        vocabulary: List<VocabularyEntry> = emptyList(),
        llmEnabled: Boolean = false,
        task: LlmTask = LlmTask.GRAMMAR_CLEANUP,
        deviceProfile: DeviceProfile = DeviceProfile.BALANCED,
        availableRamMb: Long = 0L,
        customInstruction: String? = null,
    ): LlmCoordinationOutcome {
        val deterministic = DeterministicTextProcessor.process(rawTranscript, cleanupOptions, vocabulary)

        if (!llmEnabled) {
            return LlmCoordinationOutcome(
                textResult = deterministic,
                llmAttempted = false,
                llmApplied = false,
                fallbackError = LlmPostProcessError.Disabled,
            )
        }
        if (deviceProfile == DeviceProfile.LOW_MEMORY || availableRamMb < minAvailableRamMb) {
            return LlmCoordinationOutcome(
                textResult = deterministic,
                llmAttempted = false,
                llmApplied = false,
                fallbackError = LlmPostProcessError.InsufficientMemory,
            )
        }
        if (!processor.isAvailable) {
            return LlmCoordinationOutcome(
                textResult = deterministic,
                llmAttempted = false,
                llmApplied = false,
                fallbackError = LlmPostProcessError.NotInstalled,
            )
        }

        val request = LlmPostProcessRequest(
            rawTranscript = rawTranscript,
            task = task,
            customInstruction = customInstruction,
            vocabularyHints = vocabulary.map { it.preferredText },
        )
        val systemPrompt = LocalLlmPromptBuilder.buildPrompt(request, cleanupOptions.languageMode)

        val llmRaw = try {
            processor.process(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return LlmCoordinationOutcome(
                textResult = deterministic.copy(usedRawFallback = true),
                llmAttempted = true,
                llmApplied = false,
                fallbackError = LlmPostProcessError.Failed(e.message ?: "llm error"),
            )
        }

        val candidate = llmRaw.getOrElse { failure ->
            val err = (failure as? LlmPostProcessException)?.error
                ?: LlmPostProcessError.Failed(failure.message ?: "llm failed")
            return LlmCoordinationOutcome(
                textResult = deterministic.copy(usedRawFallback = true),
                llmAttempted = true,
                llmApplied = false,
                fallbackError = err,
            )
        }

        val sanitized = TranscriptOutputSanitizer.postProcessedTranscript(candidate)
        if (sanitized.isEmpty() && TranscriptOutputSanitizer.shouldDistrustEmptyCleanup(rawTranscript)) {
            return unsafeFallback(deterministic)
        }
        if (TranscriptOutputSanitizer.echoesPrompt(sanitized, rawTranscript, listOf(systemPrompt))) {
            return unsafeFallback(deterministic)
        }
        if (TranscriptOutputSanitizer.appearsToHaveExecutedInstruction(rawTranscript, sanitized)) {
            return unsafeFallback(deterministic)
        }
        if (strippedRequiredIndicScript(rawTranscript, sanitized, cleanupOptions.languageMode, cleanupOptions.scriptMode)) {
            return unsafeFallback(deterministic)
        }

        return LlmCoordinationOutcome(
            textResult = TextCleanupResult(
                cleanedText = sanitized,
                appliedVocabularyReplacements = deterministic.appliedVocabularyReplacements,
                preservedExactWording = false,
                usedRawFallback = false,
            ),
            llmAttempted = true,
            llmApplied = true,
        )
    }

    private fun unsafeFallback(deterministic: TextCleanupResult) = LlmCoordinationOutcome(
        textResult = deterministic.copy(usedRawFallback = true),
        llmAttempted = true,
        llmApplied = false,
        fallbackError = LlmPostProcessError.UnsafeOutputRejected,
    )

    private fun strippedRequiredIndicScript(
        raw: String,
        output: String,
        languageMode: LanguageMode,
        scriptMode: ScriptMode,
    ): Boolean {
        if (scriptMode == ScriptMode.LATIN_ROMANIZED) return false
        val hasRawDevanagari = raw.any { it in '\u0900'..'\u097F' }
        val hasRawGujarati = raw.any { it in '\u0A80'..'\u0AFF' }
        val keepsDevanagari = !hasRawDevanagari || output.any { it in '\u0900'..'\u097F' }
        val keepsGujarati = !hasRawGujarati || output.any { it in '\u0A80'..'\u0AFF' }

        return when (languageMode) {
            LanguageMode.HI, LanguageMode.HI_EN -> !keepsDevanagari
            LanguageMode.GU -> !keepsGujarati
            LanguageMode.EN -> false
        }
    }

    companion object {
        const val DEFAULT_MIN_AVAILABLE_RAM_MB: Long = 1_536L
    }
}
