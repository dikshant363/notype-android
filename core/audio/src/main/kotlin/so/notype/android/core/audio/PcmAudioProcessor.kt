package so.notype.android.core.audio

import kotlin.math.sqrt

data class AudioFormatConfig(
    val sampleRateHz: Int = TARGET_SAMPLE_RATE_HZ,
    val channelCount: Int = 1,
    val bitsPerSample: Int = 16,
) {
    companion object {
        const val TARGET_SAMPLE_RATE_HZ = 16_000
        val SUPPORTED_INPUT_SAMPLE_RATES = setOf(16_000, 24_000, 32_000, 44_100, 48_000)
    }
}

sealed interface FormatValidationResult {
    data object Valid : FormatValidationResult
    data class Invalid(val reason: String) : FormatValidationResult
}

/**
 * Deterministic PCM preprocessing utilities converting captured hardware audio into
 * 16 kHz mono Float32 samples normalized to `[-1f, 1f]` for offline ASR engines.
 */
object PcmAudioProcessor {
    private const val PCM16_DIVISOR = 32768f

    fun validateFormat(config: AudioFormatConfig): FormatValidationResult = when {
        config.sampleRateHz !in AudioFormatConfig.SUPPORTED_INPUT_SAMPLE_RATES ->
            FormatValidationResult.Invalid("Unsupported sample rate: ${config.sampleRateHz} Hz")
        config.channelCount !in 1..2 ->
            FormatValidationResult.Invalid("Unsupported channel count: ${config.channelCount}")
        config.bitsPerSample != 16 ->
            FormatValidationResult.Invalid("Unsupported bit depth: ${config.bitsPerSample}")
        else -> FormatValidationResult.Valid
    }

    fun pcm16ToFloat32(samples: ShortArray, count: Int = samples.size): FloatArray {
        val safeCount = count.coerceIn(0, samples.size)
        val out = FloatArray(safeCount)
        for (i in 0 until safeCount) {
            // Divide by 32768f so Short.MIN_VALUE maps cleanly to -1.0f without overflow.
            out[i] = (samples[i] / PCM16_DIVISOR).coerceIn(-1f, 1f)
        }
        return out
    }

    fun toMono(interleaved: FloatArray, channelCount: Int): FloatArray {
        require(channelCount in 1..2) { "Unsupported channel count: $channelCount" }
        if (channelCount == 1 || interleaved.isEmpty()) return interleaved
        val frameCount = interleaved.size / channelCount
        val mono = FloatArray(frameCount)
        for (i in 0 until frameCount) {
            mono[i] = ((interleaved[i * 2] + interleaved[i * 2 + 1]) * 0.5f).coerceIn(-1f, 1f)
        }
        return mono
    }

    fun resampleLinear(
        input: FloatArray,
        fromSampleRateHz: Int,
        toSampleRateHz: Int = AudioFormatConfig.TARGET_SAMPLE_RATE_HZ,
    ): FloatArray {
        require(fromSampleRateHz > 0) { "fromSampleRateHz must be > 0" }
        require(toSampleRateHz > 0) { "toSampleRateHz must be > 0" }
        if (input.isEmpty() || fromSampleRateHz == toSampleRateHz) return input

        val ratio = fromSampleRateHz.toDouble() / toSampleRateHz.toDouble()
        val outputLength = ((input.size / ratio)).toInt().coerceAtLeast(1)
        val output = FloatArray(outputLength)
        val lastIndex = input.size - 1

        for (i in 0 until outputLength) {
            val srcPos = i * ratio
            val left = srcPos.toInt().coerceIn(0, lastIndex)
            val right = (left + 1).coerceIn(0, lastIndex)
            val frac = (srcPos - left).toFloat()
            output[i] = input[left] + (input[right] - input[left]) * frac
        }
        return output
    }

    fun calculateRms(samples: FloatArray, count: Int = samples.size): Float {
        val safeCount = count.coerceIn(0, samples.size)
        if (safeCount == 0) return 0f
        var sumSquares = 0.0
        for (i in 0 until safeCount) {
            val sample = samples[i]
            if (sample.isFinite()) {
                val d = sample.toDouble()
                sumSquares += d * d
            }
        }
        return sqrt(sumSquares / safeCount).toFloat()
    }
}
