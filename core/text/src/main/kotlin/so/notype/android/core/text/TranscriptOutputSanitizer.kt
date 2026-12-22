package so.notype.android.core.text

import java.util.Locale

/**
 * Deterministic safety guards for post-processed / optional local LLM outputs.
 *
 * Adapted idiomatically from upstream NoType `Sources/TranscriptTextCore.swift`
 * (MIT License).
 */
object TranscriptOutputSanitizer {
    const val MINIMUM_CHARS_TO_DISTRUST_EMPTY_CLEANUP = 60

    private val assistantPreamblePattern = Regex(
        """(?i)^\s*(sure|certainly|absolutely|here(?:'s| is)|i(?:'d| would) be happy to|i can)\b""",
    )

    private val instructionMarkers: Set<String> = setOf(
        "ask", "answer", "compose", "create", "draft", "email", "generate", "make",
        "message", "prompt", "reply", "respond", "response", "summarize", "tell",
        "translate", "write", "claude", "chatgpt", "ai", "llm",
    )

    private val englishStopWords: Set<String> = setOf(
        "a", "an", "and", "are", "as", "at", "be", "but", "by", "can", "could",
        "for", "from", "had", "has", "have", "he", "her", "him", "his", "i", "if",
        "in", "into", "is", "it", "its", "just", "me", "my", "of", "on", "or", "our",
        "please", "she", "so", "that", "the", "their", "them", "then", "there", "this",
        "to", "um", "uh", "was", "we", "were", "what", "when", "where", "who", "with",
        "would", "you", "your",
    )

    fun postProcessedTranscript(value: String): String {
        var result = value.trim()
        if (result.isEmpty()) return ""
        if (result.startsWith("\"") && result.endsWith("\"") && result.length > 1) {
            result = result.substring(1, result.length - 1).trim()
        }
        return if (result == "EMPTY") "" else result
    }

    fun shouldDistrustEmptyCleanup(rawTranscript: String): Boolean =
        rawTranscript.count { it.isLetterOrDigit() } >= MINIMUM_CHARS_TO_DISTRUST_EMPTY_CLEANUP

    fun echoesPrompt(
        output: String,
        rawTranscript: String,
        promptParts: List<String>,
    ): Boolean {
        val unspoken = passages(output) - passages(rawTranscript)
        if (unspoken.isEmpty()) return false
        return promptParts.any { unspoken.intersect(passages(it)).isNotEmpty() }
    }

    fun appearsToHaveExecutedInstruction(
        rawTranscript: String,
        cleanedTranscript: String,
        outputLanguage: String = "",
    ): Boolean {
        if (outputLanguage.isNotBlank()) return false
        val rawTokens = significantTokens(rawTranscript)
        val cleanedTokens = significantTokens(cleanedTranscript)
        if (rawTokens.isEmpty() || cleanedTokens.isEmpty()) return false

        val rawMarkers = rawTokens.intersect(instructionMarkers)
        if (rawMarkers.isEmpty()) return false

        val preservedMarkers = rawMarkers.intersect(cleanedTokens)
        val overlapRatio = rawTokens.intersect(cleanedTokens).size.toDouble() / rawTokens.size.toDouble()
        val cleanedHasPreamble = assistantPreamblePattern.containsMatchIn(cleanedTranscript)
        val rawHasPreamble = assistantPreamblePattern.containsMatchIn(rawTranscript)

        return (cleanedHasPreamble && !rawHasPreamble) || (preservedMarkers.isEmpty() && overlapRatio < 0.35)
    }

    private fun passages(value: String): Set<String> {
        val width = 12
        val tokens = value.lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        if (tokens.size < width) return emptySet()
        return (0..(tokens.size - width)).mapTo(HashSet()) { start ->
            tokens.subList(start, start + width).joinToString(" ")
        }
    }

    private fun significantTokens(text: String): Set<String> =
        text.lowercase(Locale.ROOT)
            .split(Regex("""[^\p{L}\p{M}\p{N}]+"""))
            .filter { it.length > 1 && it !in englishStopWords }
            .toSet()
}
