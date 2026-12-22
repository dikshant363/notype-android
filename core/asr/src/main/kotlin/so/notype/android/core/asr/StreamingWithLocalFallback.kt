package so.notype.android.core.asr

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

/**
 * Strict sequential streaming-to-local-batch fallback orchestrator.
 *
 * Adapted idiomatically from upstream NoType `Sources/RealtimeTranscriptFallback.swift`
 * (MIT License):
 * - If streaming succeeds, local batch transcription is never run.
 * - If streaming fails or times out (or is null), fall back to local batch transcription.
 * - Caller cancellation NEVER starts fallback transcription.
 */
object StreamingWithLocalFallback {
    suspend fun resolve(
        streamingSession: StreamingSession?,
        timeoutMs: Long = DEFAULT_FINALIZATION_TIMEOUT_MS,
        transcribeLocalBatch: suspend () -> Result<TranscriptionResult>,
    ): Result<TranscriptionResult> {
        if (streamingSession != null) {
            currentCoroutineContext().ensureActive()
            val streamResult = try {
                withTimeout(timeoutMs.coerceAtLeast(100L)) {
                    streamingSession.finish()
                }
            } catch (e: CancellationException) {
                streamingSession.cancel()
                // Only distinguish timeout from external caller cancellation.
                if (e is kotlinx.coroutines.TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    return transcribeLocalBatch()
                }
                throw e
            }

            if (streamResult.isSuccess) {
                return streamResult
            }
            currentCoroutineContext().ensureActive()
            return transcribeLocalBatch()
        }
        return transcribeLocalBatch()
    }

    const val DEFAULT_FINALIZATION_TIMEOUT_MS: Long = 10_000L
}
