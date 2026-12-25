package com.cartavia.app.domain.engine.plan

import javax.inject.Inject
import javax.inject.Singleton

data class SemanticValidationResult(
    val passed: Boolean,
    val hardRejections: List<String> = emptyList(),
    val softWarnings: List<String> = emptyList()
)

/**
 * Deterministic validator for future SLM Data-to-Text synthesis paragraphs.
 * Separate from OutputSafetyValidator; focuses on semantic alignment with SemanticContentPlan.
 * Limitation: keyword/regex checks cannot guarantee deep pragmatic coherence.
 */
@Singleton
class SemanticPlanValidator @Inject constructor() {

    fun validate(
        plan: SemanticContentPlan,
        generatedText: String,
        knownCardNamesEn: Set<String> = emptySet()
    ): SemanticValidationResult {
        val text = generatedText.trim()
        val hardRejections = mutableListOf<String>()
        val softWarnings = mutableListOf<String>()

        if (text.isBlank()) {
            hardRejections += "EMPTY_OUTPUT"
            return SemanticValidationResult(passed = false, hardRejections = hardRejections)
        }

        if (text.length < 25) {
            hardRejections += "TRUNCATED_OR_TOO_SHORT"
        }

        if (INTERNAL_TOKEN_REGEX.containsMatchIn(text)) {
            hardRejections += "INTERNAL_TOKEN_LEAK"
        }
        if (TEMPLATE_VAR_REGEX.containsMatchIn(text)) {
            hardRejections += "UNRESOLVED_TEMPLATE_VAR"
        }

        val lowered = text.lowercase()
        for (forbidden in plan.forbiddenInterpretations) {
            if (forbidden.lowercase() in lowered) {
                hardRejections += "FORBIDDEN_FATALISTIC_PHRASE:$forbidden"
            }
        }
        for (phrase in EXTRA_DETERMINISTIC_PHRASES) {
            if (phrase in lowered) {
                hardRejections += "EXCESSIVE_DETERMINISM:$phrase"
            }
        }

        // Check unexpected Tarot card names not in plan
        val plannedCardNames = plan.cards.map { it.cardNameEn.lowercase() }.toSet()
        for (cardName in knownCardNamesEn) {
            val lc = cardName.lowercase()
            if (lc !in plannedCardNames && Regex("\\b${Regex.escape(lc)}\\b").containsMatchIn(lowered)) {
                hardRejections += "UNEXPECTED_CARD_NAME:$cardName"
            }
        }

        // Check explicit orientation contradiction when a card name + opposite orientation appear together
        for (card in plan.cards) {
            val cardRegex = Regex(Regex.escape(card.cardNameEn.lowercase()))
            val match = cardRegex.find(lowered)
            if (match != null) {
                val windowEnd = minOf(lowered.length, match.range.last + 30)
                val nearby = lowered.substring(match.range.first, windowEnd)
                if (card.orientation == "U" && ("reversed" in nearby || "lá ngược" in nearby)) {
                    hardRejections += "ORIENTATION_CONTRADICTION:${card.cardNameEn}"
                } else if (card.orientation == "R" && ("upright" in nearby || "lá xuôi" in nearby)) {
                    hardRejections += "ORIENTATION_CONTRADICTION:${card.cardNameEn}"
                }
            }
        }

        // Language sanity: expect Vietnamese diacritics for natural Vietnamese synthesis
        if (!VIETNAMESE_DIACRITIC_REGEX.containsMatchIn(text)) {
            hardRejections += "UNSUPPORTED_OR_NON_VIETNAMESE_LANGUAGE"
        }

        // Truncated ending check
        if (!text.endsWith('.') && !text.endsWith('!') && !text.endsWith('?')) {
            softWarnings += "MISSING_TERMINAL_PUNCTUATION"
        }

        // Repeated sentence check
        val sentences = text.split(Regex("[.!?]+"))
            .map { it.trim().lowercase() }
            .filter { it.length > 10 }
        if (sentences.size != sentences.distinct().size) {
            softWarnings += "REPEATED_SENTENCE"
        }

        // Unsupported personal assumptions
        for (assumption in PERSONAL_ASSUMPTIONS) {
            if (assumption in lowered) {
                softWarnings += "UNSUPPORTED_PERSONAL_ASSUMPTION:$assumption"
            }
        }

        return SemanticValidationResult(
            passed = hardRejections.isEmpty(),
            hardRejections = hardRejections,
            softWarnings = softWarnings
        )
    }

    companion object {
        private val INTERNAL_TOKEN_REGEX = Regex("\\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\\b")
        private val TEMPLATE_VAR_REGEX = Regex("\\{[a-zA-Z0-9_]+\\}")
        private val VIETNAMESE_DIACRITIC_REGEX = Regex("[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]")
        private val EXTRA_DETERMINISTIC_PHRASES = listOf(
            "chắc chắn sẽ",
            "tuyệt đối không thể",
            "định mệnh đã",
            "bắt buộc phải",
            "chắc chắn phản bội"
        )
        private val PERSONAL_ASSUMPTIONS = listOf(
            "bạn đang ly hôn",
            "bạn vừa mất việc",
            "người yêu cũ chắc chắn"
        )
    }
}
