package so.notype.android.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageModeTest {

    @Test
    fun defaultScriptsPreserveNativeIndicScripts() {
        assertEquals(ScriptMode.LATIN, LanguageMode.EN.defaultScript)
        assertEquals(ScriptMode.DEVANAGARI, LanguageMode.HI.defaultScript)
        assertEquals(ScriptMode.GUJARATI, LanguageMode.GU.defaultScript)
        assertEquals(ScriptMode.MIXED_AUTO, LanguageMode.HI_EN.defaultScript)
    }

    @Test
    fun hinglishIsMarkedAsCodeSwitching() {
        assertTrue(LanguageMode.HI_EN.supportsCodeSwitching)
        assertEquals("hi-en", LanguageMode.HI_EN.code)
        assertEquals(LanguageMode.HI_EN, LanguageMode.fromCode("HI-EN"))
    }

    @Test
    fun unknownLanguageCodeReturnsNull() {
        assertNull(LanguageMode.fromCode("unknown"))
        assertNull(LanguageMode.fromCode("   "))
    }

    @Test
    fun allPrimaryModesRoundTripByCode() {
        for (mode in LanguageMode.entries) {
            assertEquals(mode, LanguageMode.fromCode(mode.code))
        }
    }
}
