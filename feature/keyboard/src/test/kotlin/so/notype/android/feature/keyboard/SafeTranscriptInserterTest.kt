package so.notype.android.feature.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SafeTranscriptInserterTest {
    private val normalSafety = EditorInputPolicy.evaluate(EditorInputPolicy.TYPE_CLASS_TEXT, 0)
    private val passwordSafety = EditorInputPolicy.evaluate(
        EditorInputPolicy.TYPE_CLASS_TEXT or EditorInputPolicy.TYPE_TEXT_VARIATION_PASSWORD,
        0,
    )

    @Test
    fun commitsWhenEditorSessionMatches() {
        val target = FakeTarget()
        val inserter = SafeTranscriptInserter()
        val outcome = inserter.insertIfSameEditor(
            text = "Hello world",
            startedEditorSessionId = 5L,
            currentEditorSessionId = 5L,
            currentSafety = normalSafety,
            target = target,
        )
        assertEquals(InsertOutcome.Committed, outcome)
        assertEquals(listOf("Hello world"), target.committed)
        assertEquals("Hello world", inserter.lastTranscript)
    }

    @Test
    fun editorChangeHoldsForPasteAgainWithoutWrongInsertion() {
        val target = FakeTarget()
        val inserter = SafeTranscriptInserter()
        val outcome = inserter.insertIfSameEditor(
            text = "Private reply",
            startedEditorSessionId = 1L,
            currentEditorSessionId = 2L,
            currentSafety = normalSafety,
            target = target,
        )
        assertEquals(InsertOutcome.HeldForPasteAgainEditorChanged, outcome)
        assertTrueEmpty(target.committed)

        val pasteOutcome = inserter.pasteAgain(normalSafety, target)
        assertEquals(InsertOutcome.Committed, pasteOutcome)
        assertEquals(listOf("Private reply"), target.committed)
    }

    @Test
    fun passwordFieldBlocksInsertionAndPasteAgain() {
        val target = FakeTarget()
        val inserter = SafeTranscriptInserter()
        val outcome = inserter.insertIfSameEditor("secret", 1L, 1L, passwordSafety, target)
        assertEquals(InsertOutcome.BlockedPasswordField, outcome)
        assertTrueEmpty(target.committed)
        assertEquals(InsertOutcome.BlockedPasswordField, inserter.pasteAgain(passwordSafety, target))

        inserter.clearLastTranscript()
        assertNull(inserter.lastTranscript)
    }

    @Test
    fun nullInputConnectionRetainsForPasteAgain() {
        val inserter = SafeTranscriptInserter()
        val outcome = inserter.insertIfSameEditor("Saved text", 3L, 3L, normalSafety, null)
        assertEquals(InsertOutcome.HeldForPasteAgainUnavailable, outcome)
        assertEquals("Saved text", inserter.lastTranscript)
    }

    private fun assertTrueEmpty(list: List<*>) {
        assertEquals(0, list.size)
    }

    private class FakeTarget : InputConnectionTarget {
        val committed = mutableListOf<String>()
        override fun commitTextBatch(text: String): Boolean {
            committed.add(text)
            return true
        }
        override fun deleteBeforeCursor(charCount: Int): Boolean = true
    }
}
