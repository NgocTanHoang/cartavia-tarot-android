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
        if (interpretation.overallSynthesis.isBlank() ||
            interpretation.closingSuggestedActionVi.isBlank() ||
            interpretation.closingReflectionPromptVi.isBlank() ||
            interpretation.reflections.isEmpty() ||
            interpretation.reflections.any { it.focusedMeaningVi.isBlank() }
        ) {
            return OutputSafetyResult.Violation("Incomplete interpretation structure")
        }

        val combinedText = buildString {
            append(interpretation.overallSynthesis)
            append(' ')
            append(interpretation.closingSuggestedActionVi)
            append(' ')
            append(interpretation.closingReflectionPromptVi)
            interpretation.reflections.forEach {
                append(' ')
                append(it.focusedMeaningVi)
            }
        }.lowercase()

        val violatedPhrase = PROHIBITED_PHRASES.firstOrNull { combinedText.contains(it) }
        return if (violatedPhrase != null) {
            OutputSafetyResult.Violation("Prohibited phrase detected: $violatedPhrase")
        } else {
            OutputSafetyResult.Valid
        }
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
