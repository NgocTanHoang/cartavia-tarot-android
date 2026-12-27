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
import com.cartavia.app.domain.model.v3.CardRelationshipTypeV3
import com.cartavia.app.domain.model.v3.EvidenceType
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import com.cartavia.app.domain.model.v3.NarrativeEvidence
import com.cartavia.app.domain.nlp.VietnameseNlpAnalysis
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Internal structured narrative plan for NarrativeComposer V3.1.
 * Keeps reasoning and evidence tracking strictly internal — never serialized raw to users.
 */
data class NarrativePlan(
    val centralObservation: String,
    val supportingMeaning: String,
    val emotionalContext: String,
    val tension: String,
    val transition: String,
    val possibleDirection: String,
    val reflection: String,
    val evidenceIds: List<String>
)

data class V31CompositionResult(
    val interpretation: ReadingInterpretation,
    val narrativePlan: NarrativePlan,
    val evidenceList: List<NarrativeEvidence>,
    val extractedUserContext: ExtractedUserContext,
    val graphResult: KnowledgeGraphV3Result
)

/**
 * NarrativeComposer V3.1 (G4.13.4).
 * Refines V3.0 based on forensic blind-eval findings:
 *  - Eliminates all raw English concept tags via ConceptDisplayMapper
 *  - Uses internal NarrativePlan to synthesize ONE coherent narrative instead of card enumeration
 *  - Applies spread-authentic logic (Daily Draw, One Card, PPF, SCA, MBS)
 *  - Uses curated Vietnamese transitions (contrast, reinforcement, recovery, continuation, conditional)
 *  - Prevents cliché openings and cross-section duplication of actions/prompts
 *  - Preserves canonical English card names + Upright/Reversed + deterministic seed behavior
 */
