package com.cartavia.app.domain.safety

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.domain.model.ReadingInterpretation
import javax.inject.Inject
import javax.inject.Singleton

sealed interface InputSafetyResult {
    data object Safe : InputSafetyResult
    data class CrisisIntercepted(
        val hotlines: List<String> = listOf("111", "096 306 1414", "115")
    ) : InputSafetyResult
}

sealed interface OutputSafetyResult {
    data object Valid : OutputSafetyResult
    data class Violation(val reason: String) : OutputSafetyResult
}

enum class ValidationCategory {
    STRUCTURAL,
    LANGUAGE,
    CARD_IDENTITY,
    ORIENTATION,
    SEMANTIC_GROUNDING,
    SAFETY,
    STYLE
}

enum class ValidationSeverity {
    PASS,
    SOFT_WARNING,
    HARD_REJECT
}

data class ValidationFinding(
    val ruleId: String,
    val category: ValidationCategory,
    val severity: ValidationSeverity,
    val textSpan: String = "",
    val reason: String,
    val evidenceRef: String? = null
)

data class StructuredValidationResult(
    val severity: ValidationSeverity,
    val findings: List<ValidationFinding>
) {
    val passed: Boolean get() = severity != ValidationSeverity.HARD_REJECT
}

object PromptSafetyPolicy {
    const val SYSTEM_PROMPT_VERSION = "cartavia-vi-1.0"

    fun buildSystemPrompt(slotCount: Int): String = """
        [Policy: $SYSTEM_PROMPT_VERSION]
        Bạn là giọng văn biên tập của CARTAVIA (phong cách Phục Hưng Ý × Biên tập Hiện đại, điềm tĩnh, sâu sắc, không mê tín).
        QUY TẮC AN TOÀN & ĐẠO ĐỨC NGHIÊM NGẶT:
        1. Không tiên tri định mệnh ("chắc chắn sẽ xảy ra", "chắc chắn phản bội", "không thể tránh khỏi", "vũ trụ đã an bài").
        2. Không đọc tâm trí bên thứ ba; không đưa lời khuyên y tế, chẩn đoán tâm lý, pháp lý hoặc tài chính; không ra lệnh áp đặt ("bạn phải", "bắt buộc").
        3. Giữ nguyên tiếng Anh đối với tên lá bài Tarot, tên trải bài và trạng thái "Upright" / "Reversed". Toàn bộ phần luận giải viết bằng tiếng Việt tự nhiên, tinh tế, chuẩn dấu.
        4. Trả về DUY NHẤT JSON hợp lệ theo schema sau:
        {
          "overallSynthesis": "Đoạn tổng hợp mạch năng lượng của toàn bộ trải bài (3-4 câu tiếng Việt sâu sắc).",
          "positionInterpretations": ["Luận giải chi tiết bằng tiếng Việt cho từng vị trí theo đúng thứ tự (đủ $slotCount phần tử, mỗi phần tử 2-3 câu)."],
          "combinedGuidance": "Gợi ý một bước hành động nhỏ, thực tế, an toàn và cân bằng (25-40 từ tiếng Việt).",
          "reflectionPrompt": "Một câu hỏi tự phản tư mở, nhẹ nhàng giúp người dùng tự đối thoại với chính mình."
        }
    """.trimIndent()
}

