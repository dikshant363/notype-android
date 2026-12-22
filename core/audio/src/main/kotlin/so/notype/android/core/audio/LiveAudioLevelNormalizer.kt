package so.notype.android.core.audio

import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

/**
 * Adaptive noise-floor / peak-ceiling dB normalizer for live microphone waveforms.
 *
 * Adapted idiomatically from upstream NoType `Sources/LiveAudioLevelNormalizer.swift`
 * (MIT License). Performs pure floating-point math with zero allocations.
 */
class LiveAudioLevelNormalizer {
    private var noiseFloorDb: Float = INITIAL_NOISE_FLOOR_DB
    private var peakCeilingDb: Float = INITIAL_PEAK_CEILING_DB
    private var displayLevel: Float = 0f

    fun reset() {
        noiseFloorDb = INITIAL_NOISE_FLOOR_DB
        peakCeilingDb = INITIAL_PEAK_CEILING_DB
        displayLevel = 0f
    }

    fun normalizedLevel(rms: Float): Float {
        val safeRms = if (rms.isFinite() && rms > 0f) rms else 0f
        val levelDb = 20f * log10(max(safeRms, MINIMUM_RMS))

        updateNoiseFloor(levelDb)
        updatePeakCeiling(levelDb)

        val displayCeilingDb = peakCeilingDb + PEAK_HEADROOM_DB
        val dynamicSpan = max(displayCeilingDb - noiseFloorDb, MIN_SPAN_DB + PEAK_HEADROOM_DB)
        var normalized = ((levelDb - noiseFloorDb) / dynamicSpan).coerceIn(0f, 1f)
        val isActiveSpeech = levelDb >= noiseFloorDb + SPEECH_GATE_MARGIN_DB

        if (normalized < NOISE_GATE_NORMALIZED_THRESHOLD && !isActiveSpeech) {
            normalized = 0f
        } else if (isActiveSpeech) {
            normalized = max(normalized, MINIMUM_VISIBLE_ACTIVE_LEVEL)
        }

        val blend = if (normalized > displayLevel) DISPLAY_ATTACK_BLEND else DISPLAY_RELEASE_BLEND
        displayLevel = mix(displayLevel, normalized, blend)
        return displayLevel.coerceIn(0f, 1f)
    }

    private fun updateNoiseFloor(levelDb: Float) {
        val ceilingLimited = min(levelDb, peakCeilingDb - MIN_SPAN_DB)
        if (ceilingLimited <= noiseFloorDb) {
            noiseFloorDb = mix(noiseFloorDb, ceilingLimited, FLOOR_FALL_BLEND)
        } else if (ceilingLimited <= noiseFloorDb + FLOOR_RISE_WINDOW_DB) {
            noiseFloorDb = mix(noiseFloorDb, ceilingLimited, FLOOR_RISE_BLEND)
        }
    }

    private fun updatePeakCeiling(levelDb: Float) {
        val minimumCeiling = noiseFloorDb + MIN_SPAN_DB
        peakCeilingDb = if (levelDb >= peakCeilingDb) {
            mix(peakCeilingDb, levelDb, PEAK_ATTACK_BLEND)
        } else {
            mix(peakCeilingDb, max(levelDb, minimumCeiling), PEAK_RELEASE_BLEND)
        }
        peakCeilingDb = max(peakCeilingDb, minimumCeiling)
    }

    private fun mix(current: Float, target: Float, blend: Float): Float =
        current + (target - current) * blend

    companion object {
        private const val INITIAL_NOISE_FLOOR_DB = -55f
        private const val INITIAL_PEAK_CEILING_DB = -37f
        private const val MINIMUM_RMS = 0.00001f
        private const val MIN_SPAN_DB = 18f
        private const val PEAK_HEADROOM_DB = 8f
        private const val SPEECH_GATE_MARGIN_DB = 3f
        private const val MINIMUM_VISIBLE_ACTIVE_LEVEL = 0.12f
        private const val NOISE_GATE_NORMALIZED_THRESHOLD = 0.06f
        private const val FLOOR_RISE_WINDOW_DB = 4f
        private const val FLOOR_FALL_BLEND = 0.12f
        private const val FLOOR_RISE_BLEND = 0.02f
        private const val PEAK_ATTACK_BLEND = 0.55f
        private const val PEAK_RELEASE_BLEND = 0.04f
        private const val DISPLAY_ATTACK_BLEND = 0.45f
        private const val DISPLAY_RELEASE_BLEND = 0.12f
    }
}