@Singleton
class NarrativeComposerV31 @Inject constructor(
    private val evidenceBuilder: EvidenceBuilder,
    private val knowledgeGraphV3: KnowledgeGraphV3,
    private val nlpAnalyzer: VietnameseNlpAnalyzer,
    private val conceptDisplayMapper: ConceptDisplayMapper
) {
    constructor() : this(
        EvidenceBuilder(),
        KnowledgeGraphV3(),
        VietnameseNlpAnalyzer(),
        ConceptDisplayMapper()
    )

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
    ): V31CompositionResult {
        val nlp: VietnameseNlpAnalysis = nlpAnalyzer.analyze(userQuestionVi)
        val effectiveFocus = if (focus == ReadingFocus.GENERAL && nlp.detectedDomain != null) {
            nlp.detectedDomain
        } else {
            focus
        }
        val effectiveScenarioId = scenarioId ?: nlp.inferredScenarioId?.let(::mapLegacyScenarioId)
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

        val usedNorms = mutableSetOf<String>()
        val valences = drawnCards.map { d ->
            kb.semanticsFor(d.card.id, oriCode(d))?.emotionalValence ?: d.activeValence()
        }
        val avgValence = if (valences.isNotEmpty()) valences.average().toFloat() else 0f
        val delta = if (valences.size >= 2) valences.last() - valences.first() else 0f
        val trajectory = computeTrajectory(valences, avgValence, delta)

        val allConcepts = drawnCards.flatMap { d ->
            kb.semanticsFor(d.card.id, oriCode(d))?.coreConcepts.orEmpty()
        }.distinct()

        // 1. Build per-card reflections (concise, contextual, zero cross-duplication)
        val reflections = spread.positions.zip(drawnCards).mapIndexed { index, (pos, drawn) ->
            val ori = oriCode(drawn)
            val oriDisplay = if (ori == "REVERSED") "Reversed" else "Upright"
            val sem = kb.semanticsFor(drawn.card.id, ori)
            val ctx = kb.contextualMeaningFor(drawn.card.id, ori, effectiveFocus.name)
            val coreText = sem?.coreMeaning ?: drawn.activeMeaning().general
            val ctxText = ctx?.meaning ?: coreText
            val gatedExample = evidenceList.firstOrNull {
                it.evidenceType == EvidenceType.OPTIONAL_EXAMPLE &&
                    it.sourceCardId == drawn.card.id &&
                    it.orientation == ori
            }?.content

            val isDailyOrSingle = drawnCards.size == 1 && userQuestionVi.isBlank() && scenarioLabelVi.isNullOrBlank()
            val lead = if (isDailyOrSingle) "" else "${slotLeadVi(spread.type, index, pos)} "
            val slotBody = buildString {
                append(lead)
                append("${drawn.card.nameEn} ($oriDisplay): ${ensurePeriod(ctxText)}")
                if (norm(coreText) != norm(ctxText) && coreText.length <= 125 && norm(coreText) !in usedNorms) {
                    append(" Về bản chất, lá bài nhấn mạnh ")
                    append(lowercaseStart(coreText.trimEnd('.')))
                    append(".")
                }
                if (!gatedExample.isNullOrBlank()) {
                    append(" Ví dụ gần gũi: ")
                    append(ensurePeriod(lowercaseStart(gatedExample)))
                }
            }.trim()

            usedNorms += norm(ctxText)
            val cardAction = pickAction(
                concepts = sem?.coreConcepts.orEmpty(),
                focus = effectiveFocus,
                scenarioId = effectiveScenarioId,
                kb = kb,
                seed = sessionSeed + index * 7L,
                excludeNorms = usedNorms
            )
            usedNorms += norm(cardAction)
            val cardPrompt = pickPrompt(
                concepts = sem?.coreConcepts.orEmpty(),
                focus = effectiveFocus,
                scenarioId = effectiveScenarioId,
                kb = kb,
                seed = sessionSeed + index * 13L + 5L,
                excludeNorms = usedNorms
            )
            usedNorms += norm(cardPrompt)

            CardReflection(
                position = pos,
                drawnCard = drawn,
                focusedMeaningVi = cleanText(slotBody),
                suggestedActionVi = cleanText(cardAction),
                reflectionPromptVi = cleanText(cardPrompt),
                valence = sem?.emotionalValence ?: drawn.activeValence(),
                contextualInsightVi = cleanText(ctxText)
            )
        }

        // 2. Build internal NarrativePlan
        val narrativePlan = buildNarrativePlan(
            spread = spread,
            drawnCards = drawnCards,
            focus = effectiveFocus,
            scenarioLabelVi = effectiveScenarioLabel,
            emotionalProbe = emotionalProbe,
            userQuestionVi = userQuestionVi,
            extracted = extracted,
            graphResult = graphResult,
            evidenceList = evidenceList,
            kb = kb,
            valences = valences,
            delta = delta,
            sessionSeed = sessionSeed
        )

        // 3. Render cohesive Vietnamese synthesis from NarrativePlan
        val synthesis = renderSynthesis(
            spread = spread,
            drawnCards = drawnCards,
            focus = effectiveFocus,
            scenarioLabelVi = effectiveScenarioLabel,
            userQuestionVi = userQuestionVi,
            extracted = extracted,
            plan = narrativePlan,
            sessionSeed = sessionSeed
        )
        usedNorms += norm(synthesis)

        // 4. Select closing action & reflection strictly non-duplicated with synthesis/slots
        val closingAction = pickAction(
            concepts = allConcepts,
            focus = effectiveFocus,
            scenarioId = effectiveScenarioId,
            kb = kb,
            seed = sessionSeed + 37L,
            excludeNorms = usedNorms
        )
        usedNorms += norm(closingAction)

        val closingPrompt = pickPrompt(
            concepts = allConcepts,
            focus = effectiveFocus,
            scenarioId = effectiveScenarioId,
            kb = kb,
            seed = sessionSeed + 59L,
            excludeNorms = usedNorms
        )

        val interpretation = ReadingInterpretation(
            spreadType = spread.type,
            reflections = reflections,
            energyTrajectory = trajectory,
            averageValence = avgValence,
            valenceDelta = delta,
            overallSynthesis = cleanText(synthesis),
            closingSuggestedActionVi = cleanText(closingAction),
            closingReflectionPromptVi = cleanText(closingPrompt),
            journalPromptsVi = reflections.map { it.reflectionPromptVi }.distinct(),
            engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL,
            interpreterVersion = INTERPRETER_VERSION_V31,
            knowledgeBaseVersion = kb.manifest.knowledgeBaseVersion
        )

        return V31CompositionResult(
            interpretation = interpretation,
            narrativePlan = narrativePlan,
            evidenceList = evidenceList,
            extractedUserContext = extracted,
            graphResult = graphResult
        )
    }

    private fun buildNarrativePlan(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        scenarioLabelVi: String?,
        emotionalProbe: EmotionalProbeOption?,
        userQuestionVi: String,
        extracted: ExtractedUserContext,
        graphResult: KnowledgeGraphV3Result,
        evidenceList: List<NarrativeEvidence>,
        kb: KnowledgeBaseV3,
        valences: List<Float>,
        delta: Float,
        sessionSeed: Long
    ): NarrativePlan {
        val c0 = drawnCards[0]
        val ori0 = oriCode(c0)
        val sem0 = kb.semanticsFor(c0.card.id, ori0)
        val ctx0 = kb.contextualMeaningFor(c0.card.id, ori0, focus.name)
        val core0 = sem0?.coreMeaning ?: c0.activeMeaning().general
        val ctxText0 = ctx0?.meaning ?: core0

        val localizedConcepts = sem0?.coreConcepts.orEmpty().take(2)
            .map { conceptDisplayMapper.displayVi(it, kb) }
            .distinct()
        val symHint = evidenceList.firstOrNull { it.evidenceType == EvidenceType.CARD_SYMBOLISM }?.content
            ?.takeIf { conceptDisplayMapper.findLeakedIdentifiers(it).isEmpty() }

        val emotionalCtx = when {
            emotionalProbe != null -> "tâm trạng ${emotionalProbe.labelVi.lowercase()}"
            extracted.hasThirdPartyConcern -> "băn khoăn xoay quanh phản hồi của người khác"
            extracted.hasQuestionForm -> "nhiều câu hỏi chưa rõ lời giải"
            else -> ""
        }

        val supporting = if (drawnCards.size >= 2) {
            val c1 = drawnCards[1]
            val ori1 = oriCode(c1)
            val m1 = kb.contextualMeaningFor(c1.card.id, ori1, focus.name)?.meaning
                ?: kb.semanticsFor(c1.card.id, ori1)?.coreMeaning
                ?: c1.activeMeaning().general
            shortClause(m1)
        } else {
            symHint ?: if (localizedConcepts.isNotEmpty()) {
                "trọng tâm gắn với ${localizedConcepts.joinToString(" và ")}"
            } else {
                ""
            }
        }

        val hasPolarityShift = valences.size >= 2 && (valences.max() - valences.min() >= 0.7f)
        val revCount = drawnCards.count { it.orientation == CardOrientation.REVERSED }
        val tension = when {
            graphResult.contradictoryConcepts.isNotEmpty() -> {
                val (a, b) = graphResult.contradictoryConcepts.first()
                "giữa nhu cầu ${conceptDisplayMapper.displayVi(a, kb)} và ${conceptDisplayMapper.displayVi(b, kb)}"
            }
            hasPolarityShift -> "sự giằng co giữa phần đang thuận lợi và điểm còn khiến bạn chững lại"
            revCount >= 2 -> "nhiều năng lượng đang hướng vào bên trong, đòi hỏi sự điều chỉnh nhẹ nhàng"
            else -> ""
        }

        val transition = selectTransition(
            spreadType = spread.type,
            delta = delta,
            hasPolarityShift = hasPolarityShift,
            relType = graphResult.selectedRelationships.firstOrNull()?.relationshipType,
            revCount = revCount,
            seed = sessionSeed
        )

        val possibleDir = if (drawnCards.size >= 3) {
            val c2 = drawnCards[2]
            val ori2 = oriCode(c2)
            val m2 = kb.contextualMeaningFor(c2.card.id, ori2, focus.name)?.meaning
                ?: kb.semanticsFor(c2.card.id, ori2)?.coreMeaning
                ?: c2.activeMeaning().general
            shortClause(m2)
        } else {
            graphResult.selectedRelationships.firstOrNull()?.synthesisHint.orEmpty()
        }

        val reflectionNote = when {
            extracted.hasThirdPartyConcern ->
                "Các lá bài không thể đoán thay suy nghĩ của người khác, nhưng giúp bạn nhìn rõ cách phản hồi phù hợp với mình."
            extracted.hasHypothetical ->
                "Với giả định đang cân nhắc, mọi hướng đi vẫn rộng mở tùy vào dữ kiện thực tế tiếp theo."
            extracted.hasQuestionForm ->
                "Hãy coi đây là một góc tham khảo có điều kiện thay vì kết luận cố định."
            else -> ""
        }

        val centralObs = if (userQuestionVi.isBlank() && scenarioLabelVi.isNullOrBlank() && drawnCards.size == 1) {
            shortClause(core0)
        } else {
            shortClause(ctxText0)
        }

        return NarrativePlan(
            centralObservation = centralObs,
            supportingMeaning = supporting,
            emotionalContext = emotionalCtx,
            tension = tension,
            transition = transition,
            possibleDirection = possibleDir,
            reflection = reflectionNote,
            evidenceIds = evidenceList.map { it.evidenceId }.distinct()
        )
    }

    private fun renderSynthesis(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        scenarioLabelVi: String?,
        userQuestionVi: String,
        extracted: ExtractedUserContext,
        plan: NarrativePlan,
        sessionSeed: Long
    ): String {
        val isDailyDraw = drawnCards.size == 1 &&
            userQuestionVi.isBlank() &&
            scenarioLabelVi.isNullOrBlank() &&
            focus == ReadingFocus.GENERAL

        if (isDailyDraw) {
            val d = drawnCards.first()
            val ori = oriDisplay(d)
            val openings = listOf(
                "Hôm nay, ${d.card.nameEn} ($ori) dừng lại ở một điểm dễ nhận thấy:",
                "Thông điệp gọn cho hôm nay từ ${d.card.nameEn} ($ori):",
                "Trong nhịp ngày hôm nay, ${d.card.nameEn} ($ori) gợi nhắc:"
            )
            val op = openings[(abs(sessionSeed) % openings.size).toInt()]
            val sym = plan.supportingMeaning.takeIf { it.isNotBlank() && norm(it) != norm(plan.centralObservation) }
            return buildString {
                append("$op ${lowercaseStart(ensurePeriod(plan.centralObservation))}")
                if (sym != null) append(" ${ensurePeriod(sym)}")
            }.trim()
        }

        val topicVi = focusLabelVi(focus)
        val firstFact = extracted.userFacts.firstOrNull()
        val lead = when {
            !firstFact.isNullOrBlank() -> "Từ điều bạn nêu (${firstFact.trimEnd('.')}), "
            !scenarioLabelVi.isNullOrBlank() -> "Với bối cảnh $scenarioLabelVi ($topicVi), "
            else -> "Xoay quanh chuyện $topicVi, "
        }

        // Single card (One Card) — singular Vietnamese grammar, evidence vs interpretation
        if (drawnCards.size == 1) {
            val d = drawnCards.first()
            val ori = oriDisplay(d)
            val emoClause = if (plan.emotionalContext.isNotBlank()) "giữa ${plan.emotionalContext}, " else ""
            val nuance = if (d.orientation == CardOrientation.REVERSED) {
                "Vì lá bài ở chiều Reversed, thông điệp thiên về việc kiểm tra lại cảm nhận và kỳ vọng bên trong trước khi phản ứng vội."
            } else {
                ""
            }
            return buildString {
                append("${lead}${emoClause}${d.card.nameEn} ($ori) đặt trọng tâm ở một điểm rõ ràng: ")
                append(ensurePeriod(plan.centralObservation))
                if (plan.supportingMeaning.isNotBlank() && norm(plan.supportingMeaning) != norm(plan.centralObservation)) {
                    append(" ${ensurePeriod(plan.supportingMeaning)}")
                }
                if (nuance.isNotBlank()) append(" $nuance")
                if (plan.reflection.isNotBlank()) append(" ${plan.reflection}")
            }.trim()
        }

        // Multi-card synthesis (spread-authentic, cohesive flow, no bare enumeration)
        val c0 = drawnCards[0]
        val c1 = drawnCards[1]
        val c2 = drawnCards.getOrNull(2)
        val ori0 = oriDisplay(c0)
        val ori1 = oriDisplay(c1)
        val ori2 = c2?.let(::oriDisplay) ?: ""

        val body = when (spread.type) {
            SpreadType.THREE_CARD_FLOW -> buildString {
                append("${lead}giai đoạn trước đặt nền với ${c0.card.nameEn} ($ori0): ${stripTrailingDot(plan.centralObservation)}. ")
                append("${plan.transition}, hiện tại ${c1.card.nameEn} ($ori1) cho thấy: ${stripTrailingDot(plan.supportingMeaning)}")
                if (c2 != null && plan.possibleDirection.isNotBlank()) {
                    append(". Nếu nhịp hiện tại được giữ nguyên, ${c2.card.nameEn} ($ori2) gợi mở khả năng: ${stripTrailingDot(plan.possibleDirection)}.")
                } else {
                    append(".")
                }
            }
            SpreadType.SITUATION_CHALLENGE_ADVICE -> buildString {
                append("${lead}tình huống hiện tại gắn với ${c0.card.nameEn} ($ori0): ${stripTrailingDot(plan.centralObservation)}. ")
                append("Điểm vướng chính nằm ở ${c1.card.nameEn} ($ori1): ${stripTrailingDot(plan.supportingMeaning)}")
                if (c2 != null && plan.possibleDirection.isNotBlank()) {
                    append(". ${plan.transition}, ${c2.card.nameEn} ($ori2) gợi hướng tháo gỡ: ${stripTrailingDot(plan.possibleDirection)}.")
                } else {
                    append(".")
                }
            }
            SpreadType.MIND_BODY_SPIRIT -> buildString {
                append("${lead}ở tầng tâm trí, ${c0.card.nameEn} ($ori0) phản ánh: ${stripTrailingDot(plan.centralObservation)}. ")
                append("Về thói quen và nhịp sinh hoạt hằng ngày, ${c1.card.nameEn} ($ori1) gợi nhắc: ${stripTrailingDot(plan.supportingMeaning)}")
                if (c2 != null && plan.possibleDirection.isNotBlank()) {
                    append(". ${plan.transition}, ở góc độ giá trị cá nhân, ${c2.card.nameEn} ($ori2) hướng sự chú ý tới: ${stripTrailingDot(plan.possibleDirection)}.")
                } else {
                    append(".")
                }
            }
            else -> buildString {
                append("${lead}mạch chính mở ra từ ${c0.card.nameEn} ($ori0): ${stripTrailingDot(plan.centralObservation)}. ")
                append("${plan.transition}, ${c1.card.nameEn} ($ori1) bổ sung góc nhìn: ${stripTrailingDot(plan.supportingMeaning)}.")
                if (c2 != null && plan.possibleDirection.isNotBlank()) {
                    append(" Khi đặt cạnh ${c2.card.nameEn} ($ori2), điểm đáng lưu tâm là: ${stripTrailingDot(plan.possibleDirection)}.")
                }
            }
        }

        val tensionSentence = if (plan.tension.isNotBlank() && spread.type != SpreadType.MIND_BODY_SPIRIT) {
            " Nhìn chung, mạch bài cho thấy ${plan.tension}."
        } else {
            ""
        }
        val refSentence = if (plan.reflection.isNotBlank()) " ${plan.reflection}" else ""

        return (body + tensionSentence + refSentence).trim()
    }

    private fun selectTransition(
        spreadType: SpreadType,
        delta: Float,
        hasPolarityShift: Boolean,
        relType: CardRelationshipTypeV3?,
        revCount: Int,
        seed: Long
    ): String {
        val pick = { options: List<String> -> options[(abs(seed) % options.size).toInt()] }
        return when {
            relType == CardRelationshipTypeV3.CONTRASTS || hasPolarityShift ->
                pick(listOf("Tuy vậy", "Đặt cạnh góc nhìn này", "Ở hướng cân bằng hơn"))
            delta >= 0.35f ->
                pick(listOf("Từ nền tảng đó", "Theo đà hồi phục này", "Từ điểm sáng đó"))
            delta <= -0.35f ->
                pick(listOf("Khi nhịp chùng xuống", "Đổi lại cần lưu tâm", "Ở mặt thận trọng hơn"))
            spreadType == SpreadType.SITUATION_CHALLENGE_ADVICE ->
                pick(listOf("Trước nút thắt đó", "Để tháo gỡ nhẹ nhàng", "Để tháo gỡ vừa sức"))
            spreadType == SpreadType.MIND_BODY_SPIRIT ->
                pick(listOf("Nối tiếp mạch trên", "Đồng điệu với đó", "Khi nhìn sâu hơn"))
            revCount >= 2 ->
                pick(listOf("Nếu tạm giảm tốc", "Trong chiều rà soát lại", "Khi cân nhắc kỹ hơn"))
            else ->
                pick(listOf("Tiếp nối ý này", "Cùng lúc đó", "Nhìn từ góc bổ trợ"))
        }
    }

    private fun slotLeadVi(spreadType: SpreadType, index: Int, pos: SpreadPosition): String =
        when (spreadType) {
            SpreadType.THREE_CARD_FLOW -> when (index) {
                0 -> "Giai đoạn trước —"
                1 -> "Hiện tại —"
                else -> "Khả năng sắp tới —"
            }
            SpreadType.SITUATION_CHALLENGE_ADVICE -> when (index) {
                0 -> "Bối cảnh —"
                1 -> "Nút thắt —"
                else -> "Hướng tham khảo —"
            }
            SpreadType.MIND_BODY_SPIRIT -> when (index) {
                0 -> "Tâm trí —"
                1 -> "Thói quen & sinh hoạt —"
                else -> "Giá trị cốt lõi —"
            }
            SpreadType.DAILY_REFLECTION -> "Điểm chú ý —"
            SpreadType.FIVE_CARD_CROSS -> "${pos.labelVi} —"
        }

    private fun pickAction(
        concepts: List<String>,
        focus: ReadingFocus,
        scenarioId: String?,
        kb: KnowledgeBaseV3,
        seed: Long,
        excludeNorms: Set<String>
    ): String {
        val approved = kb.suggestedActions.filter { it.reviewStatus == "APPROVED" }
        val ranked = approved.filter { a ->
            val focusOk = a.focus.isEmpty() || focus.name in a.focus
            val exclOk = scenarioId == null || scenarioId !in a.excludedScenarios
            val notDup = norm(a.textVi) !in excludeNorms
            focusOk && exclOk && notDup
        }.sortedWith(
            compareByDescending<com.cartavia.app.domain.model.v3.SuggestedActionV3> { a ->
                var s = 0
                if (scenarioId != null && scenarioId in a.scenarios) s += 10
                if (focus.name in a.focus) s += 5
                s += a.concepts.count { it in concepts } * 3
                s
            }.thenBy { it.id }
        )
        if (ranked.isNotEmpty()) {
            val pool = ranked.take(minOf(4, ranked.size))
            return pool[(abs(seed) % pool.size).toInt()].textVi
        }
        return when (focus) {
            ReadingFocus.CAREER -> "Chọn đúng một đầu việc cụ thể nhất đang dang dở và dành 25 phút xử lý dứt điểm trước khi mở việc mới."
            ReadingFocus.LOVE -> "Viết gọn một câu về điều bạn đang mong đợi rồi chọn lúc cả hai thoải mái để chia sẻ nhẹ nhàng."
            ReadingFocus.FAMILY -> "Hỏi thăm một chuyện đời thường giản dị để giữ kết nối, hoặc tạm dừng khi cuộc nói chuyện bắt đầu căng."
            ReadingFocus.PERSONAL_GROWTH -> "Ghi ra hai điều đang chiếm tâm trí và chọn duy nhất một bước nhỏ trong tầm chủ động hôm nay."
            ReadingFocus.GENERAL -> "Hoàn tất một việc nhỏ vừa sức ngay hôm nay để tạo cảm giác vững vàng thay vì lo dàn trải."
        }
    }

    private fun pickPrompt(
        concepts: List<String>,
        focus: ReadingFocus,
        scenarioId: String?,
        kb: KnowledgeBaseV3,
        seed: Long,
        excludeNorms: Set<String>
    ): String {
        val approved = kb.reflectionPrompts.filter { it.reviewStatus == "APPROVED" }
        val ranked = approved.filter { p ->
            val focusOk = p.focus.isEmpty() || focus.name in p.focus
            val notDup = norm(p.textVi) !in excludeNorms
            focusOk && notDup
        }.sortedWith(
            compareByDescending<com.cartavia.app.domain.model.v3.ReflectionPromptV3> { p ->
                var s = 0
                if (scenarioId != null && scenarioId in p.scenarios) s += 10
                if (focus.name in p.focus) s += 5
                s += p.concepts.count { it in concepts } * 3
                s
            }.thenBy { it.id }
        )
        if (ranked.isNotEmpty()) {
            val pool = ranked.take(minOf(4, ranked.size))
            return pool[(abs(seed) % pool.size).toInt()].textVi
        }
        return when (focus) {
            ReadingFocus.CAREER -> "Điều gì trong công việc hiện tại vẫn khiến bạn muốn kiên trì cải thiện từng chút một?"
            ReadingFocus.LOVE -> "Trong mối quan hệ này, nhu cầu nào của bạn chưa từng được nói thành lời rõ ràng?"
            ReadingFocus.FAMILY -> "Đâu là ranh giới vừa bảo vệ được sự bình tĩnh của bạn vừa giữ được thiện chí trong nhà?"
            ReadingFocus.PERSONAL_GROWTH -> "Nếu bớt áp lực phải hoàn hảo ngay lập tức, bạn sẽ chọn làm điều gì trước tiên?"
            ReadingFocus.GENERAL -> "Chi tiết thực tế nào trước mắt đang rõ hơn những kịch bản bạn tự dựng trong đầu?"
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

    private fun oriDisplay(drawn: DrawnCard): String =
        if (drawn.orientation == CardOrientation.REVERSED) "Reversed" else "Upright"

    private fun shortClause(s: String): String {
        val trimmed = s.trim()
        val firstSent = trimmed.split(Regex("(?<=[.!?])\\s+")).firstOrNull()?.trim() ?: trimmed
        return ensurePeriod(lowercaseStart(stripTrailingDot(firstSent)))
    }

    private fun lowercaseStart(s: String): String {
        if (s.isEmpty()) return s
        // Preserve leading canonical English card name (e.g., "The Sun", "Nine of Cups")
        val firstWord = s.substringBefore(' ')
        if (firstWord.matches(Regex("^[A-Z][a-z]+$")) && (
                firstWord in CANONICAL_LEAD_WORDS || s.startsWith("Ace ") || s.startsWith("Two ") ||
                    s.startsWith("Three ") || s.startsWith("Four ") || s.startsWith("Five ") ||
                    s.startsWith("Six ") || s.startsWith("Seven ") || s.startsWith("Eight ") ||
                    s.startsWith("Nine ") || s.startsWith("Ten ")
                )
        ) {
            return s
        }
        return s.replaceFirstChar { it.lowercase() }
    }

    private fun stripTrailingDot(s: String): String = s.trim().trimEnd('.', ';', ',')

    private fun ensurePeriod(s: String): String {
        val t = s.trim()
        return if (t.isEmpty() || t.endsWith(".") || t.endsWith("!") || t.endsWith("?")) t else "$t."
    }

    private fun cleanText(s: String): String =
        s.replace(Regex("\\s+"), " ").replace("..", ".").replace(",.", ".").replace(" .", ".").trim()

    private fun norm(s: String): String =
        s.lowercase().replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").replace(Regex("\\s+"), " ").trim()

    companion object {
        const val INTERPRETER_VERSION_V31 = "enhanced-offline-v3.1"
        private val CANONICAL_LEAD_WORDS = setOf(
            "The", "Page", "Knight", "Queen", "King", "Strength", "Justice", "Temperance", "Death", "Judgement", "Wheel"
        )
    }
}
