package so.notype.android.core.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AudioCaptureException(val error: CaptureError) : Exception(error.toString())

/**
 * Android [AudioRecord]-backed implementation of [AudioCaptureSource].
 *
 * Guarantees:
 * - Never auto-starts; caller must invoke [start] explicitly after user action.
 * - Verifies `RECORD_AUDIO` permission before constructing [AudioRecord].
 * - Tries 16 kHz mono PCM16 first, falling back to 48 kHz / 44.1 kHz and resampling to 16 kHz.
 * - Never blocks the UI thread; reads execute on [ioDispatcher].
 * - Releases native [AudioRecord] resources deterministically in `finally`.
 * - Never logs raw PCM audio samples.
 */
class AndroidAudioRecordSource(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val monotonicNanos: () -> Long = System::nanoTime,
    private val frameChunkMs: Int = DEFAULT_FRAME_CHUNK_MS,
) : AudioCaptureSource {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val lifecycleMutex = Mutex()
    private val timing = RecordingCaptureTiming()
    private val levelNormalizer = LiveAudioLevelNormalizer()

    private val _state = MutableStateFlow<CaptureState>(CaptureState.Idle)
    override val state: StateFlow<CaptureState> = _state.asStateFlow()

    private val _frames = MutableSharedFlow<AudioFrame>(extraBufferCapacity = 32)
    override val frames: Flow<AudioFrame> = _frames.asSharedFlow()

    @Volatile
    private var captureJob: Job? = null

    @Volatile
    private var activeRecorder: AudioRecord? = null

    override suspend fun start(
        maxDurationMs: Long,
        vad: VoiceActivityDetector?,
    ): Result<Unit> = lifecycleMutex.withLock {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _state.value = CaptureState.Failed(CaptureError.PermissionDenied)
            return Result.failure(AudioCaptureException(CaptureError.PermissionDenied))
        }

        stopLocked()

        val generation = timing.prepare()
        levelNormalizer.reset()
        vad?.reset()
        _state.value = CaptureState.Starting

        val initialized = openBestSupportedRecorder()
            ?: run {
                _state.value = CaptureState.Failed(CaptureError.MicrophoneUnavailable)
                return Result.failure(AudioCaptureException(CaptureError.MicrophoneUnavailable))
            }

        val (recorder, sampleRateHz) = initialized
        val formatValidation = PcmAudioProcessor.validateFormat(
            AudioFormatConfig(sampleRateHz = sampleRateHz, channelCount = 1, bitsPerSample = 16),
        )
        if (formatValidation is FormatValidationResult.Invalid) {
            releaseRecorderSafely(recorder)
            val err = CaptureError.InvalidFormat(formatValidation.reason)
            _state.value = CaptureState.Failed(err)
            return Result.failure(AudioCaptureException(err))
        }

        try {
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                releaseRecorderSafely(recorder)
                _state.value = CaptureState.Failed(CaptureError.MicrophoneUnavailable)
                return Result.failure(AudioCaptureException(CaptureError.MicrophoneUnavailable))
            }
        } catch (_: IllegalStateException) {
            releaseRecorderSafely(recorder)
            _state.value = CaptureState.Failed(CaptureError.MicrophoneUnavailable)
            return Result.failure(AudioCaptureException(CaptureError.MicrophoneUnavailable))
        } catch (_: SecurityException) {
            releaseRecorderSafely(recorder)
            _state.value = CaptureState.Failed(CaptureError.PermissionDenied)
            return Result.failure(AudioCaptureException(CaptureError.PermissionDenied))
        }

        val startedAtNanos = monotonicNanos()
        timing.start(startedAtNanos = startedAtNanos, generation = generation)
        activeRecorder = recorder
        _state.value = CaptureState.Recording(sampleRateHz = sampleRateHz, startedAtNanos = startedAtNanos)

        val safeMaxDurationMs = maxDurationMs.coerceAtLeast(1_000L)
        captureJob = scope.launch {
            runCaptureLoop(
                recorder = recorder,
                inputSampleRateHz = sampleRateHz,
                generation = generation,
                startedAtNanos = startedAtNanos,
                maxDurationMs = safeMaxDurationMs,
                vad = vad,
            )
        }
        return Result.success(Unit)
    }

    override suspend fun stop() {
        lifecycleMutex.withLock {
            stopLocked()
        }
    }

    override fun cancel() {
        timing.invalidate()
        val job = captureJob
        captureJob = null
        job?.cancel()
        val recorder = activeRecorder
        activeRecorder = null
        releaseRecorderSafely(recorder)
        _state.value = CaptureState.Idle
    }

    override fun release() {
        cancel()
        scope.cancel()
    }

    private suspend fun stopLocked() {
        val job = captureJob ?: return
        _state.value = CaptureState.Stopping
        timing.invalidate()
        job.cancel()
        try {
            job.join()
        } catch (_: CancellationException) {
            // Expected on caller cancellation.
        } finally {
            captureJob = null
            val recorder = activeRecorder
            activeRecorder = null
            releaseRecorderSafely(recorder)
            if (_state.value is CaptureState.Stopping) {
                _state.value = CaptureState.Idle
            }
        }
    }

    private suspend fun runCaptureLoop(
        recorder: AudioRecord,
        inputSampleRateHz: Int,
        generation: Long,
        startedAtNanos: Long,
        maxDurationMs: Long,
        vad: VoiceActivityDetector?,
    ) {
        val chunkSamples = (inputSampleRateHz * frameChunkMs) / 1_000
        val shortBuffer = ShortArray(chunkSamples.coerceAtLeast(320))
        try {
            while (currentCoroutineContext().isActive && timing.isCurrent(generation)) {
                val elapsedMs = ((monotonicNanos() - startedAtNanos) / 1_000_000L).coerceAtLeast(0L)
                if (elapsedMs >= maxDurationMs) {
                    _state.value = CaptureState.Failed(CaptureError.MaxDurationReached)
                    break
                }

                val readCount = recorder.read(shortBuffer, 0, shortBuffer.size, AudioRecord.READ_BLOCKING)
                if (readCount < 0) {
                    if (timing.isCurrent(generation)) {
                        _state.value = CaptureState.Failed(CaptureError.ReadFailed(readCount))
                    }
                    break
                }
                if (readCount == 0) continue

                val floatInput = PcmAudioProcessor.pcm16ToFloat32(shortBuffer, readCount)
                val pcm16k = PcmAudioProcessor.resampleLinear(
                    input = floatInput,
                    fromSampleRateHz = inputSampleRateHz,
                    toSampleRateHz = AudioFormatConfig.TARGET_SAMPLE_RATE_HZ,
                )
                val rms = PcmAudioProcessor.calculateRms(pcm16k)
                val normalized = levelNormalizer.normalizedLevel(rms)
                timing.recordingStartIfReady(rms)
                val speechHint = vad?.isSpeech(pcm16k)

                if (timing.isCurrent(generation)) {
                    _frames.tryEmit(
                        AudioFrame(
                            pcm16kMono = pcm16k,
                            rms = rms,
                            normalizedLevel = normalized,
                            elapsedMs = elapsedMs,
                            isSpeechHint = speechHint,
                        ),
                    )
                }
            }
        } catch (_: CancellationException) {
            // Deterministic shutdown below.
        } finally {
            if (activeRecorder === recorder) {
                activeRecorder = null
            }
            releaseRecorderSafely(recorder)
            if (_state.value is CaptureState.Recording || _state.value is CaptureState.Stopping) {
                _state.value = CaptureState.Idle
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun openBestSupportedRecorder(): Pair<AudioRecord, Int>? {
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT

        for (rate in CANDIDATE_SAMPLE_RATES_HZ) {
            val minBuffer = AudioRecord.getMinBufferSize(rate, channelConfig, encoding)
            if (minBuffer == AudioRecord.ERROR || minBuffer == AudioRecord.ERROR_BAD_VALUE || minBuffer <= 0) {
                continue
            }
            val bufferSize = (minBuffer * 2).coerceAtLeast(rate * 2 / 5) // >= ~200 ms safety buffer
            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    rate,
                    channelConfig,
                    encoding,
                    bufferSize,
                )
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: SecurityException) {
                return null
            }
            if (recorder != null && recorder.state == AudioRecord.STATE_INITIALIZED) {
                return recorder to rate
            }
            releaseRecorderSafely(recorder)
        }
        return null
    }

    private fun releaseRecorderSafely(recorder: AudioRecord?) {
        if (recorder == null) return
        try {
            if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                recorder.stop()
            }
        } catch (_: IllegalStateException) {
            // Already stopped.
        } finally {
            try {
                recorder.release()
            } catch (_: RuntimeException) {
                // Best-effort release; do not mask cancellation.
            }
        }
    }

    companion object {
        private const val DEFAULT_FRAME_CHUNK_MS = 40
        private val CANDIDATE_SAMPLE_RATES_HZ = intArrayOf(16_000, 48_000, 44_100)
    }
}
