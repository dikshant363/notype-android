package so.notype.android.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PcmAudioProcessorTest {

    @Test
    fun validateFormatAcceptsSupportedAndRejectsInvalidConfigs() {
        assertEquals(FormatValidationResult.Valid, PcmAudioProcessor.validateFormat(AudioFormatConfig(16_000, 1, 16)))
        assertEquals(FormatValidationResult.Valid, PcmAudioProcessor.validateFormat(AudioFormatConfig(48_000, 2, 16)))

        assertTrue(PcmAudioProcessor.validateFormat(AudioFormatConfig(8_000, 1, 16)) is FormatValidationResult.Invalid)
        assertTrue(PcmAudioProcessor.validateFormat(AudioFormatConfig(16_000, 3, 16)) is FormatValidationResult.Invalid)
        assertTrue(PcmAudioProcessor.validateFormat(AudioFormatConfig(16_000, 1, 8)) is FormatValidationResult.Invalid)
    }

    @Test
    fun pcm16ToFloat32HandlesMinZeroMaxWithoutOverflow() {
        val pcm = shortArrayOf(Short.MIN_VALUE, 0, Short.MAX_VALUE)
        val out = PcmAudioProcessor.pcm16ToFloat32(pcm)
        assertEquals(-1.0f, out[0], 1e-6f)
        assertEquals(0.0f, out[1], 1e-6f)
        assertTrue(out[2] in 0.9999f..1.0f)
    }

    @Test
    fun toMonoAveragesStereoChannels() {
        val stereo = floatArrayOf(1.0f, -1.0f, 0.5f, 0.5f, -0.4f, -0.2f)
        val mono = PcmAudioProcessor.toMono(stereo, channelCount = 2)
        assertEquals(3, mono.size)
        assertEquals(0.0f, mono[0], 1e-6f)
        assertEquals(0.5f, mono[1], 1e-6f)
        assertEquals(-0.3f, mono[2], 1e-6f)
    }

    @Test
    fun resample48kTo16kReducesLengthByThreeAndPreservesDc() {
        val dc = FloatArray(4_800) { 0.42f }
        val resampled = PcmAudioProcessor.resampleLinear(dc, fromSampleRateHz = 48_000, toSampleRateHz = 16_000)
        assertEquals(1_600, resampled.size)
        for (s in resampled) {
            assertEquals(0.42f, s, 1e-5f)
        }
    }

    @Test
    fun resample44100To16kProducesExpectedLengthAndNonZeroSineEnergy() {
        val sine44k = FloatArray(4_410) { i -> sin(2.0 * PI * 440.0 * i / 44_100.0).toFloat() * 0.5f }
        val resampled = PcmAudioProcessor.resampleLinear(sine44k, fromSampleRateHz = 44_100, toSampleRateHz = 16_000)
        assertEquals(1_600, resampled.size)
        val rms = PcmAudioProcessor.calculateRms(resampled)
        assertTrue("Expected sine RMS near 0.35, got $rms", rms in 0.30f..0.40f)
    }

    @Test
    fun calculateRmsHandlesEmptyAndNonFiniteValues() {
        assertEquals(0f, PcmAudioProcessor.calculateRms(FloatArray(0)), 1e-6f)
        assertEquals(0f, PcmAudioProcessor.calculateRms(floatArrayOf(0f, 0f, 0f)), 1e-6f)
        assertEquals(1f, PcmAudioProcessor.calculateRms(floatArrayOf(1f, -1f)), 1e-5f)
        assertTrue(PcmAudioProcessor.calculateRms(floatArrayOf(Float.NaN, 1f)).isFinite())
    }
}
