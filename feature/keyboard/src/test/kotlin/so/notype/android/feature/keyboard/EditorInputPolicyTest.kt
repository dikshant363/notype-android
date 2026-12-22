package so.notype.android.feature.keyboard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorInputPolicyTest {

    @Test
    fun normalAndMultilineTextFieldsAllowDictationAndHistory() {
        val plain = EditorInputPolicy.evaluate(EditorInputPolicy.TYPE_CLASS_TEXT, 0)
        assertTrue(plain.allowDictation)
        assertTrue(plain.allowHistoryPersistence)
        assertFalse(plain.isMultiline)

        val multi = EditorInputPolicy.evaluate(
            EditorInputPolicy.TYPE_CLASS_TEXT or EditorInputPolicy.TYPE_TEXT_FLAG_MULTI_LINE,
            0,
        )
        assertTrue(multi.allowDictation)
        assertTrue(multi.isMultiline)
    }

    @Test
    fun passwordFieldsBlockDictationAndPersistence() {
        val textPwd = EditorInputPolicy.evaluate(
            EditorInputPolicy.TYPE_CLASS_TEXT or EditorInputPolicy.TYPE_TEXT_VARIATION_PASSWORD,
            0,
        )
        val visiblePwd = EditorInputPolicy.evaluate(
            EditorInputPolicy.TYPE_CLASS_TEXT or EditorInputPolicy.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            0,
        )
        val webPwd = EditorInputPolicy.evaluate(
            EditorInputPolicy.TYPE_CLASS_TEXT or EditorInputPolicy.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            0,
        )
        val pinPwd = EditorInputPolicy.evaluate(
            EditorInputPolicy.TYPE_CLASS_NUMBER or EditorInputPolicy.TYPE_NUMBER_VARIATION_PASSWORD,
            0,
        )

        for (safety in listOf(textPwd, visiblePwd, webPwd, pinPwd)) {
            assertTrue(safety.isPasswordField)
            assertFalse(safety.allowDictation)
            assertFalse(safety.allowHistoryPersistence)
        }
    }

    @Test
    fun noPersonalizedLearningAllowsDictationWithoutPersistence() {
        val safety = EditorInputPolicy.evaluate(
            EditorInputPolicy.TYPE_CLASS_TEXT,
            EditorInputPolicy.IME_FLAG_NO_PERSONALIZED_LEARNING,
        )
        assertTrue(safety.allowDictation)
        assertTrue(safety.noPersonalizedLearning)
        assertFalse(safety.allowHistoryPersistence)
    }
}
