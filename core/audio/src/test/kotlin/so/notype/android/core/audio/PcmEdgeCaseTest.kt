package so.notype.android.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PcmEdgeCaseTest {

    @Test
    fun longSixtySecondSyntheticDictationMaintainsStableRms() {
        val sampleRate = 16_000
        val totalSamples = sampleRate * 60
        val signal = FloatArray(totalSamples) { i ->
            (sin(2.0 * PI * 300.0 * i / sampleRate) * 0.25).toFloat()
        }
        val rms = PcmAudioProcessor.calculateRms(signal)
        assertTrue("Expected finite RMS near 0.177, got $rms", rms in 0.16f..0.19f)
    }

    @Test
    fun resampleIdentityPreservesExactSamples() {
        val samples = floatArrayOf(-0.5f, 0.0f, 0.25f, 0.75f, 1.0f)
        val out = PcmAudioProcessor.resampleLinear(samples, fromSampleRateHz = 16_000, toSampleRateHz = 16_000)
        assertEquals(samples.size, out.size)
        for (i in samples.indices) {
            assertEquals(samples[i], out[i], 1e-6f)
        }
    }

    @Test
    fun toMonoHandlesEmptyAndSingleChannelWithoutMutation() {
        assertEquals(0, PcmAudioProcessor.toMono(FloatArray(0), channelCount = 2).size)
        val mono = floatArrayOf(0.1f, -0.2f, 0.3f)
        val out = PcmAudioProcessor.toMono(mono, channelCount = 1)
        assertEquals(3, out.size)
        assertEquals(-0.2f, out[1], 1e-6f)
    }

    @Test
    fun silenceWindowProducesZeroRms() {
        val silence = FloatArray(16_000) { 0f }
        assertEquals(0f, PcmAudioProcessor.calculateRms(silence), 1e-7f)
    }
}
