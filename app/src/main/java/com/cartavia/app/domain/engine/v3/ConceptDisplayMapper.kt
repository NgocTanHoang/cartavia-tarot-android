package com.cartavia.app.domain.engine.v3

import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Controlled localization mapper separating internal concept IDs / reasoning tags
 * from user-facing Vietnamese text.
 *
 * Guarantees that raw uppercase identifiers (e.g., CREATIVE_SPARK, EMOTIONAL_RECOVERY,
 * QUESTION_NEGATION_WITH_BRIGHT_CARDS, SHIFTING_POLARITY) are never surfaced to users.
 */
@Singleton
class ConceptDisplayMapper @Inject constructor() {

    data class LookupResult(
        val displayVi: String,
        val isFallback: Boolean,
        val missingConceptId: String? = null
    )

    private val missingDiagnostics = mutableSetOf<String>()

    fun displayVi(conceptId: String, kb: KnowledgeBaseV3): String =
        lookup(conceptId, kb).displayVi

    fun lookup(conceptId: String, kb: KnowledgeBaseV3): LookupResult {
        val normalized = conceptId.trim().uppercase()
        if (normalized.isEmpty()) {
            return LookupResult(displayVi = APPROVED_FALLBACK_VI, isFallback = true, missingConceptId = conceptId)
        }
        val fromKb = kb.concepts.firstOrNull { it.id.equals(normalized, ignoreCase = true) }?.labelVi
            ?.takeIf { it.isNotBlank() && !RAW_ID_REGEX.matches(it) }
        if (fromKb != null) {
            return LookupResult(displayVi = fromKb, isFallback = false)
        }
        val fromBuiltin = BUILTIN_FALLBACKS[normalized]
        if (fromBuiltin != null) {
            return LookupResult(displayVi = fromBuiltin, isFallback = false)
        }
        missingDiagnostics += normalized
        return LookupResult(displayVi = APPROVED_FALLBACK_VI, isFallback = true, missingConceptId = normalized)
    }

    fun drainMissingDiagnostics(): List<String> {
        val snapshot = missingDiagnostics.sorted()
        missingDiagnostics.clear()
        return snapshot
    }

    /**
     * Checks whether any text contains raw internal concept IDs or reasoning tags.
     */
    fun findLeakedIdentifiers(text: String): List<String> =
        INTERNAL_TAG_REGEX.findAll(text).map { it.value }.distinct().toList()

    companion object {
        const val APPROVED_FALLBACK_VI = "điều cần suy ngẫm"
        private val RAW_ID_REGEX = Regex("^[A-Z0-9_]{3,}$")
        private val INTERNAL_TAG_REGEX = Regex("\\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\\b")

        private val BUILTIN_FALLBACKS = mapOf(
            "EMOTIONAL_RECOVERY" to "phục hồi cảm xúc",
            "CREATIVE_SPARK" to "tia sáng ý tưởng",
            "BEGINNING" to "khởi đầu mới",
            "TRANSFORMATION" to "chuyển hóa",
            "STABILITY" to "nền tảng vững vàng",
            "BALANCE" to "sự cân bằng",
            "CLARITY" to "sự sáng tỏ",
            "PATIENCE" to "sự kiên nhẫn",
            "ACCEPTANCE" to "sự chấp nhận dịu dàng",
            "RECOGNITION" to "ghi nhận thành quả",
            "BOUNDARIES" to "ranh giới cá nhân",
            "HEALTHY_BOUNDARIES" to "ranh giới lành mạnh",
            "RESOURCE_MANAGEMENT" to "quản trị nguồn lực",
            "INTROSPECTION" to "tự vấn nội tâm",
            "TRUST" to "niềm tin thực tế",
            "SELF_TRUST" to "tin vào bản thân",
            "COMMUNICATION" to "đối thoại rõ ràng",
            "CONFLICT" to "sự cọ xát",
            "INNER_CONFLICT" to "giằng co nội tâm",
            "RECOVERY" to "sự hồi phục",
            "REST" to "nghỉ ngơi phục hồi",
            "CONNECTION" to "sự kết nối",
            "RECONCILIATION" to "hàn gắn đối thoại",
            "PERSPECTIVE_SHIFT" to "đổi góc nhìn",
            "QUESTION_NEGATION_WITH_BRIGHT_CARDS" to "sự thận trọng trước những tín hiệu tích cực",
            "SHIFTING_POLARITY" to "sự chuyển dịch sắc thái"
        )
    }
}
