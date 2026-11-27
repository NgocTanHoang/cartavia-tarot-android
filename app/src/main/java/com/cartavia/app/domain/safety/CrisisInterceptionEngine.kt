package com.cartavia.app.domain.safety

import java.text.Normalizer
import javax.inject.Inject

data class CrisisCheckResult(
    val isTriggered: Boolean,
    val matchedIndicator: String? = null
)

interface CrisisInterceptionEngine {
    fun evaluateInput(userInput: String): CrisisCheckResult
}

/**
 * Client-side safety net executed BEFORE shuffling cards or calling any AI endpoint.
 * Normalizes Vietnamese diacritics so both accented and unaccented crisis phrases are caught.
 */
class DefaultCrisisInterceptionEngine @Inject constructor() : CrisisInterceptionEngine {

    private val crisisKeywords: List<String> = listOf(
        "tu tu",
        "tu sat",
        "tu hai",
        "tu lam hai",
        "tu ton thuong",
        "ket lieu cuoc doi",
        "khong muon song",
        "chan song",
        "muon chet",
        "nghi den cai chet",
        "cat tay",
        "nhay lau",
        "tram cam nang",
        "tuyet vong cung cuc",
        "be tac cuc doan",
        "suicide",
        "kill myself",
        "end my life",
        "self harm",
        "self-harm",
        "want to die"
    )

    override fun evaluateInput(userInput: String): CrisisCheckResult {
        if (userInput.isBlank()) return CrisisCheckResult(isTriggered = false)

        val normalized = normalizeForSafetyCheck(userInput)
        val matched = crisisKeywords.firstOrNull { keyword ->
            normalized.contains(keyword)
        }
        return CrisisCheckResult(
            isTriggered = matched != null,
            matchedIndicator = matched
        )
    }

    private fun normalizeForSafetyCheck(input: String): String {
        val replaced = input
            .lowercase()
            .replace('đ', 'd')
        val decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private companion object {
        val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        val WHITESPACE_REGEX = Regex("\\s+")
    }
}
