package so.notype.android.feature.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import so.notype.android.core.common.DeviceProfile
import so.notype.android.core.common.LanguageMode

class ModelCatalogueAndMatcherTest {

    @Test
    fun catalogueCoversEnglishHindiGujaratiAndHinglishWithUnverifiedChecksumsHonest() {
        for (lang in LanguageMode.entries) {
            assertTrue("Missing model for $lang", ModelCatalogue.modelsForLanguage(lang).isNotEmpty())
        }
        for (pack in ModelCatalogue.entries) {
            assertEquals("UNKNOWN", pack.benchmarkStatus)
            assertFalse("Unpinned pack must not claim verified checksums", pack.hasVerifiedChecksums)
        }
    }

    @Test
    fun capabilityMatcherClassifiesProfilesCleanly() {
        assertEquals(DeviceProfile.LOW_MEMORY, DeviceCapabilityMatcher.classifyProfile(3_500L, listOf("arm64-v8a")))
        assertEquals(DeviceProfile.LOW_MEMORY, DeviceCapabilityMatcher.classifyProfile(8_000L, listOf("armeabi-v7a")))
        assertEquals(DeviceProfile.BALANCED, DeviceCapabilityMatcher.classifyProfile(6_000L, listOf("arm64-v8a")))
        assertEquals(DeviceProfile.HIGH_PERFORMANCE, DeviceCapabilityMatcher.classifyProfile(12_000L, listOf("arm64-v8a")))
    }
}
