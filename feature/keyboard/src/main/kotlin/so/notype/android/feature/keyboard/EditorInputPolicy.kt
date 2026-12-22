package so.notype.android.feature.keyboard

/**
 * Evaluates Android `EditorInfo.inputType` and `EditorInfo.imeOptions` bitmasks using
 * pure constants so sensitive-field guards are directly JVM-unit-testable.
 */
object EditorInputPolicy {
    // Standard android.text.InputType bitmask constants.
    const val TYPE_MASK_CLASS = 0x0000000F
    const val TYPE_MASK_VARIATION = 0x00000FF0
    const val TYPE_CLASS_TEXT = 0x00000001
    const val TYPE_CLASS_NUMBER = 0x00000002

    const val TYPE_TEXT_FLAG_MULTI_LINE = 0x00020000
    const val TYPE_TEXT_VARIATION_PASSWORD = 0x00000080
    const val TYPE_TEXT_VARIATION_VISIBLE_PASSWORD = 0x00000090
    const val TYPE_TEXT_VARIATION_WEB_PASSWORD = 0x000000E0
    const val TYPE_NUMBER_VARIATION_PASSWORD = 0x00000010

    // Standard android.view.inputmethod.EditorInfo flag.
    const val IME_FLAG_NO_PERSONALIZED_LEARNING = 0x01000000

    data class EditorSafety(
        val isPasswordField: Boolean,
        val noPersonalizedLearning: Boolean,
        val isMultiline: Boolean,
    ) {
        val allowDictation: Boolean
            get() = !isPasswordField

        val allowHistoryPersistence: Boolean
            get() = !isPasswordField && !noPersonalizedLearning
    }

    fun evaluate(inputType: Int, imeOptions: Int): EditorSafety {
        val inputClass = inputType and TYPE_MASK_CLASS
        val variation = inputType and TYPE_MASK_VARIATION

        val isPassword = when (inputClass) {
            TYPE_CLASS_TEXT -> variation == TYPE_TEXT_VARIATION_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_WEB_PASSWORD
            TYPE_CLASS_NUMBER -> variation == TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }

        val noPersonalizedLearning = (imeOptions and IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        val isMultiline = inputClass == TYPE_CLASS_TEXT && (inputType and TYPE_TEXT_FLAG_MULTI_LINE) != 0

        return EditorSafety(
            isPasswordField = isPassword,
            noPersonalizedLearning = noPersonalizedLearning,
            isMultiline = isMultiline,
        )
    }
}
