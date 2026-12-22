package so.notype.android.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ContentRedactorTest {
    @Test
    fun describeTextOmitsActualContentAcrossScripts() {
        val samples = listOf(
            "secret password otp 123456",
            "नमस्ते दुनिया मेरा नाम आरव है",
            "નમસ્તે ગુજરાતી ટેસ્ટ વાક્ય",
            "yaar meeting 5pm pe reschedule kar dena",
        )
        for (sample in samples) {
            val described = ContentRedactor.describeText(sample)
            assertEquals("text(chars=${sample.length})", described)
            assertFalse("Redacted string must not contain plaintext", described.contains(sample))
        }
    }

    @Test
    fun describeAudioReturnsStructuralMetadataOnly() {
        assertEquals("audio(samples=0, rateHz=16000)", ContentRedactor.describeAudio(0))
        assertEquals("audio(samples=32000, rateHz=16000)", ContentRedactor.describeAudio(32_000, 16_000))
        assertEquals("audio(samples=48000, rateHz=48000)", ContentRedactor.describeAudio(48_000, 48_000))
    }
}
