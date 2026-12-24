package com.cartavia.app.domain.engine

import com.cartavia.app.core.theme.ThemePreferencesRepository
import com.cartavia.app.data.local.slm.LocalSlmInterpreter
import com.cartavia.app.data.remote.GeminiCallResult
import com.cartavia.app.data.remote.GeminiGateway
import com.cartavia.app.data.remote.GeminiModelCascade
import com.cartavia.app.data.remote.ModelQuotaTracker
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.safety.PromptSafetyPolicy
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class ResilientReadingInterpreter private constructor(
    private val offlineInterpreter: OfflineCompositionalInterpreter,
    private val geminiGateway: GeminiGateway,
    private val quotaTracker: ModelQuotaTracker,
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val safetyValidator: SafetyValidator,
    private val defaultApiKey: String,
    private val localSlmInterpreter: LocalSlmInterpreter?,
    @Suppress("UNUSED_PARAMETER") marker: Unit
) : ReadingInterpreter {

    @Inject
    constructor(
        offlineInterpreter: OfflineCompositionalInterpreter,
        geminiGateway: GeminiGateway,
        quotaTracker: ModelQuotaTracker,
        themePreferencesRepository: ThemePreferencesRepository,
        safetyValidator: SafetyValidator,
        localSlmInterpreter: LocalSlmInterpreter,
        @Named("defaultGeminiApiKey") defaultApiKey: String
    ) : this(
        offlineInterpreter = offlineInterpreter,
        geminiGateway = geminiGateway,
        quotaTracker = quotaTracker,
        themePreferencesRepository = themePreferencesRepository,
        safetyValidator = safetyValidator,
        defaultApiKey = defaultApiKey,
        localSlmInterpreter = localSlmInterpreter,
        marker = Unit
    )

    constructor(
        offlineInterpreter: OfflineCompositionalInterpreter,
        geminiGateway: GeminiGateway,
        quotaTracker: ModelQuotaTracker,
        themePreferencesRepository: ThemePreferencesRepository,
        safetyValidator: SafetyValidator,
        defaultApiKey: String
    ) : this(
        offlineInterpreter = offlineInterpreter,
        geminiGateway = geminiGateway,
        quotaTracker = quotaTracker,
        themePreferencesRepository = themePreferencesRepository,
        safetyValidator = safetyValidator,
        defaultApiKey = defaultApiKey,
        localSlmInterpreter = null,
        marker = Unit
    )

    override fun supportsAsyncCloudGeneration(): Boolean = true

    override fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?
    ): ReadingInterpretation = offlineInterpreter.interpret(
        spread = spread,
        drawnCards = drawnCards,
        focus = focus,
        emotionalProbe = emotionalProbe
    )

    override suspend fun interpretAsync(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?,
        userQuestionVi: String
    ): ReadingInterpretation {
        val baseline = offlineInterpreter.interpret(
            spread = spread,
            drawnCards = drawnCards,
            focus = focus,
            emotionalProbe = emotionalProbe
        )

        val useAi = runCatching { themePreferencesRepository.useAiInterpretation.first() }
            .getOrDefault(true)
        val customKey = runCatching { themePreferencesRepository.customGeminiApiKey.first().trim() }
            .getOrDefault("")
        val effectiveApiKey = customKey.ifBlank { defaultApiKey.trim() }

        if (useAi && effectiveApiKey.isNotBlank()) {
            val systemPrompt = PromptSafetyPolicy.buildSystemPrompt(spread.type.cardCount)
            val userPrompt = buildUserPrompt(
                spread = spread,
                drawnCards = drawnCards,
                focus = focus,
                emotionalProbe = emotionalProbe,
                userQuestionVi = userQuestionVi,
                baseline = baseline
            )

            for (model in GeminiModelCascade.orderedModels) {
                if (!quotaTracker.isAvailable(model.id)) {
                    continue
                }

                when (
                    val result = runCatching {
                        geminiGateway.generateReading(
                            modelId = model.id,
                            apiKey = effectiveApiKey,
                            systemPrompt = systemPrompt,
                            userPrompt = userPrompt
                        )
                    }.getOrElse { GeminiCallResult.Failure(message = it.message ?: "Unexpected failure") }
                ) {
                    is GeminiCallResult.Success -> {
                        val payload = result.payload
                        val mergedReflections = baseline.reflections.mapIndexed { index, reflection ->
                            val aiSlot = payload.positionInterpretations.getOrNull(index)?.trim()
                            if (!aiSlot.isNullOrBlank()) {
                                reflection.copy(focusedMeaningVi = aiSlot)
                            } else {
                                reflection
                            }
                        }
                        val aiCandidate = baseline.copy(
                            reflections = mergedReflections,
                            overallSynthesis = payload.overallSynthesis.trim(),
                            closingSuggestedActionVi = payload.combinedGuidance.trim(),
                            closingReflectionPromptVi = payload.reflectionPrompt.trim(),
                            engineSourceLabel = model.displayName
                        )
                        return safetyValidator.validateOrFallback(aiCandidate, baseline)
                    }

                    is GeminiCallResult.QuotaOrServiceUnavailable -> {
                        quotaTracker.markQuotaOrServerFailure(model.id)
                    }

                    is GeminiCallResult.Failure -> {
                        // Continue seamlessly to the next model in the cascade.
                    }
                }
            }
        }

        // Tier 2: Offline Upgrade (Local SLM via LiteRT-LM if enabled and model file is present)
        val useLocalSlm = runCatching { themePreferencesRepository.useLocalSlm.first() }
            .getOrDefault(false)
        val slm = localSlmInterpreter
        if (useLocalSlm && slm != null) {
            val slmResult = runCatching {
                slm.interpretAsync(
                    spread = spread,
                    drawnCards = drawnCards,
                    focus = focus,
                    emotionalProbe = emotionalProbe,
                    userQuestionVi = userQuestionVi
                )
            }.getOrNull()
            if (slmResult != null && slmResult.engineSourceLabel != ReadingInterpretation.OFFLINE_SOURCE_LABEL) {
                return slmResult
            }
        }

        return baseline.copy(engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL)
    }

    private fun buildSystemPrompt(slotCount: Int): String = """
        Bạn là giọng văn biên tập của CARTAVIA (phong cách Phục Hưng Ý × Biên tập Hiện đại, điềm tĩnh, sâu sắc, không mê tín).
        QUY TẮC NGHIÊM NGẶT:
        1. Không tiên tri định mệnh ("vũ trụ đã an bài", "chắc chắn xảy ra"), không đưa lời khuyên y tế/pháp lý/tài chính, không ra lệnh áp đặt ("bạn phải", "bắt buộc").
        2. Giữ nguyên tiếng Anh đối với tên lá bài Tarot, tên trải bài và trạng thái "Upright" / "Reversed". Toàn bộ phần luận giải viết bằng tiếng Việt tự nhiên, tinh tế, chuẩn dấu.
        3. Trả về DUY NHẤT JSON hợp lệ theo schema sau:
        {
          "overallSynthesis": "Đoạn tổng hợp mạch năng lượng của toàn bộ trải bài (3-4 câu tiếng Việt sâu sắc, liên kết các lá bài và câu hỏi/gợi mở cảm xúc nếu có).",
          "positionInterpretations": ["Luận giải chi tiết bằng tiếng Việt cho từng vị trí theo đúng thứ tự (đủ $slotCount phần tử, mỗi phần tử 2-3 câu)."],
          "combinedGuidance": "Gợi ý một bước hành động nhỏ, thực tế, an toàn và cân bằng (25-40 từ tiếng Việt).",
          "reflectionPrompt": "Một câu hỏi tự phản tư mở, nhẹ nhàng giúp người dùng tự đối thoại với chính mình."
        }
    """.trimIndent()

    private fun buildUserPrompt(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?,
        userQuestionVi: String,
        baseline: ReadingInterpretation
    ): String {
        val topicVi = when (focus) {
            ReadingFocus.GENERAL -> "Tổng quan"
            ReadingFocus.LOVE -> "Tình cảm"
            ReadingFocus.CAREER -> "Sự nghiệp"
            ReadingFocus.FAMILY -> "Gia đình"
            ReadingFocus.PERSONAL_GROWTH -> "Cảm xúc & Phát triển"
        }
        val cardsBlock = baseline.reflections.mapIndexed { index, reflection ->
            val drawn = drawnCards[index]
            val orientation = if (drawn.orientation == CardOrientation.REVERSED) "Reversed" else "Upright"
            val keywords = if (drawn.orientation == CardOrientation.REVERSED) {
                drawn.card.keywords.reversed.joinToString(", ")
            } else {
                drawn.card.keywords.upright.joinToString(", ")
            }
            """
            - Vị trí ${index + 1} (${reflection.position.labelVi} — ${reflection.position.promptVi}):
              Lá bài: ${drawn.card.nameEn} ($orientation)
              Từ khóa nền: $keywords
              Ngữ nghĩa tham chiếu: ${reflection.focusedMeaningVi}
            """.trimIndent()
        }.joinToString("\n")

        return """
            Trải bài (Spread): ${spread.type.titleEn}
            Chủ đề: $topicVi
            Gợi mở cảm xúc: ${emotionalProbe?.let { "${it.labelVi} (${it.category.name})" } ?: "Không chọn"}
            Câu hỏi người dùng: ${userQuestionVi.trim().ifBlank { "Không nhập câu hỏi cụ thể" }}

            Các lá bài đã rút:
            $cardsBlock
        """.trimIndent()
    }
}
