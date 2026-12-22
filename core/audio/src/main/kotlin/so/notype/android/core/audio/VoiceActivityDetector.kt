package so.notype.android.core.audio

/**
 * Optional voice activity detection boundary. Silero VAD (`MIT`) plugs in behind
 * this interface during Phase 5 inside `:core:asr` without coupling `:core:audio`
 * to ONNX Runtime.
 */
interface VoiceActivityDetector {
    /**
     * Returns true when [pcm16kMono] contains detected speech.
     */
    fun isSpeech(pcm16kMono: FloatArray): Boolean

    fun reset()
}
