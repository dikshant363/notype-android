package so.notype.android.feature.keyboard

enum class TriggerMode {
    HOLD,
    TOGGLE,
}

enum class TriggerEvent {
    HOLD_DOWN,
    HOLD_UP,
    TOGGLE_TAP,
}

sealed interface TriggerAction {
    data class Start(val mode: TriggerMode) : TriggerAction
    data object Stop : TriggerAction
    data object SwitchedToToggle : TriggerAction
    data class AwaitDoubleTap(val windowMs: Long) : TriggerAction
}

/**
 * Pure state machine supporting hold-to-talk, tap-to-toggle, and optional
 * double-tap-to-latch recording on the keyboard microphone button.
 *
 * Adapted idiomatically from upstream NoType
 * `Sources/ShortcutCore/DictationShortcutSessionController.swift` (MIT License).
 */
class KeyboardTriggerController {
    var activeMode: TriggerMode? = null
        private set
    var toggleStopArmed: Boolean = false
        private set

    private var holdStartedAtMs: Long? = null
    private var awaitingDoubleTap: Boolean = false
    private var latchedByDoubleTap: Boolean = false
    private var holdStopArmed: Boolean = false

    fun handle(
        event: TriggerEvent,
        isTranscribing: Boolean,
        doubleTapToLatchEnabled: Boolean = false,
        nowMs: Long = 0L,
    ): TriggerAction? {
        val currentMode = activeMode
        if (currentMode == null) {
            if (isTranscribing) return null
            return when (event) {
                TriggerEvent.TOGGLE_TAP -> {
                    activeMode = TriggerMode.TOGGLE
                    toggleStopArmed = true
                    TriggerAction.Start(TriggerMode.TOGGLE)
                }
                TriggerEvent.HOLD_DOWN -> {
                    activeMode = TriggerMode.HOLD
                    toggleStopArmed = false
                    holdStartedAtMs = nowMs
                    TriggerAction.Start(TriggerMode.HOLD)
                }
                TriggerEvent.HOLD_UP -> null
            }
        }

        return when (currentMode) {
            TriggerMode.HOLD -> when (event) {
                TriggerEvent.TOGGLE_TAP -> {
                    forceToggleMode()
                    TriggerAction.SwitchedToToggle
                }
                TriggerEvent.HOLD_UP -> {
                    val startedAt = holdStartedAtMs
                    if (doubleTapToLatchEnabled && startedAt != null && (nowMs - startedAt) <= DOUBLE_TAP_MAX_PRESS_MS) {
                        awaitingDoubleTap = true
                        TriggerAction.AwaitDoubleTap(DOUBLE_TAP_WINDOW_MS)
                    } else {
                        reset()
                        TriggerAction.Stop
                    }
                }
                TriggerEvent.HOLD_DOWN -> {
                    if (!awaitingDoubleTap) return null
                    forceToggleMode()
                    latchedByDoubleTap = true
                    toggleStopArmed = true
                    TriggerAction.SwitchedToToggle
                }
            }
            TriggerMode.TOGGLE -> when (event) {
                TriggerEvent.TOGGLE_TAP -> {
                    if (!toggleStopArmed) return null
                    reset()
                    TriggerAction.Stop
                }
                TriggerEvent.HOLD_UP -> {
                    holdStopArmed = latchedByDoubleTap
                    null
                }
                TriggerEvent.HOLD_DOWN -> {
                    if (!holdStopArmed) return null
                    reset()
                    TriggerAction.Stop
                }
            }
        }
    }

    fun handleDoubleTapTimeout(): TriggerAction? {
        if (!awaitingDoubleTap) return null
        reset()
        return TriggerAction.Stop
    }

    fun forceToggleMode() {
        reset()
        activeMode = TriggerMode.TOGGLE
        toggleStopArmed = true
    }

    fun reset() {
        activeMode = null
        toggleStopArmed = false
        holdStartedAtMs = null
        awaitingDoubleTap = false
        latchedByDoubleTap = false
        holdStopArmed = false
    }

    companion object {
        const val DOUBLE_TAP_MAX_PRESS_MS: Long = 300L
        const val DOUBLE_TAP_WINDOW_MS: Long = 300L
    }
}
