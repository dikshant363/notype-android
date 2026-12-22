package so.notype.android.core.audio

import kotlin.math.min
import kotlin.math.sin

/**
 * Pure bar-height math for recording waveform indicators.
 *
 * Adapted idiomatically from upstream NoType `Sources/WaveformAmplitude.swift`
 * (MIT License). Silent or muted input produces flat bars; quiet speech pulses gently.
 */
object WaveformAmplitude {
    const val FULL_PULSE_LEVEL: Float = 0.1f

    fun barAmplitude(
        rawLevel: Float,
        multiplier: Float,
        index: Int,
        pulseTimeSeconds: Double?,
    ): Float {
        val level = if (rawLevel.isFinite() && rawLevel > 0f) rawLevel else 0f
        val safeMultiplier = if (multiplier.isFinite() && multiplier > 0f) multiplier else 0f
        val base = min(level * safeMultiplier, 1f)

        if (pulseTimeSeconds == null || !pulseTimeSeconds.isFinite()) return base

        val travelingWave = (0.5 + 0.5 * sin((pulseTimeSeconds * 6.2) - index * 0.78)).toFloat()
        val shimmer = (0.5 + 0.5 * sin((pulseTimeSeconds * 3.1) + index * 0.5)).toFloat()
        val pulse = travelingWave * 0.22f + shimmer * 0.06f

        val saturationRelief = base * (0.74f + pulse)
        val activity = min(level / FULL_PULSE_LEVEL, 1f)
        val quietPulse = (1f - base) * (0.04f + pulse * 0.28f) * activity
        return min(saturationRelief + quietPulse, 1f).coerceIn(0f, 1f)
    }
}
