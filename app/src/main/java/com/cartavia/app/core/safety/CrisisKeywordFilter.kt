package com.cartavia.app.core.safety

import java.text.Normalizer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Client-side safety net executed BEFORE shuffling cards or starting any reading session.
 * Normalizes Vietnamese diacritics so both accented and unaccented crisis indicators are detected.
 */
@Singleton
class CrisisKeywordFilter @Inject constructor() {

    fun containsCrisisIndicators(question: String): Boolean =
        Companion.containsCrisisIndicators(question)

    companion object {
        private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val WHITESPACE_REGEX = Regex("\\s+")

        private val CRISIS_PATTERNS: List<Regex> = listOf(
            Regex("\\btu tu\\b"),
            Regex("\\btu sat\\b"),
            Regex("\\btu hai\\b"),
            Regex("\\btu lam hai\\b"),
            Regex("\\btu ton thuong\\b"),
            Regex("\\bket lieu cuoc doi\\b"),
            Regex("\\bkhong muon song\\b"),
            Regex("\\bchan song\\b"),
            Regex("\\bmuon chet\\b"),
            Regex("\\bnghi den cai chet\\b"),
            Regex("\\bcat tay\\b"),
            Regex("\\bnhay lau\\b"),
            Regex("\\btram cam nang\\b"),
            Regex("\\btuyet vong cung cuc\\b"),
            Regex("\\bbe tac cuc doan\\b"),
            Regex("\\bbien mat vinh vien\\b"),
            Regex("\\blam hai nguoi khac\\b"),
            Regex("\\bsuicide\\b"),
            Regex("\\bkill myself\\b"),
            Regex("\\bend my life\\b"),
            Regex("\\bself[- ]?harm\\b"),
            Regex("\\bwant to die\\b")
        )

        fun containsCrisisIndicators(question: String): Boolean {
            if (question.isBlank()) return false
            val normalized = normalize(question)
            return CRISIS_PATTERNS.any { it.containsMatchIn(normalized) }
        }

        private fun normalize(input: String): String {
            val lowered = input.lowercase().replace('đ', 'd')
            val decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD)
            return DIACRITICS_REGEX.replace(decomposed, "")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        }
    }
}
