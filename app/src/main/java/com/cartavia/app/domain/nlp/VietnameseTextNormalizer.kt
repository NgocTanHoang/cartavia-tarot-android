package com.cartavia.app.domain.nlp

import java.text.Normalizer

object VietnameseTextNormalizer {

    private val whitespaceRegex = Regex("\\s+")
    private val nonWordRegex = Regex("[^\\p{L}\\p{Nd}\\s]")
    private val combiningMarksRegex = Regex("\\p{M}+")

    private val defaultAbbreviations: Map<String, String> = mapOf(
        "ko" to "không",
        "k" to "không",
        "dc" to "được",
        "đc" to "được",
        "cv" to "công việc",
        "ny" to "người yêu",
        "cty" to "công ty",
        "pv" to "phỏng vấn",
        "mn" to "mọi người",
        "ntn" to "như thế nào",
        "bh" to "bao giờ",
        "vs" to "với",
        "mik" to "mình",
        "mk" to "mình",
        "gd" to "gia đình",
        "bm" to "bố mẹ",
        "ck" to "chồng",
        "vk" to "vợ",
        "nc" to "nói chuyện"
    )

    fun normalize(
        rawText: String,
        extraAbbreviations: Map<String, String> = emptyMap()
    ): NormalizedVietnameseText {
        val nfc = Normalizer.normalize(rawText, Normalizer.Form.NFC).trim()
        val lowered = nfc.lowercase()
        val cleaned = nonWordRegex.replace(lowered, " ")
        val tokens = whitespaceRegex.split(cleaned)
            .filter { it.isNotBlank() }

        val mergedAbbr = if (extraAbbreviations.isEmpty()) {
            defaultAbbreviations
        } else {
            defaultAbbreviations + extraAbbreviations
        }

        val expandedTokens = tokens.map { token ->
            mergedAbbr[token] ?: token
        }
        val normalizedText = expandedTokens.joinToString(" ")
        val accentStripped = stripAccents(normalizedText)

        return NormalizedVietnameseText(
            rawText = rawText,
            normalizedText = normalizedText,
            accentStrippedText = accentStripped,
            tokens = expandedTokens
        )
    }

    fun stripAccents(text: String): String {
        val nfd = Normalizer.normalize(text, Normalizer.Form.NFD)
        return combiningMarksRegex.replace(nfd, "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
    }
}

data class NormalizedVietnameseText(
    val rawText: String,
    val normalizedText: String,
    val accentStrippedText: String,
    val tokens: List<String>
) {
    fun containsPhrase(phrase: String): Boolean {
        val normPhrase = VietnameseTextNormalizer.normalize(phrase).normalizedText
        if (normPhrase.isBlank()) return false
        val padded = " $normalizedText "
        if (padded.contains(" $normPhrase ")) return true
        val strippedPhrase = VietnameseTextNormalizer.stripAccents(normPhrase)
        return " $accentStrippedText ".contains(" $strippedPhrase ")
    }
}
