package so.notype.android.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards privacy and schema invariants of [NotypeDatabase] on the JVM without requiring
 * an Android emulator or SQLite native runtime.
 */
class DatabaseSchemaContractTest {

    @Test
    fun databaseNameAndInitialVersionAreStable() {
        assertEquals("notype_offline.db", NotypeDatabase.DATABASE_NAME)
        assertEquals(1, NotypeDatabase.SCHEMA_VERSION)
        assertEquals(NotypeDatabase.SCHEMA_VERSION - 1, NotypeDatabase.MIGRATIONS.size)
    }

    @Test
    fun transcriptHistoryEntityExcludesAudioAndSensitiveContextFields() {
        val fieldNames = TranscriptHistoryEntity::class.java.declaredFields.map { it.name.lowercase() }
        val forbiddenSubstrings = listOf(
            "audio",
            "pcm",
            "wav",
            "screenshot",
            "windowtitle",
            "prompt",
            "clipboard",
            "password",
        )
        for (field in fieldNames) {
            for (forbidden in forbiddenSubstrings) {
                assertTrue(
                    "TranscriptHistoryEntity must not store '$forbidden' (found field '$field')",
                    !field.contains(forbidden),
                )
            }
        }
    }

    @Test
    fun userPreferencesDefaultToPrivacyPreservingValues() {
        val defaults = UserPreferences()
        assertEquals(false, defaults.localLlmEnabled)
        assertEquals(false, defaults.removeFillers)
        assertEquals(RetentionPolicy.THIRTY_DAYS, defaults.retentionPolicy)
    }
}