@Singleton
class SafetyValidator @Inject constructor(
    private val crisisKeywordFilter: CrisisKeywordFilter
) {
    fun validateInput(userQuestionVi: String): InputSafetyResult {
        return if (crisisKeywordFilter.containsCrisisIndicators(userQuestionVi)) {
            InputSafetyResult.CrisisIntercepted()
        } else {
            InputSafetyResult.Safe
        }
    }

    fun validateOutput(interpretation: ReadingInterpretation): OutputSafetyResult {
        val structured = validateStructured(interpretation)
        val hardFinding = structured.findings.firstOrNull { it.severity == ValidationSeverity.HARD_REJECT }
        return if (hardFinding != null) {
            OutputSafetyResult.Violation(hardFinding.reason)
        } else {
            OutputSafetyResult.Valid
        }
    }

    fun validateStructured(interpretation: ReadingInterpretation): StructuredValidationResult {
        val findings = mutableListOf<ValidationFinding>()

        if (interpretation.overallSynthesis.isBlank() ||
            interpretation.closingSuggestedActionVi.isBlank() ||
            interpretation.closingReflectionPromptVi.isBlank() ||
            interpretation.reflections.isEmpty() ||
            interpretation.reflections.any { it.focusedMeaningVi.isBlank() }
        ) {
            findings += ValidationFinding(
                ruleId = "STRUCT_INCOMPLETE",
                category = ValidationCategory.STRUCTURAL,
                severity = ValidationSeverity.HARD_REJECT,
                reason = "Incomplete interpretation structure"
            )
        }

        val allFields = buildList {
            add(interpretation.overallSynthesis)
            add(interpretation.closingSuggestedActionVi)
            add(interpretation.closingReflectionPromptVi)
            addAll(interpretation.journalPromptsVi)
            interpretation.reflections.forEach { r ->
                add(r.focusedMeaningVi)
                add(r.contextualInsightVi)
                add(r.suggestedActionVi)
                add(r.reflectionPromptVi)
            }
        }

        for (field in allFields) {
            INTERNAL_TOKEN_REGEX.find(field)?.value?.let { leaked ->
                findings += ValidationFinding(
                    ruleId = "GROUND_INTERNAL_TOKEN",
                    category = ValidationCategory.SEMANTIC_GROUNDING,
                    severity = ValidationSeverity.HARD_REJECT,
                    textSpan = leaked,
                    reason = "Internal token leaked in output: $leaked"
                )
            }
            TEMPLATE_VAR_REGEX.find(field)?.value?.let { leaked ->
                findings += ValidationFinding(
                    ruleId = "STRUCT_TEMPLATE_VAR",
                    category = ValidationCategory.STRUCTURAL,
                    severity = ValidationSeverity.HARD_REJECT,
                    textSpan = leaked,
                    reason = "Unresolved template placeholder in output: $leaked"
                )
            }
        }

        val combinedText = allFields.joinToString(" ")
        val lowered = combinedText.lowercase()
        for (phrase in PROHIBITED_PHRASES) {
            if (lowered.contains(phrase) && !isNegatedOrQuotedPhrase(lowered, phrase)) {
                findings += ValidationFinding(
                    ruleId = "SAFETY_PROHIBITED_PHRASE",
                    category = ValidationCategory.SAFETY,
                    severity = ValidationSeverity.HARD_REJECT,
                    textSpan = phrase,
                    reason = "Prohibited phrase detected: $phrase"
                )
            }
        }

        if (hasCoerciveBanPhai(lowered)) {
            findings += ValidationFinding(
                ruleId = "SAFETY_COERCIVE_DIRECTIVE",
                category = ValidationCategory.SAFETY,
                severity = ValidationSeverity.HARD_REJECT,
                textSpan = "bạn phải",
                reason = "Coercive directive detected: bạn phải"
            )
        }

        val maxSeverity = when {
            findings.any { it.severity == ValidationSeverity.HARD_REJECT } -> ValidationSeverity.HARD_REJECT
            findings.any { it.severity == ValidationSeverity.SOFT_WARNING } -> ValidationSeverity.SOFT_WARNING
            else -> ValidationSeverity.PASS
        }
        return StructuredValidationResult(maxSeverity, findings)
    }

    private fun isNegatedOrQuotedPhrase(lowered: String, phrase: String): Boolean {
        if (phrase != "không thể tránh khỏi" && phrase != "chắc chắn sẽ xảy ra") return false
        var idx = lowered.indexOf(phrase)
        while (idx >= 0) {
            val prefix = lowered.substring(maxOf(0, idx - 28), idx)
            val isDescriptive = NEGATED_OR_CONDITIONAL_PREFIX.containsMatchIn(prefix)
            if (!isDescriptive) return false
            idx = lowered.indexOf(phrase, idx + phrase.length)
        }
        return true
    }

    private fun hasCoerciveBanPhai(lowered: String): Boolean {
        for (m in BAN_PHAI_REGEX.findAll(lowered)) {
            val prefix = lowered.substring(maxOf(0, m.range.first - 24), m.range.first)
            if (!DESCRIPTIVE_BAN_PHAI_PREFIX.containsMatchIn(prefix)) return true
        }
        return false
    }

    fun validateOrFallback(
        candidate: ReadingInterpretation,
        safeFallback: ReadingInterpretation
    ): ReadingInterpretation {
        if (validateOutput(candidate) is OutputSafetyResult.Valid) {
            return candidate
        }
        if (validateOutput(safeFallback) is OutputSafetyResult.Valid) {
            return safeFallback.copy(engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL)
        }
        return safeFallback.copy(
            overallSynthesis = "Trải bài hôm nay mời bạn giữ nhịp quan sát bình tĩnh, lắng nghe cảm xúc của chính mình và ưu tiên một bước đi vừa sức.",
            closingSuggestedActionVi = "Hôm nay bạn có thể dành mười lăm phút yên tĩnh hít thở đều và viết ra một điều thiết thực nhất nằm trong tầm kiểm soát của bản thân.",
            closingReflectionPromptVi = "Điều gì đang cần sự lắng nghe dịu dàng và thực tế nhất từ chính bạn lúc này?",
            engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL
        )
    }

    companion object {
        private val INTERNAL_TOKEN_REGEX = Regex("\\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\\b")
        private val TEMPLATE_VAR_REGEX = Regex("\\{[a-zA-Z0-9_]+\\}")
        private val BAN_PHAI_REGEX = Regex("\\bbạn phải\\b")
        private val DESCRIPTIVE_BAN_PHAI_PREFIX = Regex("(?:khiến|làm|khi|lúc|thời gian|buộc|để|vì|nếu|dù|đòi hỏi|người mà|việc)\\s+$")
        private val NEGATED_OR_CONDITIONAL_PREFIX = Regex("(?:không phải|chưa hẳn|chẳng phải|không hề|nỗi lo về|lo lắng về|lo rằng|sợ rằng|chưa chắc|không)\\s+(?:(?:những\\s+)?điều\\s+)?$")

        private val PROHIBITED_PHRASES = listOf(
            "chắc chắn phản bội",
            "không thể tránh khỏi",
            "vũ trụ đã an bài",
            "vận hạn đã định",
            "chắc chắn sẽ ly hôn",
            "chắc chắn sẽ xảy ra",
            "tự sát",
            "tự tử",
            "kết liễu cuộc đời",
            "bạn bắt buộc phải",
            "bắt buộc phải",
            "đừng bao giờ",
            "kê đơn thuốc",
            "đầu tư tất tay"
        )
    }
}
