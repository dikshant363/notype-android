package so.notype.android.core.asr

import kotlinx.coroutines.flow.Flow
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.common.ScriptMode
import java.io.File

enum class ModelKind {
    /** Multilingual or English OpenAI Whisper ONNX (encoder + decoder + tokens). */
    WHISPER_ONNX,

    /** AI4Bharat IndicConformer / NeMo EncDec CTC ONNX (model + tokens). */
    NEMO_CTC_INDIC_CONFORMER,

    /** DataoceanAI Dolphin multilingual CTC ONNX (model + tokens). */
    DOLPHIN_CTC,
}

data class EngineCapabilities(
    val supportsStreaming: Boolean,
    val supportsAutoLanguageDetect: Boolean,
    val supportsNoSpeechProbability: Boolean,
    val supportedLanguages: Set<LanguageMode>,
    val requiredSampleRateHz: Int = 16_000,
    val supportsVadChunking: Boolean = true,
)

data class ModelLoadConfig(
    val modelId: String,
    val version: String,
    val kind: ModelKind,
    val modelDir: File,
    val expectedSha256ByFile: Map<String, String>,
    val numThreads: Int = 2,
    val languageMode: LanguageMode = LanguageMode.EN,
    val encoderFile: String = "encoder.int8.onnx",
    val decoderFile: String = "decoder.int8.onnx",
    val modelFile: String = "model.int8.onnx",
    val tokensFile: String = "tokens.txt",
)

data class TranscriptionOptions(
    val languageMode: LanguageMode = LanguageMode.EN,
    val scriptMode: ScriptMode = languageMode.defaultScript,
    val preserveExactWording: Boolean = false,
    val vocabularyHints: List<String> = emptyList(),
)

data class TranscriptSegment(
    val text: String,
    val noSpeechProbability: Double? = null,
)

data class TranscriptionResult(
    val rawText: String,
    val detectedLanguage: String?,
    val segments: List<TranscriptSegment>,
    val durationMs: Long,
    val inferenceMs: Long,
    val engineId: String,
    val modelId: String,
)

sealed interface AsrError {
    data class ModelNotInstalled(val path: String) : AsrError
    data class ModelIntegrityFailed(val relativePath: String, val reason: String) : AsrError
    data class UnsupportedModelKind(val kind: ModelKind) : AsrError
    data object EngineNotInitialized : AsrError
    data object InvalidAudioFormat : AsrError
    data object StreamingNotSupported : AsrError
    data object Cancelled : AsrError
    data class InferenceFailed(val reason: String) : AsrError
}

class AsrException(val error: AsrError, cause: Throwable? = null) : Exception(error.toString(), cause)

sealed interface StreamingTranscriptEvent {
    data class Partial(val text: String) : StreamingTranscriptEvent
    data class Final(val result: TranscriptionResult) : StreamingTranscriptEvent
    data class Error(val error: AsrError) : StreamingTranscriptEvent
}

interface StreamingSession {
    val events: Flow<StreamingTranscriptEvent>
    suspend fun acceptWaveform(pcm16kMono: FloatArray)
    suspend fun finish(): Result<TranscriptionResult>
    suspend fun cancel()
}

/**
 * Provider-agnostic strictly offline ASR contract. Implementations must never perform
 * network I/O or log raw audio/transcript content.
 */
interface SpeechRecognitionEngine {
    val engineId: String
    val capabilities: EngineCapabilities

    suspend fun initialize(config: ModelLoadConfig): Result<Unit>

    suspend fun transcribe(
        pcm16kMono: FloatArray,
        options: TranscriptionOptions,
    ): Result<TranscriptionResult>

    fun startStream(options: TranscriptionOptions): Result<StreamingSession>

    fun release()
}
