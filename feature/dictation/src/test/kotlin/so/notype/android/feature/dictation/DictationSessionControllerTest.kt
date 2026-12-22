package so.notype.android.feature.dictation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import so.notype.android.core.asr.AsrError
import so.notype.android.core.asr.AsrException
import so.notype.android.core.asr.EngineCapabilities
import so.notype.android.core.asr.ModelLoadConfig
import so.notype.android.core.asr.SpeechRecognitionEngine
import so.notype.android.core.asr.StreamingSession
import so.notype.android.core.asr.TranscriptionOptions
import so.notype.android.core.asr.TranscriptionResult
import so.notype.android.core.audio.AudioCaptureSource
import so.notype.android.core.audio.AudioFrame
import so.notype.android.core.audio.CaptureState
import so.notype.android.core.audio.VoiceActivityDetector
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.common.ScriptMode

@OptIn(ExperimentalCoroutinesApi::class)
class DictationSessionControllerTest {

    @Test
    fun startWithoutPermissionTransitionsToPermissionRequired() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controller = DictationSessionController(
            audioSource = FakeAudioCaptureSource(),
            speechEngine = FakeSpeechEngine(),
            dispatcher = dispatcher,
            initialModelInstalled = true,
        )
        controller.updatePermissionGranted(false)
        controller.onStartOrStopClicked()
        advanceUntilIdle()

