package so.notype.android.core.text

enum class LlmTask {
    GRAMMAR_CLEANUP,
    TONE_ADJUST,
    SUMMARY,
    SPOKEN_EDIT,
    FORMATTING,
}

data class LlmPostProcessRequest(
    val rawTranscript: String,
    val task: LlmTask,
    val selectedText: String? = null,
    val customInstruction: String? = null,
    val vocabularyHints: List<String> = emptyList(),
)

sealed interface LlmPostProcessError {
    data object NotInstalled : LlmPostProcessError
    data object Disabled : LlmPostProcessError
    data object InsufficientMemory : LlmPostProcessError
    data object UnsafeOutputRejected : LlmPostProcessError
    data class Failed(val reason: String) : LlmPostProcessError
}

/**
 * Optional on-device LLM post-processing boundary (Phase 10 `llama.cpp` candidate).
 *
 * The application remains 100% functional using [DeterministicTextProcessor] alone.
 */
interface LocalLlmPostProcessor {
    val isAvailable: Boolean
    suspend fun process(request: LlmPostProcessRequest): Result<String>
    fun release()
}
