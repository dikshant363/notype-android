package so.notype.android.core.security

/**
 * Prevents accidental logging of sensitive user transcripts, vocabulary terms, or audio
 * payloads by emitting structural metadata only (`PRIVACY_THREAT_MODEL.md` T5).
 */
object ContentRedactor {
    fun describeText(value: String): String = "text(chars=${value.length})"
    fun describeAudio(sampleCount: Int, sampleRateHz: Int = 16_000): String =
        "audio(samples=$sampleCount, rateHz=$sampleRateHz)"
}
