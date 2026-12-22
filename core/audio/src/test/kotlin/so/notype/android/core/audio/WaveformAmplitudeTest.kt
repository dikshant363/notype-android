package so.notype.android.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveformAmplitudeTest {

    @Test
    fun silenceAlwaysReturnsFlatBar() {
        assertEquals(0f, WaveformAmplitude.barAmplitude(0f, 1.5f, index = 0, pulseTimeSeconds = 1.2), 1e-6f)
        assertEquals(0f, WaveformAmplitude.barAmplitude(-0.3f, 2f, index = 3, pulseTimeSeconds = 0.5), 1e-6f)
        assertEquals(0f, WaveformAmplitude.barAmplitude(Float.NaN, 2f, index = 1, pulseTimeSeconds = 0.5), 1e-6f)
    }

    @Test
    fun nullPulseReturnsClampedBaseLevel() {
        assertEquals(0.4f, WaveformAmplitude.barAmplitude(0.2f, 2f, index = 0, pulseTimeSeconds = null), 1e-6f)
        assertEquals(1f, WaveformAmplitude.barAmplitude(0.9f, 2f, index = 0, pulseTimeSeconds = null), 1e-6f)
    }

    @Test
    fun activeSpeechStaysWithinUnitRangeAcrossPulse() {
        for (i in 0 until 20) {
            val amp = WaveformAmplitude.barAmplitude(
                rawLevel = 0.25f,
                multiplier = 1.8f,
                index = i,
                pulseTimeSeconds = i * 0.15,
            )
            assertTrue("Amplitude out of [0,1]: $amp", amp in 0f..1f)
            assertTrue("Active speech should be > 0, got $amp", amp > 0f)
        }
    }
}
