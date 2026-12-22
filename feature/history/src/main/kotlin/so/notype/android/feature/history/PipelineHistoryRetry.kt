package so.notype.android.feature.history

sealed interface HistoryRetryResult {
    data object NoText : HistoryRetryResult
    data object Removed : HistoryRetryResult
    data class Saved(val text: String) : HistoryRetryResult
}

data class HistoryRetryOutcome(
    val errorMessage: String?,
    val publishedText: String?,
)

/**
 * Race-safe retry state rule adapted idiomatically from upstream NoType
 * `Sources/PipelineHistoryRetry.swift` (MIT License):
 * - Publishes retry text only after the store confirms the save.
 * - Leaves unrelated error messages untouched.
 * - Ignores retries whose item was removed mid-flight.
 */
object PipelineHistoryRetry {
    const val EMPTY_MESSAGE = "No text was recovered. You can retry again."
    const val SAVE_FAILURE_MESSAGE = "Unable to save the retry result. You can retry again."

    fun finish(
        currentErrorMessage: String?,
        commit: () -> HistoryRetryResult,
    ): HistoryRetryOutcome {
        return try {
            when (val result = commit()) {
                HistoryRetryResult.NoText -> HistoryRetryOutcome(
                    errorMessage = EMPTY_MESSAGE,
                    publishedText = null,
                )
                HistoryRetryResult.Removed -> HistoryRetryOutcome(
                    errorMessage = currentErrorMessage,
                    publishedText = null,
                )
                is HistoryRetryResult.Saved -> {
                    val clearedError = if (currentErrorMessage == EMPTY_MESSAGE || currentErrorMessage == SAVE_FAILURE_MESSAGE) {
                        null
                    } else {
                        currentErrorMessage
                    }
                    HistoryRetryOutcome(
                        errorMessage = clearedError,
                        publishedText = result.text,
                    )
                }
            }
        } catch (_: Throwable) {
            HistoryRetryOutcome(
                errorMessage = SAVE_FAILURE_MESSAGE,
                publishedText = null,
            )
        }
    }
}
