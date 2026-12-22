package so.notype.android.feature.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PipelineHistoryRetryTest {
    @Test
    fun savedClearsPreviousRetryErrorAndPublishesText() {
        val outcome = PipelineHistoryRetry.finish(
            currentErrorMessage = PipelineHistoryRetry.SAVE_FAILURE_MESSAGE,
        ) {
            HistoryRetryResult.Saved("नमस्ते world")
        }
        assertNull(outcome.errorMessage)
        assertEquals("नमस्ते world", outcome.publishedText)
    }

    @Test
    fun savedClearsEmptyRetryErrorAndPublishesText() {
        val outcome = PipelineHistoryRetry.finish(
            currentErrorMessage = PipelineHistoryRetry.EMPTY_MESSAGE,
        ) {
            HistoryRetryResult.Saved("recovered text")
        }
        assertNull(outcome.errorMessage)
        assertEquals("recovered text", outcome.publishedText)
    }

    @Test
    fun savedPreservesUnrelatedErrorMessage() {
        val unrelated = "Microphone permission revoked."
        val outcome = PipelineHistoryRetry.finish(currentErrorMessage = unrelated) {
            HistoryRetryResult.Saved("recovered")
        }
        assertEquals(unrelated, outcome.errorMessage)
        assertEquals("recovered", outcome.publishedText)
    }

    @Test
    fun noTextSetsEmptyMessageAndDoesNotPublish() {
        val outcome = PipelineHistoryRetry.finish(currentErrorMessage = null) {
            HistoryRetryResult.NoText
        }
        assertEquals(PipelineHistoryRetry.EMPTY_MESSAGE, outcome.errorMessage)
        assertNull(outcome.publishedText)
    }

    @Test
    fun removedLeavesExistingErrorUntouchedAndDoesNotPublish() {
        val existing = "Earlier status"
        val outcome = PipelineHistoryRetry.finish(currentErrorMessage = existing) {
            HistoryRetryResult.Removed
        }
        assertEquals(existing, outcome.errorMessage)
        assertNull(outcome.publishedText)
    }

    @Test
    fun exceptionDuringCommitMapsToSaveFailureWithoutPublishing() {
        val outcome = PipelineHistoryRetry.finish(currentErrorMessage = null) {
            error("disk full")
        }
        assertEquals(PipelineHistoryRetry.SAVE_FAILURE_MESSAGE, outcome.errorMessage)
        assertNull(outcome.publishedText)
    }
}
