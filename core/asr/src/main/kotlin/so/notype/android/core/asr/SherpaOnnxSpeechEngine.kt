package so.notype.android.core.asr

import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import so.notype.android.core.common.LanguageMode
import java.io.File

/**
 * Strictly offline [SpeechRecognitionEngine] backed by `sherpa-onnx` v2.0.4 (Apache-2.0).
 *
 * Supports:
 * - Whisper ONNX (`WHISPER_ONNX`) — multilingual incl. English, Hindi, Gujarati, and Hinglish
 * - AI4Bharat IndicConformer / NeMo CTC (`NEMO_CTC_INDIC_CONFORMER`) — native Hindi / Gujarati
 * - DataoceanAI Dolphin CTC (`DOLPHIN_CTC`) — multilingual / Indic
 *
 * Streaming Zipformer (`OnlineRecognizer`) will be enabled in a follow-up once streaming
 * model manifests are finalized (Phase 9); [startStream] honestly returns
 * [AsrError.StreamingNotSupported] for non-streaming models.
 */
class SherpaOnnxSpeechEngine(
    private val inferenceDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val monotonicMs: () -> Long = { System.nanoTime() / 1_000_000L },
) : SpeechRecognitionEngine {
    override val engineId: String = ENGINE_ID

    private val mutex = Mutex()

    @Volatile
    private var recognizer: OfflineRecognizer? = null

    @Volatile
    private var loadedConfig: ModelLoadConfig? = null

    override val capabilities: EngineCapabilities
        get() = EngineCapabilities(
            supportsStreaming = false,
            supportsAutoLanguageDetect = loadedConfig?.kind == ModelKind.WHISPER_ONNX ||
                loadedConfig?.kind == ModelKind.DOLPHIN_CTC,
            supportsNoSpeechProbability = false,
            supportedLanguages = setOf(
                LanguageMode.EN,
                LanguageMode.HI,
                LanguageMode.GU,
                LanguageMode.HI_EN,
            ),
            requiredSampleRateHz = SAMPLE_RATE_HZ,
            supportsVadChunking = true,
        )

    override suspend fun initialize(config: ModelLoadConfig): Result<Unit> =
        withContext(inferenceDispatcher) {
            mutex.withLock {
                val requiredFiles = requiredFilesFor(config)
                val verification = ModelFileVerifier.verifyDirectory(
                    modelDir = config.modelDir,
                    requiredRelativePaths = requiredFiles,
                    expectedSha256ByFile = config.expectedSha256ByFile,
                )
                if (verification.isFailure) {
                    return@withContext verification
                }

                releaseLocked()

                return@withContext try {
                    val sherpaConfig = buildRecognizerConfig(config)
                    val instance = OfflineRecognizer(assetManager = null, config = sherpaConfig)
                    recognizer = instance
                    loadedConfig = config
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Result.failure(
                        AsrException(
                            AsrError.InferenceFailed("Failed to initialize sherpa-onnx: ${e.message ?: "unknown error"}"),
                            e,
                        ),
                    )
                }
            }
        }

    override suspend fun transcribe(
        pcm16kMono: FloatArray,
        options: TranscriptionOptions,
    ): Result<TranscriptionResult> = withContext(inferenceDispatcher) {
        if (pcm16kMono.isEmpty()) {
            return@withContext Result.failure(AsrException(AsrError.InvalidAudioFormat))
        }

        mutex.withLock {
            val activeRecognizer = recognizer
                ?: return@withContext Result.failure(AsrException(AsrError.EngineNotInitialized))
            val config = loadedConfig
                ?: return@withContext Result.failure(AsrException(AsrError.EngineNotInitialized))

            val startMs = monotonicMs()
            val durationMs = (pcm16kMono.size * 1_000L) / SAMPLE_RATE_HZ
            var stream = try {
                activeRecognizer.createStream()
            } catch (e: Throwable) {
                return@withContext Result.failure(
                    AsrException(AsrError.InferenceFailed("Failed to allocate ASR stream"), e),
                )
            }

            try {
                stream.acceptWaveform(pcm16kMono, SAMPLE_RATE_HZ)
                activeRecognizer.decode(stream)
                val decoded = activeRecognizer.getResult(stream)
                val inferenceMs = (monotonicMs() - startMs).coerceAtLeast(0L)
                val cleanedText = decoded.text.trim()
                val segments = if (cleanedText.isEmpty()) {
                    emptyList()
                } else {
                    listOf(TranscriptSegment(text = cleanedText, noSpeechProbability = null))
                }
                val finalText = if (HallucinationFilter.shouldSuppress(cleanedText, segments)) {
                    ""
                } else {
                    cleanedText
                }

                Result.success(
                    TranscriptionResult(
                        rawText = finalText,
                        detectedLanguage = decoded.lang.takeIf { it.isNotBlank() },
                        segments = segments,
                        durationMs = durationMs,
                        inferenceMs = inferenceMs,
                        engineId = ENGINE_ID,
                        modelId = config.modelId,
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.failure(
                    AsrException(
                        AsrError.InferenceFailed("Offline transcription failed: ${e.message ?: "unknown error"}"),
                        e,
                    ),
                )
            } finally {
                try {
                    stream.release()
                } catch (_: Throwable) {
                    // Best-effort native stream release.
                }
            }
        }
    }

    override fun startStream(options: TranscriptionOptions): Result<StreamingSession> =
        Result.failure(AsrException(AsrError.StreamingNotSupported))

    override fun release() {
        releaseLocked()
    }

    private fun releaseLocked() {
        val current = recognizer
        recognizer = null
        loadedConfig = null
        if (current != null) {
            try {
                current.release()
            } catch (_: Throwable) {
                // Best-effort native cleanup.
            }
        }
    }

    private fun requiredFilesFor(config: ModelLoadConfig): List<String> = when (config.kind) {
        ModelKind.WHISPER_ONNX -> listOf(config.encoderFile, config.decoderFile, config.tokensFile)
        ModelKind.NEMO_CTC_INDIC_CONFORMER, ModelKind.DOLPHIN_CTC -> listOf(config.modelFile, config.tokensFile)
    }

    private fun buildRecognizerConfig(config: ModelLoadConfig): OfflineRecognizerConfig {
        val base = config.modelDir.canonicalFile
        val threads = config.numThreads.coerceIn(1, 8)
        val tokensPath = File(base, config.tokensFile).absolutePath

        val modelConfig = when (config.kind) {
            ModelKind.WHISPER_ONNX -> OfflineModelConfig(
                whisper = OfflineWhisperModelConfig(
                    encoder = File(base, config.encoderFile).absolutePath,
                    decoder = File(base, config.decoderFile).absolutePath,
                    // Leave language blank for Hinglish (hi-en) so Whisper auto-detects code-switching.
                    language = whisperLanguageCode(config.languageMode),
                    task = "transcribe",
                ),
                tokens = tokensPath,
                numThreads = threads,
                provider = "cpu",
                debug = false,
            )

            ModelKind.NEMO_CTC_INDIC_CONFORMER -> OfflineModelConfig(
                nemo = OfflineNemoEncDecCtcModelConfig(
                    model = File(base, config.modelFile).absolutePath,
                ),
                tokens = tokensPath,
                numThreads = threads,
                provider = "cpu",
                debug = false,
            )

            ModelKind.DOLPHIN_CTC -> OfflineModelConfig(
                dolphin = OfflineDolphinModelConfig(
                    model = File(base, config.modelFile).absolutePath,
                ),
                tokens = tokensPath,
                numThreads = threads,
                provider = "cpu",
                debug = false,
            )
        }

        return OfflineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = SAMPLE_RATE_HZ, featureDim = 80),
            modelConfig = modelConfig,
            decodingMethod = "greedy_search",
        )
    }

    companion object {
        const val ENGINE_ID = "sherpa-onnx"
        const val SAMPLE_RATE_HZ = 16_000

        fun whisperLanguageCode(languageMode: LanguageMode): String = when (languageMode) {
            LanguageMode.EN -> "en"
            LanguageMode.HI -> "hi"
            LanguageMode.GU -> "gu"
            LanguageMode.HI_EN -> ""
        }
    }
}
