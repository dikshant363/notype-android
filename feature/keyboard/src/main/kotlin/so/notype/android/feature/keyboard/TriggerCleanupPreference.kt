package so.notype.android.feature.keyboard

import so.notype.android.core.common.CleanupMode

/**
 * Per-trigger cleanup override matching upstream NoType
 * `Sources/ShortcutCleanupPreference.swift` (MIT License).
 *
 * The resolved [CleanupMode] is snapshotted when recording starts so mid-session
 * preference edits cannot alter an active dictation.
 */
enum class TriggerCleanupPreference {
    INHERIT,
    PRESERVE_EXACT_WORDING,
    CLEANUP,
    ;

    fun resolve(globalMode: CleanupMode): CleanupMode = when (this) {
        INHERIT -> globalMode
        PRESERVE_EXACT_WORDING -> CleanupMode.PRESERVE_EXACT_WORDING
        CLEANUP -> CleanupMode.CLEANUP
    }
}

class TriggerCleanupSession {
    var activeMode: CleanupMode? = null
        private set

    fun start(
        triggerMode: TriggerMode,
        globalMode: CleanupMode,
        holdPreference: TriggerCleanupPreference = TriggerCleanupPreference.INHERIT,
        togglePreference: TriggerCleanupPreference = TriggerCleanupPreference.INHERIT,
    ): CleanupMode {
        val preference = when (triggerMode) {
            TriggerMode.HOLD -> holdPreference
            TriggerMode.TOGGLE -> togglePreference
        }
        return preference.resolve(globalMode).also { activeMode = it }
    }

    fun reset() {
        activeMode = null
    }
}
