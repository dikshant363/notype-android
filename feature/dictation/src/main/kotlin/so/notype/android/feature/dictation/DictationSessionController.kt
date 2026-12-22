package so.notype.android.feature.dictation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import so.notype.android.core.asr.AsrError
import so.notype.android.core.asr.AsrException
import so.notype.android.core.asr.SpeechRecognitionEngine
import so.notype.android.core.asr.TranscriptionOptions
import so.notype.android.core.audio.AudioCaptureException
import so.notype.android.core.audio.AudioCaptureSource
import so.notype.android.core.audio.CaptureError
import so.notype.android.core.audio.CaptureState
import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.text.DeterministicTextProcessor
import so.notype.android.core.text.TextCleanupOptions
import so.notype.android.core.text.VocabularyEntry

/**
 * Coordinates standalone offline dictation across [AudioCaptureSource] and
 * [SpeechRecognitionEngine].
 *
 * Guarantees:
 * - Never auto-starts recording; user must invoke [onStartOrStopClicked].
 * - Never fabricates transcripts when no model is installed.
 * - Never logs raw audio or transcript text.
 * - Deterministically releases capture and engine resources via [release].
 */
class DictationSessionController(
    private val audioSource: AudioCaptureSource,
    private val speechEngine: SpeechRecognitionEngine,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    initialModelInstalled: Boolean = false,
    initialModelLabel: String? = null,
    private val vocabularyProvider: () -> List<VocabularyEntry> = { emptyList() },
    private val onTranscriptCompleted: ((TranscriptSavedEvent) -> Unit)? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val pcmLock = Any()
    private val pcmChunks = ArrayList<FloatArray>()
    private var totalSamples = 0

    private var frameCollectionJob: Job? = null
    private var stateCollectionJob: Job? = null
    private var transcriptionJob: Job? = null

    private val _uiState = MutableStateFlow(
        DictationUiState(
            modelInstalled = initialModelInstalled,
            activeModelLabel = initialModelLabel,
        ),
    )
    val uiState: StateFlow<DictationUiState> = _uiState.asStateFlow()

    init {
        stateCollectionJob = scope.launch {
            audioSource.state.collect { captureState ->
                if (captureState is CaptureState.Failed) {
                    handleCaptureFailure(captureState.error)
                }
            }
        }
    }

    fun updatePermissionGranted(granted: Boolean) {
        _uiState.update { state ->
            val nextPhase = if (!granted && state.phase is RecordingPhase.Idle) {
                RecordingPhase.PermissionRequired
            } else if (granted && state.phase is RecordingPhase.PermissionRequired) {
                RecordingPhase.Idle
            } else {
                state.phase
            }
            state.copy(hasMicrophonePermission = granted, phase = nextPhase)
        }
    }

    fun updateModelStatus(installed: Boolean, label: String?) {
        _uiState.update { state ->
            val nextPhase = if (installed && state.phase is RecordingPhase.ModelNotInstalled) {
                RecordingPhase.Idle
            } else {
                state.phase
            }
            state.copy(
                modelInstalled = installed,
                activeModelLabel = label,
                phase = nextPhase,
            )
        }
    }

    fun selectLanguage(mode: LanguageMode) {
        _uiState.update { it.copy(selectedLanguage = mode, selectedScript = mode.defaultScript) }
    }

    fun toggleCleanupMode() {
        _uiState.update { state ->
            val next = if (state.cleanupMode == CleanupMode.PRESERVE_EXACT_WORDING) {
                CleanupMode.CLEANUP
            } else {
                CleanupMode.PRESERVE_EXACT_WORDING
            }
            state.copy(cleanupMode = next)
        }
    }

    fun completeOnboarding() {
        _uiState.update { it.copy(onboardingCompleted = true) }
    }

    fun updateTranscript(newText: String) {
        _uiState.update { it.copy(transcript = newText) }
    }

    fun clearTranscript() {
        _uiState.update {
            it.copy(
                transcript = "",
                lastDetectedLanguage = null,
                lastInferenceMs = null,
            )
        }
    }

    fun dismissMessage() {
        _uiState.update { state ->
            if (state.phase is RecordingPhase.Error ||
                state.phase is RecordingPhase.ModelNotInstalled ||
                state.phase is RecordingPhase.PermissionRequired
            ) {
                state.copy(phase = RecordingPhase.Idle)
            } else {
                state
            }
        }
    }

    fun onStartOrStopClicked() {
        when (_uiState.value.phase) {
            RecordingPhase.Recording -> stopAndTranscribe()
            RecordingPhase.Transcribing -> Unit
            else -> startRecording()
        }
    }

    fun startRecording() {
        val current = _uiState.value
        if (!current.hasMicrophonePermission) {
            _uiState.update { it.copy(phase = RecordingPhase.PermissionRequired) }
            return
        }
        if (!current.modelInstalled) {
            _uiState.update { it.copy(phase = RecordingPhase.ModelNotInstalled) }
            return
        }

        clearPcmBuffer()
        frameCollectionJob?.cancel()
        frameCollectionJob = scope.launch {
            audioSource.frames.collect { frame ->
                appendPcm(frame.pcm16kMono)
                _uiState.update { it.copy(liveLevel = frame.normalizedLevel, elapsedMs = frame.elapsedMs) }
            }
        }

        scope.launch {
            val result = audioSource.start()
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        phase = RecordingPhase.Recording,
                        liveLevel = 0f,
                        elapsedMs = 0L,
                    )
                }
            } else {
                frameCollectionJob?.cancel()
                frameCollectionJob = null
                val error = (result.exceptionOrNull() as? AudioCaptureException)?.error
                if (error != null) {
                    handleCaptureFailure(error)
                } else {
                    _uiState.update { it.copy(phase = RecordingPhase.Error("Could not start microphone capture.")) }
                }
            }
        }
    }

    fun stopAndTranscribe() {
        transcriptionJob?.cancel()
        transcriptionJob = scope.launch {
            _uiState.update { it.copy(phase = RecordingPhase.Transcribing, liveLevel = 0f) }
            audioSource.stop()
            frameCollectionJob?.cancel()
            frameCollectionJob = null

            val pcm = drainPcmBuffer()
            if (pcm.isEmpty()) {
                _uiState.update {
                    it.copy(phase = RecordingPhase.Error("No audio was captured. Try speaking again."))
                }
                return@launch
            }

            val snapshot = _uiState.value
            val options = TranscriptionOptions(
                languageMode = snapshot.selectedLanguage,
                scriptMode = snapshot.selectedScript,
                preserveExactWording = snapshot.cleanupMode == CleanupMode.PRESERVE_EXACT_WORDING,
            )

            try {
                val result = speechEngine.transcribe(pcm, options)
                result.fold(
                    onSuccess = { transcription ->
                        val cleaned = DeterministicTextProcessor.process(
                            rawTranscript = transcription.rawText,
                            options = TextCleanupOptions(
                                languageMode = snapshot.selectedLanguage,
                                scriptMode = snapshot.selectedScript,
                                cleanupMode = snapshot.cleanupMode,
                                removeFillers = snapshot.cleanupMode == CleanupMode.CLEANUP,
                            ),
                            vocabulary = vocabularyProvider(),
                        )
                        if (cleaned.cleanedText.isNotBlank()) {
                            onTranscriptCompleted?.invoke(
                                TranscriptSavedEvent(
                                    rawTranscript = transcription.rawText,
                                    finalTranscript = cleaned.cleanedText,
                                    languageMode = snapshot.selectedLanguage.code,
                                    scriptMode = snapshot.selectedScript.name,
                                    cleanupMode = snapshot.cleanupMode.name,
                                    modelId = transcription.modelId,
                                    engineId = transcription.engineId,
                                    durationMs = transcription.durationMs,
                                ),
                            )
                        }
                        _uiState.update {
                            it.copy(
                                phase = RecordingPhase.Idle,
                                transcript = cleaned.cleanedText,
                                lastDetectedLanguage = transcription.detectedLanguage,
                                lastInferenceMs = transcription.inferenceMs,
                            )
                        }
                    },
                    onFailure = { failure ->
                        val message = formatAsrFailure(failure)
                        if (cleaned.cleanedText.isNotBlank()) {
                            onTranscriptCompleted?.invoke(
                                TranscriptSavedEvent(
                                    rawTranscript = transcription.rawText,
                                    finalTranscript = cleaned.cleanedText,
                                    languageMode = snapshot.selectedLanguage.code,
                                    scriptMode = snapshot.selectedScript.name,
                                    cleanupMode = snapshot.cleanupMode.name,
                                    modelId = transcription.modelId,
                                    engineId = transcription.engineId,
                                    durationMs = transcription.durationMs,
                                ),
                            )
                        }
                        _uiState.update { it.copy(phase = RecordingPhase.Error(message)) }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun cancelRecording() {
        frameCollectionJob?.cancel()
        frameCollectionJob = null
        transcriptionJob?.cancel()
        transcriptionJob = null
        audioSource.cancel()
        clearPcmBuffer()
        _uiState.update { it.copy(phase = RecordingPhase.Idle, liveLevel = 0f, elapsedMs = 0L) }
    }

    fun release() {
        cancelRecording()
        stateCollectionJob?.cancel()
        stateCollectionJob = null
        audioSource.release()
        speechEngine.release()
        scope.cancel()
    }

    private fun handleCaptureFailure(error: CaptureError) {
        frameCollectionJob?.cancel()
        frameCollectionJob = null
        clearPcmBuffer()
        val nextPhase = when (error) {
            CaptureError.PermissionDenied -> RecordingPhase.PermissionRequired
            CaptureError.MicrophoneUnavailable -> RecordingPhase.Error("Microphone is currently unavailable.")
            is CaptureError.InvalidFormat -> RecordingPhase.Error("Unsupported microphone format.")
            is CaptureError.ReadFailed -> RecordingPhase.Error("Microphone read failed. Please try again.")
            CaptureError.MaxDurationReached -> RecordingPhase.Error("Maximum recording duration reached.")
            CaptureError.Cancelled -> RecordingPhase.Idle
        }
        _uiState.update { it.copy(phase = nextPhase, liveLevel = 0f) }
    }

    private fun formatAsrFailure(failure: Throwable): String {
        val asrError = (failure as? AsrException)?.error
        return when (asrError) {
            is AsrError.ModelNotInstalled -> "No verified speech model is installed yet."
            is AsrError.ModelIntegrityFailed -> "Speech model verification failed. Reinstall the model pack."
            AsrError.EngineNotInitialized -> "Speech engine is not initialized."
            AsrError.InvalidAudioFormat -> "Audio format was invalid for transcription."
            AsrError.StreamingNotSupported -> "Live streaming is not supported for this model."
            is AsrError.UnsupportedModelKind -> "This model format is not supported."
            AsrError.Cancelled -> "Transcription cancelled."
            is AsrError.InferenceFailed -> "Local transcription failed."
            null -> "Local transcription failed."
        }
    }

    private fun appendPcm(chunk: FloatArray) {
        if (chunk.isEmpty()) return
        synchronized(pcmLock) {
            pcmChunks.add(chunk)
            totalSamples += chunk.size
        }
    }

    private fun drainPcmBuffer(): FloatArray = synchronized(pcmLock) {
        if (totalSamples == 0) return@synchronized FloatArray(0)
        val merged = FloatArray(totalSamples)
        var offset = 0
        for (chunk in pcmChunks) {
            chunk.copyInto(merged, destinationOffset = offset)
            offset += chunk.size
        }
        pcmChunks.clear()
        totalSamples = 0
        merged
    }

    private fun clearPcmBuffer() {
        synchronized(pcmLock) {
            pcmChunks.clear()
            totalSamples = 0
        }
    }
}

data class TranscriptSavedEvent(
    val rawTranscript: String,
    val finalTranscript: String,
    val languageMode: String,
    val scriptMode: String,
    val cleanupMode: String,
    val modelId: String,
    val engineId: String,
    val durationMs: Long,
)
