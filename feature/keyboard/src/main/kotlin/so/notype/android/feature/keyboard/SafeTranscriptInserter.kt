package so.notype.android.feature.keyboard

interface InputConnectionTarget {
    fun commitTextBatch(text: String): Boolean
    fun deleteBeforeCursor(charCount: Int = 1): Boolean
}

sealed interface InsertOutcome {
    data object Committed : InsertOutcome
    data object EmptyIgnored : InsertOutcome
    data object BlockedPasswordField : InsertOutcome
    data object HeldForPasteAgainEditorChanged : InsertOutcome
    data object HeldForPasteAgainUnavailable : InsertOutcome
}

/**
 * Prevents misplaced or silently dropped transcript insertion when the user switches
 * apps or closes an editor mid-transcription.
 *
 * Always stores the latest non-empty transcript in memory only (never auto-persisted
 * to disk, never written to global clipboard) for explicit **Paste Again** action.
 */
class SafeTranscriptInserter {
    var lastTranscript: String? = null
        private set

    fun insertIfSameEditor(
        text: String,
        startedEditorSessionId: Long,
        currentEditorSessionId: Long,
        currentSafety: EditorInputPolicy.EditorSafety,
        target: InputConnectionTarget?,
    ): InsertOutcome {
        if (text.isEmpty()) return InsertOutcome.EmptyIgnored
        lastTranscript = text

        if (!currentSafety.allowDictation) {
            return InsertOutcome.BlockedPasswordField
        }
        if (startedEditorSessionId != currentEditorSessionId) {
            return InsertOutcome.HeldForPasteAgainEditorChanged
        }
        if (target == null || !target.commitTextBatch(text)) {
            return InsertOutcome.HeldForPasteAgainUnavailable
        }
        return InsertOutcome.Committed
    }

    fun pasteAgain(
        currentSafety: EditorInputPolicy.EditorSafety,
        target: InputConnectionTarget?,
    ): InsertOutcome {
        val saved = lastTranscript ?: return InsertOutcome.EmptyIgnored
        if (!currentSafety.allowDictation) return InsertOutcome.BlockedPasswordField
        if (target == null || !target.commitTextBatch(saved)) {
            return InsertOutcome.HeldForPasteAgainUnavailable
        }
        return InsertOutcome.Committed
    }

    fun clearLastTranscript() {
        lastTranscript = null
    }
}
