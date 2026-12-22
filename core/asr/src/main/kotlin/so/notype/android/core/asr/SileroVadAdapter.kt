package so.notype.android.core.asr

import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig
import so.notype.android.core.audio.VoiceActivityDetector
import java.io.File

/**
 * Offline Silero VAD (`MIT`) wrapper backed by `sherpa-onnx`'s native [Vad] class.
 *
 * Caller must supply a verified local `silero_vad.onnx` file (or bundled asset via
 * AssetManager in a later phase). Never performs network I/O or logs audio frames.
 */
class SileroVadAdapter private constructor(
    private val vad: Vad,
) : VoiceActivityDetector, AutoCloseable {
    private val lock = Any()

    @Volatile
    private var released = false

    override fun isSpeech(pcm16kMono: FloatArray): Boolean {
        if (pcm16kMono.isEmpty()) return false
        return synchronized(lock) {
            if (released) return false
            vad.acceptWaveform(pcm16kMono)
            vad.isSpeechDetected()
        }
    }

    override fun reset() {
        synchronized(lock) {
            if (!released) {
                vad.reset()
            }
        }
    }

    override fun close() {
        synchronized(lock) {
            if (!released) {
                released = true
                vad.release()
            }
        }
    }

    companion object {
        fun fromVerifiedFile(
            modelFile: File,
            expectedSha256: String,
            threshold: Float = 0.5f,
            minSilenceDurationSec: Float = 0.25f,
            minSpeechDurationSec: Float = 0.25f,
            windowSize: Int = 512,
        ): Result<SileroVadAdapter> {
            val parent = modelFile.parentFile
                ?: return Result.failure(AsrException(AsrError.ModelNotInstalled(modelFile.name)))
            val verified = ModelFileVerifier.verifyDirectory(
                modelDir = parent,
                requiredRelativePaths = listOf(modelFile.name),
                expectedSha256ByFile = mapOf(modelFile.name to expectedSha256),
            )
            if (verified.isFailure) {
                return Result.failure(verified.exceptionOrNull()!!)
            }

            return try {
                val config = VadModelConfig(
                    sileroVadModelConfig = SileroVadModelConfig(
                        model = modelFile.canonicalPath,
                        threshold = threshold.coerceIn(0.05f, 0.95f),
                        minSilenceDuration = minSilenceDurationSec.coerceAtLeast(0.05f),
                        minSpeechDuration = minSpeechDurationSec.coerceAtLeast(0.05f),
                        windowSize = windowSize,
                    ),
                    sampleRate = SherpaOnnxSpeechEngine.SAMPLE_RATE_HZ,
                    numThreads = 1,
                    provider = "cpu",
                    debug = false,
                )
                Result.success(SileroVadAdapter(Vad(assetManager = null, config = config)))
            } catch (e: Throwable) {
                Result.failure(
                    AsrException(
                        AsrError.InferenceFailed("Failed to initialize Silero VAD: ${e.message ?: "unknown error"}"),
                        e,
                    ),
                )
            }
        }
    }
}
