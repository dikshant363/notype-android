package so.notype.android.feature.vocabulary

import so.notype.android.core.text.VocabularyEntry
import java.util.UUID

sealed interface VocabularyCodecError {
    data object PayloadTooLarge : VocabularyCodecError
    data object TooManyEntries : VocabularyCodecError
    data class InvalidFormat(val reason: String) : VocabularyCodecError
}

class VocabularyCodecException(val error: VocabularyCodecError) : Exception(error.toString())

/**
 * Pure Kotlin, zero-dependency, size-bounded JSON import/export codec for custom
 * vocabulary dictionaries. Preserves UTF-8 Devanagari, Gujarati, and Hinglish text
 * safely while rejecting oversized or malformed payloads (`PRIVACY_THREAT_MODEL.md` T9).
 */
object VocabularyCodec {
    const val MAX_BYTES = 256 * 1024
    const val MAX_ENTRIES = 2_000
    const val MAX_STRING_LENGTH = 120

    fun exportJson(entries: List<VocabularyEntry>): String {
        val bounded = entries.take(MAX_ENTRIES)
        val sb = StringBuilder()
        sb.append("{\n  \"schemaVersion\": 1,\n  \"entries\": [\n")
        bounded.forEachIndexed { index, entry ->
            sb.append("    {\n")
            sb.append("      \"preferredText\": \"").append(escapeJson(entry.preferredText)).append("\",\n")
            sb.append("      \"spokenVariant\": ")
            val spoken = entry.spokenVariant
            if (spoken != null) {
                sb.append("\"").append(escapeJson(spoken)).append("\"")
            } else {
                sb.append("null")
            }
            sb.append(",\n")
            sb.append("      \"languageCode\": \"").append(escapeJson(entry.languageCode)).append("\",\n")
            sb.append("      \"caseSensitive\": ").append(entry.caseSensitive).append(",\n")
            sb.append("      \"pronunciationHint\": ")
            val hint = entry.pronunciationHint
            if (hint != null) {
                sb.append("\"").append(escapeJson(hint)).append("\"")
            } else {
                sb.append("null")
            }
            sb.append("\n    }")
            if (index < bounded.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  ]\n}")
        return sb.toString()
    }

    fun importJson(json: String): Result<List<VocabularyEntry>> {
        if (json.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
            return Result.failure(VocabularyCodecException(VocabularyCodecError.PayloadTooLarge))
        }
        return try {
            val root = SimpleJsonParser(json).parseObject()
            val rawEntries = root["entries"] as? List<*>
                ?: return Result.failure(
                    VocabularyCodecException(VocabularyCodecError.InvalidFormat("Missing 'entries' array")),
                )
            if (rawEntries.size > MAX_ENTRIES) {
                return Result.failure(VocabularyCodecException(VocabularyCodecError.TooManyEntries))
            }

            val parsed = ArrayList<VocabularyEntry>(rawEntries.size)
            for (item in rawEntries) {
                val obj = item as? Map<*, *>
                    ?: return Result.failure(
                        VocabularyCodecException(VocabularyCodecError.InvalidFormat("Entry must be an object")),
                    )
                val preferredRaw = obj["preferredText"] as? String
                    ?: return Result.failure(
                        VocabularyCodecException(VocabularyCodecError.InvalidFormat("Entry missing 'preferredText'")),
                    )
                val preferred = InMemoryVocabularyRepository.sanitizeTerm(preferredRaw)
                    ?: continue
                val spoken = (obj["spokenVariant"] as? String)?.let(InMemoryVocabularyRepository::sanitizeTerm)
                val hint = (obj["pronunciationHint"] as? String)?.let(InMemoryVocabularyRepository::sanitizeTerm)
                val lang = InMemoryVocabularyRepository.normalizeLanguageCode(obj["languageCode"] as? String ?: "*")
                val caseSensitive = obj["caseSensitive"] as? Boolean ?: false

                parsed.add(
                    VocabularyEntry(
                        id = UUID.randomUUID().toString(),
                        preferredText = preferred,
                        spokenVariant = spoken,
                        languageCode = lang,
                        caseSensitive = caseSensitive,
                        pronunciationHint = hint,
                    ),
                )
            }
            Result.success(parsed)
        } catch (e: IllegalArgumentException) {
            Result.failure(
                VocabularyCodecException(VocabularyCodecError.InvalidFormat(e.message ?: "Malformed JSON")),
            )
        }
    }

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append(String.format("\\u%04x", ch.code)) else append(ch)
            }
        }
    }

    private class SimpleJsonParser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> {
                    expectWord("true")
                    true
                }
                'f' -> {
                    expectWord("false")
                    false
                }
                'n' -> {
                    expectWord("null")
                    null
                }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected token at index $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        val esc = src[pos++]
                        when (esc) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Unknown escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            if (pos < src.length && src[pos] == '.') {
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val raw = src.substring(start, pos)
            return raw.toLongOrNull() ?: raw.toDoubleOrNull()
                ?: throw IllegalArgumentException("Invalid number '$raw'")
        }

        private fun expectWord(word: String) {
            if (!src.startsWith(word, pos)) throw IllegalArgumentException("Expected '$word' at index $pos")
            pos += word.length
        }

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at index $pos")
            }
            pos++
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