        assertEquals(RecordingPhase.PermissionRequired, controller.uiState.value.phase)
        controller.release()
    }

    @Test
    fun startWithoutModelTransitionsHonestlyToModelNotInstalled() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val engine = FakeSpeechEngine()
        val controller = DictationSessionController(
            audioSource = FakeAudioCaptureSource(),
            speechEngine = engine,
            dispatcher = dispatcher,
            initialModelInstalled = false,
        )
        controller.updatePermissionGranted(true)
        controller.onStartOrStopClicked()
        advanceUntilIdle()

        assertEquals(RecordingPhase.ModelNotInstalled, controller.uiState.value.phase)
        assertFalse(engine.transcribeCalled)
        assertEquals("", controller.uiState.value.transcript)
        controller.release()
    }

    @Test
    fun recordAndStopTranscribesBufferedPcm() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val audio = FakeAudioCaptureSource()
        val engine = FakeSpeechEngine(
            nextResult = Result.success(
                TranscriptionResult(
                    rawText = "Namaste test",
                    detectedLanguage = "hi-en",
                    segments = emptyList(),
                    durationMs = 500L,
                    inferenceMs = 42L,
                    engineId = "fake",
                    modelId = "fake-model",
                ),
            ),
        )
        val controller = DictationSessionController(
            audioSource = audio,
            speechEngine = engine,
            dispatcher = dispatcher,
            initialModelInstalled = true,
            initialModelLabel = "Test model",
        )
        controller.updatePermissionGranted(true)
        controller.selectLanguage(LanguageMode.HI_EN)

        controller.onStartOrStopClicked()
        advanceUntilIdle()
        assertEquals(RecordingPhase.Recording, controller.uiState.value.phase)

        audio.emitFrame(FloatArray(320) { 0.1f }, normalizedLevel = 0.45f, elapsedMs = 500L)
        advanceUntilIdle()
        assertEquals(0.45f, controller.uiState.value.liveLevel, 1e-5f)
        assertEquals(500L, controller.uiState.value.elapsedMs)

        controller.onStartOrStopClicked()
        advanceUntilIdle()

        assertTrue(engine.transcribeCalled)
        assertEquals(320, engine.lastPcmSize)
        assertEquals(LanguageMode.HI_EN, engine.lastOptions?.languageMode)
        assertEquals(ScriptMode.MIXED_AUTO, engine.lastOptions?.scriptMode)
        assertEquals(RecordingPhase.Idle, controller.uiState.value.phase)
        assertEquals("Namaste test", controller.uiState.value.transcript)
        assertEquals(2, controller.uiState.value.wordCount)
        controller.release()
    }

    @Test
    fun cancelDiscardsAudioWithoutCallingEngine() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val audio = FakeAudioCaptureSource()
        val engine = FakeSpeechEngine()
        val controller = DictationSessionController(
            audioSource = audio,
            speechEngine = engine,
            dispatcher = dispatcher,
            initialModelInstalled = true,
        )
        controller.updatePermissionGranted(true)
        controller.onStartOrStopClicked()
        advanceUntilIdle()
        audio.emitFrame(FloatArray(160) { 0.2f }, normalizedLevel = 0.3f, elapsedMs = 100L)
        advanceUntilIdle()

        controller.cancelRecording()
        advanceUntilIdle()

        assertTrue(audio.cancelled)
        assertFalse(engine.transcribeCalled)
        assertEquals(RecordingPhase.Idle, controller.uiState.value.phase)
        assertEquals(0f, controller.uiState.value.liveLevel, 1e-6f)
        controller.release()
    }

    @Test
    fun engineFailureTransitionsToErrorWithoutFakeTranscript() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val audio = FakeAudioCaptureSource()
        val engine = FakeSpeechEngine(
            nextResult = Result.failure(AsrException(AsrError.InferenceFailed("synthetic failure"))),
        )
        val controller = DictationSessionController(
            audioSource = audio,
            speechEngine = engine,
            dispatcher = dispatcher,
            initialModelInstalled = true,
        )
        controller.updatePermissionGranted(true)
        controller.onStartOrStopClicked()
        advanceUntilIdle()
        audio.emitFrame(FloatArray(160) { 0.2f }, normalizedLevel = 0.3f, elapsedMs = 100L)
        advanceUntilIdle()

        controller.onStartOrStopClicked()
        advanceUntilIdle()

        assertTrue(controller.uiState.value.phase is RecordingPhase.Error)
        assertEquals("", controller.uiState.value.transcript)
        controller.release()
    }

    @Test
    fun languageSelectionAndTranscriptEditingUpdateState() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controller = DictationSessionController(
            audioSource = FakeAudioCaptureSource(),
            speechEngine = FakeSpeechEngine(),
            dispatcher = dispatcher,
        )
        controller.selectLanguage(LanguageMode.GU)
        assertEquals(ScriptMode.GUJARATI, controller.uiState.value.selectedScript)

        controller.updateTranscript("નમસ્તે")
        assertEquals("નમસ્તે", controller.uiState.value.transcript)
        assertEquals(1, controller.uiState.value.wordCount)

        controller.clearTranscript()
        assertEquals("", controller.uiState.value.transcript)
        assertEquals(0, controller.uiState.value.wordCount)
        controller.release()
    }

    // Explicitly named test-only fakes.
    private class FakeAudioCaptureSource : AudioCaptureSource {
        private val _state = MutableStateFlow<CaptureState>(CaptureState.Idle)
        override val state: StateFlow<CaptureState> = _state

        private val _frames = MutableSharedFlow<AudioFrame>(extraBufferCapacity = 8)
        override val frames: Flow<AudioFrame> = _frames

        var cancelled = false

        suspend fun emitFrame(pcm: FloatArray, normalizedLevel: Float, elapsedMs: Long) {
            _frames.emit(AudioFrame(pcm, rms = normalizedLevel, normalizedLevel = normalizedLevel, elapsedMs = elapsedMs, isSpeechHint = null))
        }

        override suspend fun start(maxDurationMs: Long, vad: VoiceActivityDetector?): Result<Unit> {
            _state.value = CaptureState.Recording(16_000, 0L)
            return Result.success(Unit)
        }

        override suspend fun stop() {
            _state.value = CaptureState.Idle
        }

        override fun cancel() {
            cancelled = true
            _state.value = CaptureState.Idle
        }

        override fun release() = Unit
    }

    private class FakeSpeechEngine(
        private val nextResult: Result<TranscriptionResult> = Result.failure(AsrException(AsrError.EngineNotInitialized)),
    ) : SpeechRecognitionEngine {
        override val engineId: String = "fake"
        override val capabilities = EngineCapabilities(
            supportsStreaming = false,
            supportsAutoLanguageDetect = true,
            supportsNoSpeechProbability = false,
            supportedLanguages = LanguageMode.entries.toSet(),
        )
        var transcribeCalled = false
        var lastPcmSize = 0
        var lastOptions: TranscriptionOptions? = null

        override suspend fun initialize(config: ModelLoadConfig): Result<Unit> = Result.success(Unit)

        override suspend fun transcribe(
            pcm16kMono: FloatArray,
            options: TranscriptionOptions,
        ): Result<TranscriptionResult> {
            transcribeCalled = true
            lastPcmSize = pcm16kMono.size
            lastOptions = options
            return nextResult
        }

        override fun startStream(options: TranscriptionOptions): Result<StreamingSession> =
            Result.failure(AsrException(AsrError.StreamingNotSupported))

        override fun release() = Unit
    }
}
