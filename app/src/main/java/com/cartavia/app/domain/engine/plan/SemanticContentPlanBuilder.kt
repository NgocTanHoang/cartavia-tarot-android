package com.cartavia.app.domain.engine.plan

import com.cartavia.app.domain.engine.ReadingContextPacket
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.enhanced.TarotKnowledgeGraph
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SemanticContentPlanBuilder @Inject constructor(
    private val knowledgeGraph: TarotKnowledgeGraph
) {

    fun build(
        packet: ReadingContextPacket,
        interpretation: ReadingInterpretation
    ): SemanticContentPlan {
        val cardPlans = packet.spread.positions.zip(packet.drawnCards).mapIndexed { index, (pos, drawn) ->
            val meaning = drawn.activeMeaning()
            val domainSummary = if (drawn.orientation == CardOrientation.REVERSED) {
                when (packet.focus) {
                    ReadingFocus.LOVE -> meaning.love
                    ReadingFocus.CAREER -> meaning.career
                    ReadingFocus.FAMILY,
                    ReadingFocus.PERSONAL_GROWTH,
                    ReadingFocus.GENERAL ->
                        meaning.coreMeaningVariants.firstOrNull()?.ifBlank { meaning.general }
                            ?: meaning.general
                }
            } else {
                when (packet.focus) {
                    ReadingFocus.LOVE -> meaning.love
                    ReadingFocus.CAREER -> meaning.career
                    ReadingFocus.FAMILY -> drawn.card.domains.family.ifBlank { meaning.general }
                    ReadingFocus.PERSONAL_GROWTH -> drawn.card.domains.personalGrowth.ifBlank { meaning.general }
                    ReadingFocus.GENERAL ->
                        meaning.coreMeaningVariants.firstOrNull()?.ifBlank { meaning.general }
                            ?: meaning.general
                }
            }.ifBlank { meaning.general }

            val concepts = knowledgeGraph.resolveConceptsForCard(drawn, packet.knowledgeBase)
                .take(4)

            val symbolismKeywords = drawn.card.symbolismList.take(3).ifEmpty {
                drawn.card.symbolism.split(',', ';')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .take(3)
            }

            val orientationCode = if (drawn.orientation == CardOrientation.REVERSED) "R" else "U"
            val normKey = "${drawn.card.id}|$orientationCode|${packet.focus.name}"
            val normalized = NORMALIZED_GLOSSES[normKey]
            val finalCoreVi = normalized?.coreMeaningVi
                ?: conciseSentence(stripParentheticalMetadata(domainSummary), maxChars = 200)
            val finalContextualVi = normalized?.contextualMeaningVi ?: ""
            val finalExampleVi = normalized?.optionalExampleVi ?: ""

            CardSemanticPlan(
                cardId = drawn.card.id,
                cardNameEn = drawn.card.nameEn,
                orientation = orientationCode,
                positionLabelEn = pos.labelEn,
                positionRole = shortPositionCode(packet.spread.type, index, pos.labelEn),
                coreMeaningVi = finalCoreVi,
                contextualMeaningVi = finalContextualVi,
                optionalExampleVi = finalExampleVi,
                concepts = concepts,
                symbolismKeywords = symbolismKeywords
            )
        }

        val relationships = knowledgeGraph
            .resolveRelationshipsBetweenDrawnCards(packet.drawnCards, packet.knowledgeBase)
            .map { conciseSentence(it.synthesisVi, maxChars = 110) }
            .filter { it.isNotBlank() }
            .take(2)

        val cleanedQuestion = packet.userQuestionVi.trim().replace(Regex("\\s+"), " ")
        val userFacts = if (cleanedQuestion.isNotBlank()) listOf(cleanedQuestion) else emptyList()
        val observedContext = buildList {
            packet.scenario?.labelVi?.takeIf { it.isNotBlank() }?.let { add("Bối cảnh: $it") }
            val emoTag = packet.nlpAnalysis.detectedEmotions.firstOrNull()?.name
                ?: mapEmotionalProbeToSemanticTag(packet.emotionalProbe)
            add("Cảm xúc: $emoTag")
        }
        val requiredConcepts = cardPlans.flatMap { it.concepts }.distinct().take(6)
        val optionalExamples = cardPlans.mapNotNull { it.optionalExampleVi.takeIf { ex -> ex.isNotBlank() } }
        val evidenceIds = buildList {
            cardPlans.forEach { add("${it.cardId}:${it.orientation}") }
            packet.scenario?.id?.let { add("scenario:$it") }
        }
        val sanitizedFallback = stripParentheticalMetadata(interpretation.overallSynthesis)

        val theme = packet.scenario?.labelVi
            ?: conciseSentence(
                cleanedQuestion.ifBlank { "Suy ngẫm ${focusVi(packet.focus)}" },
                maxChars = 75
            )

        val permittedDirection = when (packet.spread.type) {
            SpreadType.DAILY_REFLECTION ->
                "Tập trung làm rõ thông điệp cốt lõi của một lá bài duy nhất gắn với bối cảnh hiện tại."
            SpreadType.THREE_CARD_FLOW ->
                "Kết nối dòng chảy từ nền tảng quá khứ qua hiện tại và gợi mở xu hướng có thể điều chỉnh."
            SpreadType.SITUATION_CHALLENGE_ADVICE ->
                "Nối kết bối cảnh tình huống, nút thắt thử thách và hướng tiếp cận thực tế."
            SpreadType.MIND_BODY_SPIRIT ->
                "Liên kết ba chiều tâm trí, trải nghiệm thể chất và điểm tựa giá trị bên trong."
            SpreadType.FIVE_CARD_CROSS ->
                "Tổng hợp trọng tâm hiện tại, yếu tố tác động và hướng điều chỉnh cân bằng."
        }

        return SemanticContentPlan(
            schemaVersion = SemanticContentPlan.SCHEMA_VERSION,
            engineVersion = interpretation.interpreterVersion,
            knowledgeBaseVersion = packet.knowledgeBase.knowledgeBaseVersion,
            focus = packet.focus.name,
            intent = packet.nlpAnalysis.primaryIntent.name,
            scenarioId = packet.scenario?.id,
            scenarioLabelVi = packet.scenario?.labelVi,
            emotion = packet.nlpAnalysis.detectedEmotions.firstOrNull()?.name
                ?: mapEmotionalProbeToSemanticTag(packet.emotionalProbe),
            spreadType = packet.spread.type.name,
            spreadCode = spreadShortCode(packet.spread.type),
            cards = cardPlans,
            relationshipsVi = relationships,
            centralSynthesisVi = theme,
            permittedNarrativeDirectionVi = permittedDirection,
            requiredSemanticConstraints = listOf(
                "Giữ tên lá bài và Upright/Reversed đúng như kế hoạch.",
                "Chỉ viết tiếng Việt tự nhiên, không đoán định mệnh, không chẩn đoán y tế/pháp lý/tài chính.",
                "Không đưa mã nội bộ hay biến mẫu vào văn bản."
            ),
            forbiddenInterpretations = listOf(
                "chắc chắn sẽ xảy ra",
                "vũ trụ đã an bài",
                "không thể thay đổi",
                "chắc chắn phản bội"
            ),
            tone = "CALM",
            maxOutputTokens = 120,
            userFacts = userFacts,
            observedContext = observedContext,
            requiredConcepts = requiredConcepts,
            optionalExamples = optionalExamples,
            forbiddenClaims = listOf(
                "Không khẳng định sự kiện đời thực chưa được người dùng nêu.",
                "Không đọc tâm trí hay ý định riêng của người khác.",
                "Không tiên tri chắc chắn về tương lai.",
                "Không đưa lời khuyên y tế, pháp lý hoặc tài chính."
            ),
            evidenceIds = evidenceIds,
            narrativeTone = "CALM",
            uncertaintyLevel = "CONDITIONAL",
            internalMetadata = SemanticPlanInternalMetadata(
                sessionSeed = packet.sessionSeed,
                valenceTrajectory = packet.valenceTrajectory.name,
                averageValence = packet.averageValence,
                internalSignals = packet.internalSignals.map { it.name },
                fallbackSynthesisVi = sanitizedFallback
            )
        )
    }

    private fun stripParentheticalMetadata(raw: String): String =
        raw.replace(Regex("\\s*\\(xoay quanh [^)]*\\)"), "")
            .replace(Regex("\\s*\\(Soi chiếu cách[^)]*\\)"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private data class NormalizedGloss(
        val coreMeaningVi: String,
        val contextualMeaningVi: String,
        val optionalExampleVi: String
    )

    companion object {
        /**
         * Targeted research-only normalization separating core symbolism from
         * overly specific hypothetical communication/event examples.
         */
        private val NORMALIZED_GLOSSES: Map<String, NormalizedGloss> = mapOf(
            "wands_08|R|LOVE" to NormalizedGloss(
                coreMeaningVi = "Giao tiếp có thể bị trì hoãn hoặc thiếu rõ ràng.",
                contextualMeaningVi = "Thông điệp giữa hai người có thể chưa được hiểu đúng.",
                optionalExampleVi = "Tin nhắn đôi khi khiến người đọc hiểu khác ý định ban đầu."
            ),
            "wands_08|R|GENERAL" to NormalizedGloss(
                coreMeaningVi = "Nhịp độ phản hồi có thể chậm lại hoặc dễ phát sinh hiểu nhầm nhỏ nếu quá vội vàng.",
                contextualMeaningVi = "Nên rà soát kỹ thông tin trước khi truyền đạt hoặc chốt lịch.",
                optionalExampleVi = "Một trao đổi ngắn vội vã đôi khi dễ bỏ sót chi tiết quan trọng."
            ),
            "wands_08|U|CAREER" to NormalizedGloss(
                coreMeaningVi = "Tiến độ công việc có dấu hiệu tăng tốc với nhiều thông tin cần xử lý.",
                contextualMeaningVi = "Ưu tiên gọn gàng giúp bạn bắt nhịp các mốc hành động ngắn hạn.",
                optionalExampleVi = "Các phản hồi hoặc cập nhật công việc có thể đến gần nhau hơn."
            ),
            "pentacles_12|R|LOVE" to NormalizedGloss(
                coreMeaningVi = "Nhịp gắn kết có thể trở nên lặp lại hoặc thiếu sự tươi mới.",
                contextualMeaningVi = "Cả hai có thể cân nhắc một thay đổi nhỏ trong cách chia sẻ thời gian.",
                optionalExampleVi = "Một hoạt động khác thói quen quen thuộc có thể tạo thêm sinh khí."
            )
        )
    }

    private fun spreadShortCode(type: SpreadType): String = when (type) {
        SpreadType.DAILY_REFLECTION -> "ONE"
        SpreadType.THREE_CARD_FLOW -> "PPF"
        SpreadType.SITUATION_CHALLENGE_ADVICE -> "SCA"
        SpreadType.MIND_BODY_SPIRIT -> "MBS"
        SpreadType.FIVE_CARD_CROSS -> "CROSS"
    }

    private fun shortPositionCode(type: SpreadType, index: Int, labelEn: String): String = when (type) {
        SpreadType.DAILY_REFLECTION -> "ONE"
        SpreadType.THREE_CARD_FLOW -> when (index) {
            0 -> "P"
            1 -> "N"
            else -> "F"
        }
        SpreadType.SITUATION_CHALLENGE_ADVICE -> when (index) {
            0 -> "S"
            1 -> "C"
            else -> "A"
        }
        SpreadType.MIND_BODY_SPIRIT -> when (index) {
            0 -> "M"
            1 -> "B"
            else -> "SP"
        }
        SpreadType.FIVE_CARD_CROSS -> labelEn.take(3).uppercase()
    }

    private fun focusVi(focus: ReadingFocus): String = when (focus) {
        ReadingFocus.LOVE -> "tình cảm"
        ReadingFocus.CAREER -> "sự nghiệp"
        ReadingFocus.FAMILY -> "gia đình"
        ReadingFocus.PERSONAL_GROWTH -> "phát triển bản thân"
        ReadingFocus.GENERAL -> "tổng quan"
    }

    private fun mapEmotionalProbeToSemanticTag(
        probe: com.cartavia.app.domain.model.EmotionalProbeOption?
    ): String = when (probe) {
        com.cartavia.app.domain.model.EmotionalProbeOption.MIST_IVORY,
        com.cartavia.app.domain.model.EmotionalProbeOption.QUIET_OLIVE,
        com.cartavia.app.domain.model.EmotionalProbeOption.OBSERVING -> "CALM"
        com.cartavia.app.domain.model.EmotionalProbeOption.AMBER_GOLD,
        com.cartavia.app.domain.model.EmotionalProbeOption.READY_TO_MOVE -> "HOPEFUL"
        com.cartavia.app.domain.model.EmotionalProbeOption.HALF_OPEN_DOOR,
        com.cartavia.app.domain.model.EmotionalProbeOption.LANTERN_IN_MIST,
        com.cartavia.app.domain.model.EmotionalProbeOption.CONTEMPLATING -> "UNCERTAIN"
        com.cartavia.app.domain.model.EmotionalProbeOption.DEEP_BORDEAUX,
        com.cartavia.app.domain.model.EmotionalProbeOption.NEEDING_COMFORT -> "SENSITIVE"
        com.cartavia.app.domain.model.EmotionalProbeOption.HIDDEN_STREAM,
        com.cartavia.app.domain.model.EmotionalProbeOption.WIND_TOWER -> "ANXIOUS"
        null -> "CALM"
    }

    private fun conciseSentence(raw: String, maxChars: Int): String {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        val firstSentenceEnd = cleaned.indexOf('.')
        if (firstSentenceEnd in 20 until maxChars) {
            return cleaned.substring(0, firstSentenceEnd + 1)
        }
        if (cleaned.length <= maxChars) return cleaned
        val cut = cleaned.substring(0, maxChars)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace > 20) cut.substring(0, lastSpace) else cut).trimEnd(',', ';', ' ')
    }
}
