package so.notype.android.core.common

/**
 * Supported speech recognition language modes in NoType Android.
 *
 * Devanagari ([ScriptMode.DEVANAGARI]) and Gujarati ([ScriptMode.GUJARATI]) are
 * preserved natively by default. Hinglish ([HI_EN]) preserves mixed Hindi-English
 * output by default unless the user explicitly selects another supported mode.
 */
enum class LanguageMode(
    val code: String,
    val displayName: String,
    val defaultScript: ScriptMode,
    val supportsCodeSwitching: Boolean = false,
) {
    EN(
        code = "en",
        displayName = "English",
        defaultScript = ScriptMode.LATIN,
    ),
    HI(
        code = "hi",
        displayName = "Hindi",
        defaultScript = ScriptMode.DEVANAGARI,
    ),
    GU(
        code = "gu",
        displayName = "Gujarati",
        defaultScript = ScriptMode.GUJARATI,
    ),
    HI_EN(
        code = "hi-en",
        displayName = "Hinglish",
        defaultScript = ScriptMode.MIXED_AUTO,
        supportsCodeSwitching = true,
    ),
    ;

    companion object {
        fun fromCode(code: String): LanguageMode? =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }
}

enum class ScriptMode(val displayName: String) {
    LATIN("Latin"),
    DEVANAGARI("Devanagari"),
    GUJARATI("Gujarati"),
    MIXED_AUTO("Mixed (Auto)"),
    LATIN_ROMANIZED("Romanized (Optional)"),
}

enum class CleanupMode {
    PRESERVE_EXACT_WORDING,
    CLEANUP,
}

enum class DeviceProfile(val displayName: String) {
    LOW_MEMORY("Low Memory"),
    BALANCED("Balanced"),
    HIGH_PERFORMANCE("High Performance"),
}

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

data class AppError(
    val code: String,
    val userMessage: String,
    val cause: Throwable? = null,
)
