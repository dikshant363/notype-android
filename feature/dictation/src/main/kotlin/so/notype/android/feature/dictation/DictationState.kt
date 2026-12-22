package so.notype.android.feature.dictation

import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.common.ScriptMode

enum class DictationRoute(val route: String) {
    ONBOARDING("onboarding"),
    OFFLINE_READINESS("offline_readiness"),
    DASHBOARD("dashboard"),
    DICTATION("dictation"),
    TRANSCRIPT_EDIT("transcript_edit"),
    KEYBOARD_SETUP("keyboard_setup"),
    VOCABULARY("vocabulary"),
    MODELS("models"),
    LANGUAGES("languages"),
    HISTORY("history"),
    SETTINGS("settings"),
    PRIVACY("privacy"),
    ABOUT_LICENSES("about_licenses"),
}

sealed interface RecordingPhase {
    data object Idle : RecordingPhase
    data object PermissionRequired : RecordingPhase
    data object ModelNotInstalled : RecordingPhase
    data object Recording : RecordingPhase
    data object Transcribing : RecordingPhase
    data class Error(val message: String) : RecordingPhase
}

data class AppEnvironmentInfo(
    val appVersionName: String,
    val flavorName: String,
    val isOfflineOnlyFlavor: Boolean,
    val modelInstalled: Boolean,
    val activeModelLabel: String?,
)

data class DictationUiState(
    val phase: RecordingPhase = RecordingPhase.Idle,
    val selectedLanguage: LanguageMode = LanguageMode.EN,
    val selectedScript: ScriptMode = LanguageMode.EN.defaultScript,
    val cleanupMode: CleanupMode = CleanupMode.PRESERVE_EXACT_WORDING,
    val liveLevel: Float = 0f,
    val elapsedMs: Long = 0L,
    val transcript: String = "",
    val lastDetectedLanguage: String? = null,
    val lastInferenceMs: Long? = null,
    val modelInstalled: Boolean = false,
    val activeModelLabel: String? = null,
    val hasMicrophonePermission: Boolean = false,
    val onboardingCompleted: Boolean = false,
) {
    val isOfflineReady: Boolean
        get() = modelInstalled && hasMicrophonePermission

    val wordCount: Int
        get() = transcript.trim()
            .takeIf { it.isNotEmpty() }
            ?.split(Regex("\\s+"))
            ?.size
            ?: 0
}
