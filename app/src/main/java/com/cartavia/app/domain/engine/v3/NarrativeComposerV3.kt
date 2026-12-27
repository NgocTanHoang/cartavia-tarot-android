package com.cartavia.app.domain.engine.v3

import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardReflection
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.EnergyTrajectory
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.SpreadPosition
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.v3.EvidenceType
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import com.cartavia.app.domain.model.v3.NarrativeEvidence
import com.cartavia.app.domain.nlp.VietnameseNlpAnalysis
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

data class V3CompositionResult(
    val interpretation: ReadingInterpretation,
    val evidenceList: List<NarrativeEvidence>,
    val extractedUserContext: ExtractedUserContext,
    val graphResult: KnowledgeGraphV3Result
)

/**
 * Deterministic NarrativeComposer V3.0.
 * Consumes normalized KnowledgeBaseV3 + EvidenceBuilder + KnowledgeGraphV3.
 * Guarantees:
 *  - Canonical English card names only
 *  - Zero internal enum or template token leakage
 *  - Zero cross-section duplication of recommendations
 *  - Conditional phrasing & explicit uncertainty handling
 *  - Spread-authentic narrative logic (never chronological for non-chronological spreads)
 */
@Singleton
class NarrativeComposerV3 @Inject constructor(
    private val evidenceBuilder: EvidenceBuilder,
    private val knowledgeGraphV3: KnowledgeGraphV3,
    private val nlpAnalyzer: VietnameseNlpAnalyzer
) {
    constructor() : this(EvidenceBuilder(), KnowledgeGraphV3(), VietnameseNlpAnalyzer())

    fun compose(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        scenarioId: String?,
        scenarioLabelVi: String?,
        emotionalProbe: EmotionalProbeOption?,
        userQuestionVi: String,
        kb: KnowledgeBaseV3,
        sessionSeed: Long = 0L
    ): V3CompositionResult {
        val nlp: VietnameseNlpAnalysis = nlpAnalyzer.analyze(userQuestionVi)
        val effectiveFocus = if (focus == ReadingFocus.GENERAL && nlp.detectedDomain != null) {
            nlp.detectedDomain
        } else {
            focus
        }
        val effectiveScenarioId = scenarioId ?: nlp.inferredScenarioId?.let { mapLegacyScenarioId(it) }
        val effectiveScenarioLabel = scenarioLabelVi
            ?: effectiveScenarioId?.let { sid -> kb.scenarios.firstOrNull { it.id == sid }?.labelVi }

        val extracted = evidenceBuilder.extractUserContext(userQuestionVi, nlp)
        val graphResult = knowledgeGraphV3.resolve(
            drawnCards = drawnCards,
            spreadType = spread.type,
            focus = effectiveFocus,
            scenarioId = effectiveScenarioId,
            kb = kb
        )
        val evidenceList = evidenceBuilder.buildEvidenceList(
            rawQuestion = userQuestionVi,
            focus = effectiveFocus,
            scenarioLabelVi = effectiveScenarioLabel,
            emotionalProbe = emotionalProbe,
            drawnCards = drawnCards,
            relationships = graphResult.selectedRelationships,
            kb = kb,
            nlp = nlp
        )

        val usedNormalized = mutableSetOf<String>()
        val valences = drawnCards.map { drawn ->
            val ori = oriCode(drawn)
            kb.semanticsFor(drawn.card.id, ori)?.emotionalValence ?: drawn.activeValence()
        }
        val avgValence = if (valences.isNotEmpty()) valences.average().toFloat() else 0f
        val delta = if (valences.size >= 2) valences.last() - valences.first() else 0f
        val trajectory = computeTrajectory(valences, avgValence, delta)

        val reflections = spread.positions.zip(drawnCards).mapIndexed { index, (pos, drawn) ->
            val ori = oriCode(drawn)
            val oriDisplay = if (ori == "REVERSED") "Reversed" else "Upright"
            val sem = kb.semanticsFor(drawn.card.id, ori)
            val ctx = kb.contextualMeaningFor(drawn.card.id, ori, effectiveFocus.name)
            val coreText = sem?.coreMeaning ?: drawn.activeMeaning().general
            val ctxText = ctx?.meaning ?: coreText

            // Attach optional example ONLY if evidenceList actually gated & included it
            val gatedExample = evidenceList.firstOrNull {
                it.evidenceType == EvidenceType.OPTIONAL_EXAMPLE &&
                    it.sourceCardId == drawn.card.id &&
                    it.orientation == ori
            }?.content

            val rolePrefix = slotLeadVi(spread.type, index, pos)
            val slotBody = buildString {
                append(rolePrefix)
                append(" ")
                append(drawn.card.nameEn)
                append(" (")
                append(oriDisplay)
                append("): ")
                append(ensurePeriod(ctxText))
                if (norm(coreText) != norm(ctxText) && coreText.length <= 120 && !containsDuplicate(coreText, usedNormalized)) {
                    append(" Nét cốt lõi là ")
                    append(coreText.replaceFirstChar { it.lowercase() }.trimEnd('.'))
                    append(".")
                }
                if (!gatedExample.isNullOrBlank()) {
                    append(" Chẳng hạn, ")
                    append(gatedExample.replaceFirstChar { it.lowercase() })
                }
            }.trim()

            usedNormalized += norm(ctxText)
            val cardAction = pickActionForConcepts(
                concepts = sem?.coreConcepts.orEmpty(),
                focus = effectiveFocus,
                scenarioId = effectiveScenarioId,
                kb = kb,
                seed = sessionSeed + index,
                excludeNorms = usedNormalized
            )
            val cardPrompt = pickPromptForConcepts(
                concepts = sem?.coreConcepts.orEmpty(),
                focus = effectiveFocus,
                scenarioId = effectiveScenarioId,
                kb = kb,
                seed = sessionSeed + index + 17,
                excludeNorms = usedNormalized
            )

            CardReflection(
                position = pos,
                drawnCard = drawn,
                focusedMeaningVi = cleanPunctuation(slotBody),
                suggestedActionVi = cleanPunctuation(cardAction),
                reflectionPromptVi = cleanPunctuation(cardPrompt),
                valence = sem?.emotionalValence ?: drawn.activeValence(),
                contextualInsightVi = cleanPunctuation(ctxText)
            )
        }

        val synthesis = composeSynthesis(
            spread = spread,
            drawnCards = drawnCards,
            focus = effectiveFocus,
            scenarioLabelVi = effectiveScenarioLabel,
            userQuestionVi = userQuestionVi,
            extracted = extracted,
            graphResult = graphResult,
            evidenceList = evidenceList,
            kb = kb,
            usedNormalized = usedNormalized,
            sessionSeed = sessionSeed
        )
        usedNormalized += norm(synthesis)

        val allConcepts = drawnCards.flatMap { d ->
            kb.semanticsFor(d.card.id, oriCode(d))?.coreConcepts.orEmpty()
        }.distinct()

        val closingAction = pickActionForConcepts(
            concepts = allConcepts,
            focus = effectiveFocus,
            scenarioId = effectiveScenarioId,
            kb = kb,
            seed = sessionSeed + 31,
            excludeNorms = usedNormalized
        )
        usedNormalized += norm(closingAction)

        val closingPrompt = pickPromptForConcepts(
            concepts = allConcepts,
            focus = effectiveFocus,
            scenarioId = effectiveScenarioId,
            kb = kb,
            seed = sessionSeed + 53,
            excludeNorms = usedNormalized
        )

        val interpretation = ReadingInterpretation(
            spreadType = spread.type,
            reflections = reflections,
            energyTrajectory = trajectory,
            averageValence = avgValence,
            valenceDelta = delta,
            overallSynthesis = cleanPunctuation(synthesis),
            closingSuggestedActionVi = cleanPunctuation(closingAction),
            closingReflectionPromptVi = cleanPunctuation(closingPrompt),
            journalPromptsVi = reflections.map { it.reflectionPromptVi }.distinct(),
            engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL,
            interpreterVersion = INTERPRETER_VERSION_V3,
            knowledgeBaseVersion = kb.manifest.knowledgeBaseVersion
        )

        return V3CompositionResult(
            interpretation = interpretation,
            evidenceList = evidenceList,
            extractedUserContext = extracted,
            graphResult = graphResult
        )
    }

    private fun composeSynthesis(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        scenarioLabelVi: String?,
        userQuestionVi: String,
        extracted: ExtractedUserContext,
        graphResult: KnowledgeGraphV3Result,
        evidenceList: List<NarrativeEvidence>,
        kb: KnowledgeBaseV3,
        usedNormalized: MutableSet<String>,
        sessionSeed: Long
    ): String {
        val isDailyDraw = drawnCards.size == 1 &&
            userQuestionVi.isBlank() &&
            scenarioLabelVi.isNullOrBlank() &&
            focus == ReadingFocus.GENERAL

        if (isDailyDraw) {
            val d = drawnCards.first()
            val ori = oriCode(d)
            val oriDisplay = if (ori == "REVERSED") "Reversed" else "Upright"
            val core = kb.semanticsFor(d.card.id, ori)?.coreMeaning
                ?: d.activeMeaning().general
            val openings = listOf(
                "Hôm nay, ${d.card.nameEn} ($oriDisplay) gợi một điểm quan sát gọn gàng:",
                "Với lá bài trong ngày ${d.card.nameEn} ($oriDisplay),",
                "Một gợi ý thực tế cho hôm nay từ ${d.card.nameEn} ($oriDisplay):"
            )
            val op = openings[(abs(sessionSeed) % openings.size).toInt()]
            val symHint = evidenceList.firstOrNull { it.evidenceType == EvidenceType.CARD_SYMBOLISM }?.content
            return buildString {
                append(op)
                append(" ")
                append(core.replaceFirstChar { it.lowercase() }.trimEnd('.'))
                append(".")
                if (!symHint.isNullOrBlank() && !containsDuplicate(symHint, usedNormalized)) {
                    append(" ")
                    append(ensurePeriod(symHint))
                }
            }.trim()
        }

        val topicVi = focusLabelVi(focus)
        val firstFact = extracted.userFacts.firstOrNull()
        val groundingLead = when {
            !firstFact.isNullOrBlank() ->
                "Dựa trên điều bạn chia sẻ (${firstFact.trimEnd('.')}), "
            !scenarioLabelVi.isNullOrBlank() ->
                "Trong bối cảnh $scenarioLabelVi ($topicVi), "
            else ->
                "Với trọng tâm $topicVi, "
        }

        if (drawnCards.size == 1) {
            val d = drawnCards.first()
            val ori = oriCode(d)
            val oriDisplay = if (ori == "REVERSED") "Reversed" else "Upright"
            val ctx = kb.contextualMeaningFor(d.card.id, ori, focus.name)?.meaning
                ?: kb.semanticsFor(d.card.id, ori)?.coreMeaning
                ?: d.activeMeaning().general
            val uncertaintyTail = if (extracted.hasQuestionForm || extracted.hasThirdPartyConcern) {
                " Thay vì kết luận vội vàng, lá bài gợi ý bạn kiểm chứng lại dữ kiện thực tế trước khi quyết định."
            } else {
                ""
            }
            return "$groundingLead${d.card.nameEn} ($oriDisplay) đặt trọng tâm vào góc nhìn thực tế: ${ctx.trimEnd('.')}.$uncertaintyTail"
        }

        // Multi-card synthesis respecting exact spread semantics
        val c0 = drawnCards[0]
        val c1 = drawnCards.getOrNull(1)
        val c2 = drawnCards.getOrNull(2)
        val oriTag0 = if (c0.orientation == CardOrientation.REVERSED) "Reversed" else "Upright"
        val oriTag1 = c1?.let { if (it.orientation == CardOrientation.REVERSED) "Reversed" else "Upright" } ?: ""
        val oriTag2 = c2?.let { if (it.orientation == CardOrientation.REVERSED) "Reversed" else "Upright" } ?: ""

        val coreBody = when (spread.type) {
            SpreadType.THREE_CARD_FLOW ->
                "${c0.card.nameEn} ($oriTag0) cho thấy ảnh hưởng nền từ giai đoạn trước, " +
                    "${c1?.card?.nameEn} ($oriTag1) mô tả trạng thái hiện tại, " +
                    "còn ${c2?.card?.nameEn} ($oriTag2) mở ra hướng có thể hình thành nếu nhịp hiện tại tiếp diễn."
            SpreadType.SITUATION_CHALLENGE_ADVICE ->
                "${c0.card.nameEn} ($oriTag0) phác họa tình huống hiện tại, " +
                    "${c1?.card?.nameEn} ($oriTag1) chỉ ra điểm vướng chính cần tháo gỡ, " +
                    "và ${c2?.card?.nameEn} ($oriTag2) gợi mở một hướng phản ứng thiết thực."
            SpreadType.MIND_BODY_SPIRIT ->
                "ở góc độ tâm trí, ${c0.card.nameEn} ($oriTag0) phản ánh cách bạn đang suy nghĩ; " +
                    "về thói quen và trải nghiệm cơ thể hằng ngày, ${c1?.card?.nameEn} ($oriTag1) nhắc chú ý nhịp sinh hoạt vừa sức; " +
                    "còn ${c2?.card?.nameEn} ($oriTag2) chạm tới giá trị cốt lõi bạn muốn giữ vững."
            else ->
                "${drawnCards.joinToString(", ") { "${it.card.nameEn} (${if (it.orientation == CardOrientation.REVERSED) "Reversed" else "Upright"})" }} cùng soi chiếu các khía cạnh khác nhau của vấn đề."
        }

        val relHint = graphResult.selectedRelationships.firstOrNull()?.synthesisHint?.takeIf {
            it.isNotBlank() && !containsDuplicate(it, usedNormalized)
        }
        val uncertaintyNote = when {
            extracted.hasThirdPartyConcern ->
                " Vì câu hỏi liên quan tới ý định của người khác, các lá bài không thể đọc thay tâm trí họ mà chỉ giúp bạn cân nhắc cách ứng xử của chính mình."
            extracted.hasQuestionForm ->
                " Đây là góc nhìn tham khảo có điều kiện, không phải kết luận định sẵn cho tương lai."
            else -> ""
        }

        return buildString {
            append(groundingLead)
            append(coreBody)
            if (relHint != null) {
                append(" ")
                append(ensurePeriod(relHint))
            }
            append(uncertaintyNote)
        }.trim()
    }

    private fun slotLeadVi(spreadType: SpreadType, index: Int, pos: SpreadPosition): String =
        when (spreadType) {
            SpreadType.THREE_CARD_FLOW -> when (index) {
                0 -> "Ảnh hưởng quá khứ —"
                1 -> "Hoàn cảnh hiện tại —"
                else -> "Xu hướng có thể mở ra —"
            }
            SpreadType.SITUATION_CHALLENGE_ADVICE -> when (index) {
                0 -> "Tình huống —"
                1 -> "Thử thách —"
                else -> "Gợi mở thực tế —"
            }
            SpreadType.MIND_BODY_SPIRIT -> when (index) {
                0 -> "Tâm trí —"
                1 -> "Trải nghiệm cơ thể & thói quen —"
                else -> "Giá trị nội tâm —"
            }
            SpreadType.DAILY_REFLECTION -> "Điểm nhấn —"
            SpreadType.FIVE_CARD_CROSS -> "${pos.labelVi} —"
        }

    private fun pickActionForConcepts(
        concepts: List<String>,
        focus: ReadingFocus,
        scenarioId: String?,
        kb: KnowledgeBaseV3,
        seed: Long,
        excludeNorms: Set<String>
    ): String {
        val approved = kb.suggestedActions.filter { it.reviewStatus == "APPROVED" }
        val filtered = approved.filter { a ->
            val focusOk = a.focus.isEmpty() || focus.name in a.focus
            val exclOk = scenarioId == null || scenarioId !in a.excludedScenarios
            val notDup = norm(a.textVi) !in excludeNorms
            focusOk && exclOk && notDup
        }.sortedWith(
            compareByDescending<com.cartavia.app.domain.model.v3.SuggestedActionV3> { a ->
                var score = 0
                if (scenarioId != null && scenarioId in a.scenarios) score += 10
                if (focus.name in a.focus) score += 5
                score += a.concepts.count { it in concepts } * 3
                score
            }.thenBy { it.id }
        )
        if (filtered.isNotEmpty()) {
            val topPool = filtered.take(minOf(3, filtered.size))
            return topPool[(abs(seed) % topPool.size).toInt()].textVi
        }
        return when (focus) {
            ReadingFocus.CAREER -> "Chọn một đầu việc nhỏ cụ thể nhất liên quan đến mục tiêu hiện tại và hoàn thành trong 20 phút tập trung."
            ReadingFocus.LOVE -> "Dành vài phút viết rõ điều bạn đang mong đợi trước khi mở lời trò chuyện nhẹ nhàng với người đối diện."
            ReadingFocus.FAMILY -> "Chủ động hỏi thăm một chi tiết đời thường hoặc giữ khoảng nghỉ bình tĩnh nếu cuộc trao đổi dễ căng thẳng."
            ReadingFocus.PERSONAL_GROWTH -> "Ghi lại hai điều đang làm bạn bận tâm và khoanh tròn duy nhất một phần nằm trong quyền chủ động hôm nay."
            ReadingFocus.GENERAL -> "Chọn một việc nhỏ vừa sức để hoàn tất ngay hôm nay thay vì cố giải quyết cùng lúc mọi điều chưa chắc chắn."
        }
    }

    private fun pickPromptForConcepts(
        concepts: List<String>,
        focus: ReadingFocus,
        scenarioId: String?,
        kb: KnowledgeBaseV3,
        seed: Long,
        excludeNorms: Set<String>
    ): String {
        val approved = kb.reflectionPrompts.filter { it.reviewStatus == "APPROVED" }
        val filtered = approved.filter { p ->
            val focusOk = p.focus.isEmpty() || focus.name in p.focus
            val notDup = norm(p.textVi) !in excludeNorms
            focusOk && notDup
        }.sortedWith(
            compareByDescending<com.cartavia.app.domain.model.v3.ReflectionPromptV3> { p ->
                var score = 0
                if (scenarioId != null && scenarioId in p.scenarios) score += 10
                if (focus.name in p.focus) score += 5
                score += p.concepts.count { it in concepts } * 3
                score
            }.thenBy { it.id }
        )
        if (filtered.isNotEmpty()) {
            val topPool = filtered.take(minOf(3, filtered.size))
            return topPool[(abs(seed) % topPool.size).toInt()].textVi
        }
        return when (focus) {
            ReadingFocus.CAREER -> "Kỹ năng hoặc giá trị nào trong công việc khiến bạn vẫn muốn gắn bó và trau dồi thêm?"
            ReadingFocus.LOVE -> "Điều gì khiến bạn cảm thấy an toàn và được lắng nghe thật sự trong một mối quan hệ?"
            ReadingFocus.FAMILY -> "Ranh giới nào vừa giữ được sự tôn trọng cá nhân vừa không làm tổn thương thiện chí trong nhà?"
            ReadingFocus.PERSONAL_GROWTH -> "Giữa kỳ vọng của người khác và nhu cầu thật của mình lúc này, đâu là điều bạn đang ưu tiên hơn?"
            ReadingFocus.GENERAL -> "Chi tiết nào trong hoàn cảnh hôm nay bạn có thể nhìn nhận rõ hơn nếu tạm gác nỗi lo xa?"
        }
    }

    private fun computeTrajectory(valences: List<Float>, avg: Float, delta: Float): EnergyTrajectory = when {
        valences.size < 2 -> when {
            avg >= 0.35f -> EnergyTrajectory.SUSTAINED_MOMENTUM
            avg <= -0.35f -> EnergyTrajectory.DESCENDING_CAUTION
            else -> EnergyTrajectory.INTERNAL_CONTEMPLATION
        }
        delta >= 0.4f -> EnergyTrajectory.ASCENDING_RECOVERY
        delta <= -0.4f -> EnergyTrajectory.DESCENDING_CAUTION
        avg >= 0.5f && delta > -0.3f -> EnergyTrajectory.SUSTAINED_MOMENTUM
        else -> EnergyTrajectory.BALANCED_EQUILIBRIUM
    }

    private fun mapLegacyScenarioId(legacy: String): String = when (legacy) {
        "job_search" -> "career_job_search"
        "interview" -> "career_interview"
        "career_change" -> "career_pivot"
        "first_date" -> "love_first_date"
        "long_distance" -> "love_long_distance"
        "relationship_conflict" -> "love_conflict"
        "breakup_recovery" -> "love_breakup"
        "reconciliation" -> "love_reconciliation"
        "lost_direction" -> "growth_lost_direction"
        else -> legacy
    }

    private fun focusLabelVi(focus: ReadingFocus): String = when (focus) {
        ReadingFocus.LOVE -> "tình cảm"
        ReadingFocus.CAREER -> "sự nghiệp"
        ReadingFocus.FAMILY -> "gia đình"
        ReadingFocus.PERSONAL_GROWTH -> "phát triển bản thân"
        ReadingFocus.GENERAL -> "tổng quan"
    }

    private fun oriCode(drawn: DrawnCard): String =
        if (drawn.orientation == CardOrientation.REVERSED) "REVERSED" else "UPRIGHT"

    private fun ensurePeriod(s: String): String {
        val t = s.trim()
        return if (t.isEmpty() || t.endsWith(".") || t.endsWith("!") || t.endsWith("?")) t else "$t."
    }

    private fun cleanPunctuation(s: String): String =
        s.replace(Regex("\\s+"), " ").replace("..", ".").replace(",.", ".").trim()

    private fun norm(s: String): String =
        s.lowercase().replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun containsDuplicate(candidate: String, usedNormalized: Set<String>): Boolean {
        val nc = norm(candidate)
        return nc.isNotBlank() && nc in usedNormalized
    }

    companion object {
        const val INTERPRETER_VERSION_V3 = "enhanced-offline-v3.0"
    }
}
