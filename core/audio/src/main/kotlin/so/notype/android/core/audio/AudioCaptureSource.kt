package so.notype.android.core.audio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class AudioFrame(
    val pcm16kMono: FloatArray,
    val rms: Float,
    val normalizedLevel: Float,
    val elapsedMs: Long,
    val isSpeechHint: Boolean?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioFrame) return false
        return pcm16kMono.contentEquals(other.pcm16kMono) &&
            rms == other.rms &&
            normalizedLevel == other.normalizedLevel &&
            elapsedMs == other.elapsedMs &&
            isSpeechHint == other.isSpeechHint
    }

    override fun hashCode(): Int {
        var result = pcm16kMono.contentHashCode()
        result = 31 * result + rms.hashCode()
        result = 31 * result + normalizedLevel.hashCode()
        result = 31 * result + elapsedMs.hashCode()
        result = 31 * result + (isSpeechHint?.hashCode() ?: 0)
        return result
    }
}

sealed interface CaptureError {
    data object PermissionDenied : CaptureError
    data object MicrophoneUnavailable : CaptureError
    data class InvalidFormat(val reason: String) : CaptureError
    data class ReadFailed(val code: Int) : CaptureError
    data object MaxDurationReached : CaptureError
    data object Cancelled : CaptureError
}

sealed interface CaptureState {
    data object Idle : CaptureState
    data object Starting : CaptureState
    data class Recording(val sampleRateHz: Int, val startedAtNanos: Long) : CaptureState
    data object Stopping : CaptureState
    data class Failed(val error: CaptureError) : CaptureState
}

/**
 * Abstraction over microphone audio capture so ASR pipelines and tests stay decoupled
 * from Android hardware APIs.
 */
interface AudioCaptureSource {
    val state: StateFlow<CaptureState>
    val frames: Flow<AudioFrame>

    suspend fun start(
        maxDurationMs: Long = DEFAULT_MAX_DURATION_MS,
        vad: VoiceActivityDetector? = null,
    ): Result<Unit>

    suspend fun stop()
    fun cancel()
    fun release()

    companion object {
        const val DEFAULT_MAX_DURATION_MS: Long = 5L * 60L * 1_000L
    }
}
