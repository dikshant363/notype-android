package so.notype.android.core.asr

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingWithLocalFallbackTest {

    private val expectedResult = TranscriptionResult(
        rawText = "synthetic transcript",
        detectedLanguage = "en",
        segments = emptyList(),
        durationMs = 1_000L,
        inferenceMs = 20L,
        engineId = "test",
        modelId = "test-model",
    )

    @Test
    fun streamingSuccessSkipsFallback() = runTest {
        var fallbackCalled = false
        val session = FakeStreamingSession(finishBlock = { Result.success(expectedResult) })

        val result = StreamingWithLocalFallback.resolve(session) {
            fallbackCalled = true
            Result.failure(IllegalStateException("should not run"))
        }

        assertTrue(result.isSuccess)
        assertEquals("synthetic transcript", result.getOrThrow().rawText)
        assertFalse(fallbackCalled)
    }

    @Test
    fun streamingFailureFallsBackToLocalBatch() = runTest {
        var fallbackCalled = false
        val session = FakeStreamingSession(
            finishBlock = { Result.failure(AsrException(AsrError.InferenceFailed("boom"))) },
        )

        val result = StreamingWithLocalFallback.resolve(session) {
            fallbackCalled = true
            Result.success(expectedResult)
        }

        assertTrue(fallbackCalled)
        assertTrue(result.isSuccess)
    }

    @Test
    fun streamingTimeoutCancelsSessionAndFallsBack() = runTest {
        var fallbackCalled = false
        val session = FakeStreamingSession(
            finishBlock = {
                delay(5_000L)
                Result.success(expectedResult)
            },
        )

        val result = StreamingWithLocalFallback.resolve(session, timeoutMs = 100L) {
            fallbackCalled = true
            Result.success(expectedResult)
        }

        assertTrue(session.cancelled)
        assertTrue(fallbackCalled)
        assertTrue(result.isSuccess)
    }

    @Test
    fun callerCancellationNeverTriggersFallback() = runTest {
        var fallbackCalled = false
        val session = FakeStreamingSession(
            finishBlock = {
                delay(5_000L)
                Result.success(expectedResult)
            },
        )

        var caughtCancellation = false
        val job = launch {
            try {
                StreamingWithLocalFallback.resolve(session, timeoutMs = 10_000L) {
                    fallbackCalled = true
                    Result.success(expectedResult)
                }
            } catch (_: CancellationException) {
                caughtCancellation = true
            }
        }
        testScheduler.advanceTimeBy(50L)
        job.cancel()
        job.join()

        assertTrue(caughtCancellation)
        assertTrue(session.cancelled)
        assertFalse(fallbackCalled)
    }

    private class FakeStreamingSession(
        private val finishBlock: suspend () -> Result<TranscriptionResult>,
    ) : StreamingSession {
        var cancelled = false
        override val events: Flow<StreamingTranscriptEvent> = emptyFlow()
        override suspend fun acceptWaveform(pcm16kMono: FloatArray) = Unit
        override suspend fun finish(): Result<TranscriptionResult> = finishBlock()
        override suspend fun cancel() {
            cancelled = true
        }
    }
}
