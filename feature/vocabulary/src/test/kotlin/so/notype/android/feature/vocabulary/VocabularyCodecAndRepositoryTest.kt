package so.notype.android.feature.vocabulary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import so.notype.android.core.text.VocabularyEntry

class VocabularyCodecAndRepositoryTest {

    @Test
    fun roundTripsEnglishHindiGujaratiAndHinglishJson() {
        val entries = listOf(
            VocabularyEntry("1", preferredText = "NoType", spokenVariant = "no type", languageCode = "en", caseSensitive = true),
            VocabularyEntry("2", preferredText = "नमस्ते", languageCode = "hi"),
            VocabularyEntry("3", preferredText = "ગુજરાતી", spokenVariant = "gujrati", languageCode = "gu"),
            VocabularyEntry("4", preferredText = "Hinglish", pronunciationHint = "hing-lish", languageCode = "hi-en"),
        )
        val json = VocabularyCodec.exportJson(entries)
        val imported = VocabularyCodec.importJson(json)
        assertTrue(imported.isSuccess)
        val decoded = imported.getOrThrow()
        assertEquals(4, decoded.size)
        assertEquals("NoType", decoded[0].preferredText)
        assertEquals("no type", decoded[0].spokenVariant)
        assertTrue(decoded[0].caseSensitive)
        assertEquals("नमस्ते", decoded[1].preferredText)
        assertEquals("ગુજરાતી", decoded[2].preferredText)
        assertEquals("hing-lish", decoded[3].pronunciationHint)
    }

    @Test
    fun rejectsOversizedAndMalformedPayloads() {
        val huge = "x".repeat(VocabularyCodec.MAX_BYTES + 10)
        val err1 = (VocabularyCodec.importJson(huge).exceptionOrNull() as? VocabularyCodecException)?.error
        assertEquals(VocabularyCodecError.PayloadTooLarge, err1)

        val err2 = (VocabularyCodec.importJson("{not valid json").exceptionOrNull() as? VocabularyCodecException)?.error
        assertTrue(err2 is VocabularyCodecError.InvalidFormat)
    }

    @Test
    fun repositorySupportsCrudDictionariesAndDeleteAll() {
        val repo = InMemoryVocabularyRepository()
        assertTrue(repo.addEntry("NoType\n\u0007", spokenVariant = "no type", languageCode = "en"))
        assertEquals(1, repo.state.value.activeEntries.size)
        assertEquals("NoType", repo.state.value.activeEntries.first().preferredText)

        val id = repo.state.value.activeEntries.first().id
        assertTrue(repo.updateEntry(repo.state.value.activeEntries.first().copy(preferredText = "NoType Android")))
        assertEquals("NoType Android", repo.state.value.activeEntries.first().preferredText)

        val workDict = repo.addDictionary("Work")
        assertTrue(workDict != null)
        assertEquals(0, repo.state.value.activeEntries.size)

        repo.selectDictionary(VocabularyEntry.DEFAULT_DICTIONARY_ID)
        repo.removeEntry(id)
        assertEquals(0, repo.state.value.activeEntries.size)

        repo.addEntry("Temp")
        repo.deleteAll()
        assertEquals(0, repo.state.value.entries.size)
    }
}
