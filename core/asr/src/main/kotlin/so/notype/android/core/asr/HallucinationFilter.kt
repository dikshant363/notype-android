package so.notype.android.core.asr

import java.text.Normalizer
import java.util.Locale

/**
 * Conservative ASR silence-hallucination and subtitle-credit filter.
 *
 * Adapted idiomatically from upstream NoType `Sources/TranscriptTextCore.swift`
 * (MIT License). Suppression triggers ONLY on exact whole-utterance matches backed
 * by no-speech probability evidence (`>= 0.1`) or exact curated subtitle-credit lines.
 */
object HallucinationFilter {
    const val NO_SPEECH_THRESHOLD: Double = 0.1

    private val hallucinationPhrases: Set<String> = setOf(
        "thank you",
        "thank you for watching",
        "thank you very much",
        "thank you so much",
        "thanks for watching",
        "please subscribe",
        "like and subscribe",
        "subtitles by",
        "subtitles by the amara org community",
        "you",
    )

    private val normalizedCredits: Set<String> = listOf(
        "Subtitles by the Amara.org community",
        "Subtitles made by the community of Amara.org",
        "Subtitles created by the Amara.org community",
        "Untertitel im Auftrag des ZDF",
        "Untertitel im Auftrag des ZDF für funk",
        "Untertitelung im Auftrag des ZDF",
        "Untertitelung im Auftrag des ZDF für funk",
        "Untertitelung des ZDF",
        "Untertitelung des ZDF für funk",
        "Untertitel der Amara.org-Community",
        "Untertitelung aufgrund der Amara.org-Community",
        "Sous-titres réalisés par la communauté d'Amara.org",
        "Sous-titres réalisés para la communauté d'Amara.org",
        "Sous-titrage Société Radio-Canada",
        "Sous-titrage ST' 501",
        "Subtítulos realizados por la comunidad de Amara.org",
        "Subtítulos por la comunidad de Amara.org",
        "Subtitulado por la comunidad de Amara.org",
        "Sottotitoli creati dalla comunità Amara.org",
        "Sottotitoli e revisione a cura di QTSS",
        "Sottotitoli a cura di QTSS",
        "Legendas pela comunidade Amara.org",
        "Legendas pela comunidade de Amara.org",
        "Ondertitels ingediend door de Amara.org gemeenschap",
        "Ondertiteld door de Amara.org gemeenschap",
        "Ondertiteling door de Amara.org gemeenschap",
        "Napisy stworzone przez społeczność Amara.org",
        "Napisy wykonane przez społeczność Amara.org",
        "Undertekster av Ai-Media",
        "Undertekster af Ai-Media",
        "Altyazı M.K.",
        "Субтитры сделал DimaTorzok",
        "Субтитры создавал DimaTorzok",
        "Субтитры подготовлены сообществом Amara.org",
        "Редактор субтитров А.Синецкая Корректор А.Егорова",
        "字幕by索兰娅",
        "字幕由Amara.org社区提供",
        "字幕志愿者 杨茜茜",
        "ترجمة نانسي قنقر",
    ).map(::normalize).toSet()

    fun shouldSuppress(
        rawText: String,
        segments: List<TranscriptSegment>,
    ): Boolean {
        val normalized = normalize(rawText)
        if (normalized.isEmpty()) return false
        val matchesStock = normalized in hallucinationPhrases || isSubtitleCredit(rawText)
        if (!matchesStock || segments.isEmpty()) return false

        return segments.all { segment ->
            val p = segment.noSpeechProbability ?: return@all false
            p.isFinite() && p in NO_SPEECH_THRESHOLD..1.0
        }
    }

    fun isSubtitleCredit(text: String): Boolean {
        val normalized = normalize(text)
        if (normalized.isEmpty()) return false
        if (normalized in normalizedCredits) return true

        val lastSpace = normalized.lastIndexOf(' ')
        if (lastSpace <= 0) return false
        val tail = normalized.substring(lastSpace + 1)
        val isYear = tail.length == 4 &&
            tail.all { it in '0'..'9' } &&
            (tail.startsWith("19") || tail.startsWith("20"))
        if (!isYear) return false
        return normalized.substring(0, lastSpace) in normalizedCredits
    }

    internal fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFKD)
        val builder = StringBuilder(decomposed.length)
        var pendingSpace = false

        for (ch in decomposed) {
            val type = Character.getType(ch)
            if (type == Character.NON_SPACING_MARK.toInt()) continue
            if (ch.isLetterOrDigit()) {
                if (pendingSpace && builder.isNotEmpty()) builder.append(' ')
                pendingSpace = false
                builder.append(ch.lowercaseChar())
            } else {
                pendingSpace = true
            }
        }
        return Normalizer.normalize(builder.toString(), Normalizer.Form.NFC)
            .lowercase(Locale.ROOT)
    }
}
