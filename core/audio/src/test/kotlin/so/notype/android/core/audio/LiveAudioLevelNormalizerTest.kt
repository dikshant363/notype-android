package so.notype.android.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveAudioLevelNormalizerTest {

    @Test
    fun silenceStaysAtZero() {
        val normalizer = LiveAudioLevelNormalizer()
        repeat(10) {
            assertEquals(0f, normalizer.normalizedLevel(0f), 1e-6f)
        }
    }

    @Test
    fun nonFiniteInputsDoNotProduceNaN() {
        val normalizer = LiveAudioLevelNormalizer()
        assertEquals(0f, normalizer.normalizedLevel(Float.NaN), 1e-6f)
        assertEquals(0f, normalizer.normalizedLevel(Float.POSITIVE_INFINITY), 1e-6f)
        assertEquals(0f, normalizer.normalizedLevel(-1f), 1e-6f)
    }

    @Test
    fun activeSpeechRisesIntoVisibleRangeAndCapsAtOne() {
        val normalizer = LiveAudioLevelNormalizer()
        var level = 0f
        repeat(12) {
            level = normalizer.normalizedLevel(0.08f)
        }
        assertTrue("Expected active speech level >= 0.12, got $level", level >= 0.12f)
        assertTrue("Expected level <= 1.0, got $level", level <= 1f)

        repeat(20) {
            level = normalizer.normalizedLevel(1.0f)
        }
        assertTrue("Expected loud level in [0.5, 1.0], got $level", level in 0.5f..1f)
    }

    @Test
    fun resetRestoresZeroDisplayLevel() {
        val normalizer = LiveAudioLevelNormalizer()
        repeat(5) { normalizer.normalizedLevel(0.2f) }
        normalizer.reset()
        assertEquals(0f, normalizer.normalizedLevel(0f), 1e-6f)
    }
}
