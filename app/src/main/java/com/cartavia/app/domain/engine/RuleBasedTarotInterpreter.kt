package com.cartavia.app.domain.engine

import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardReflection
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.SpreadPosition
import com.cartavia.app.domain.model.TarotKnowledgeBase
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RuleBasedTarotInterpreter @Inject constructor(
    private val contextBuilder: ContextBuilder
) : ReadingInterpreter {

    override fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?
    ): ReadingInterpretation = interpretWithContext(
        spread = spread,
        drawnCards = drawnCards,
        focus = focus,
        scenario = null,
        emotionalProbe = emotionalProbe,
        userQuestionVi = "",
        knowledgeBase = TarotKnowledgeBase()
    )

    fun interpretWithContext(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL,
        scenario: ScenarioDefinition? = null,
        emotionalProbe: EmotionalProbeOption? = null,
        userQuestionVi: String = "",
        knowledgeBase: TarotKnowledgeBase = TarotKnowledgeBase()
    ): ReadingInterpretation {
        val packet = contextBuilder.build(
            spread = spread,
            drawnCards = drawnCards,
            focus = focus,
            scenario = scenario,
            emotionalProbe = emotionalProbe,
            userQuestionVi = userQuestionVi,
            knowledgeBase = knowledgeBase
        )

        val usedOpenings = mutableSetOf<String>()
        val reflections = packet.spread.positions.zip(packet.drawnCards).mapIndexed { index, (position, drawn) ->
            buildSlotReflection(
                slotIndex = index,
                position = position,
                drawn = drawn,
                packet = packet,
                usedOpenings = usedOpenings
            )
        }

        val overallSynthesis = buildSixPartSynthesis(packet, reflections, usedOpenings)
        val closingAction = selectBalancedAction(reflections)
        val closingPrompt = selectClosingPrompt(reflections, packet)

        return ReadingInterpretation(
            spreadType = packet.spread.type,
            reflections = reflections,
            energyTrajectory = packet.valenceTrajectory,
            averageValence = packet.averageValence,
            valenceDelta = packet.valenceDelta,
            overallSynthesis = overallSynthesis,
            closingSuggestedActionVi = closingAction,
            closingReflectionPromptVi = closingPrompt,
            journalPromptsVi = reflections.map { it.reflectionPromptVi }.distinct(),
            engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL
        )
    }

    private fun buildSlotReflection(
        slotIndex: Int,
        position: SpreadPosition,
        drawn: DrawnCard,
        packet: ReadingContextPacket,
        usedOpenings: MutableSet<String>
    ): CardReflection {
        val card = drawn.card
        val meaning = drawn.activeMeaning()
        val isReversed = drawn.orientation == CardOrientation.REVERSED
        val orientationLabel = if (isReversed) "Reversed" else "Upright"

        // Pick non-repeating variant across slots (Lexical Deduplication)
        val domainText = when (packet.focus) {
            ReadingFocus.GENERAL -> meaning.coreMeaningVariants.getOrNull(slotIndex % meaning.coreMeaningVariants.size.coerceAtLeast(1))
                ?: meaning.general
            ReadingFocus.LOVE -> meaning.love
            ReadingFocus.CAREER -> meaning.career
            ReadingFocus.FAMILY -> if (isReversed) {
                meaning.coreMeaningVariants.firstOrNull()?.ifBlank { meaning.general } ?: meaning.general
            } else {
                card.domains.family.ifBlank { meaning.general }
            }
            ReadingFocus.PERSONAL_GROWTH -> if (isReversed) {
                meaning.coreMeaningVariants.firstOrNull()?.ifBlank { meaning.general } ?: meaning.general
            } else {
                card.domains.personalGrowth.ifBlank { meaning.general }
            }
        }

        val slotNuance = when {
            position.labelEn.contains("Past", ignoreCase = true) || position.labelEn.contains("Foundation", ignoreCase = true) ->
                card.positionNuances.past
            position.labelEn.contains("Future", ignoreCase = true) || position.labelEn.contains("Awareness", ignoreCase = true) ->
                card.positionNuances.future
            position.labelEn.contains("Advice", ignoreCase = true) || position.labelEn.contains("Approach", ignoreCase = true) ->
                card.positionNuances.advice
            position.labelEn.contains("Challenge", ignoreCase = true) || position.labelEn.contains("Influencing", ignoreCase = true) ->
                card.positionNuances.challenge
            else -> card.positionNuances.present
        }

        val isSingleCard = packet.drawnCards.size == 1
        val openingTemplate = if (isSingleCard) {
            ""
        } else {
            pickUnusedOpening(
                sectionKey = "spread_position",
                kb = packet.knowledgeBase,
                usedOpenings = usedOpenings,
                fallback = "Tại vị trí ${position.labelVi},"
            ).replace("{slot_label_vi}", position.labelVi)
        }

        val reversedNote = if (isReversed) {
            " (Chiều Reversed nhấn mạnh sự tự quan sát bên trong, nhịp chậm lại hoặc điểm cần điều chỉnh nhẹ nhàng, không phải điềm xấu cố định.)"
        } else {
            ""
        }

        val scenarioNote = if (slotIndex == 0 && packet.scenario != null) {
            " Trong bối cảnh ${packet.scenario.labelVi}: ${packet.scenario.framingVi}"
        } else {
            ""
        }

        val composedMeaning = buildString {
            if (openingTemplate.isNotBlank()) {
                append(openingTemplate)
                append(" ")
            }
            append(card.nameEn)
            append(" (")
            append(orientationLabel)
            append(") — ")
            append(domainText)
            if (slotNuance.isNotBlank() && !domainText.contains(slotNuance)) {
                append(" ")
                append(slotNuance)
            }
            append(reversedNote)
            append(scenarioNote)
        }.trim()

        val prompt = card.reflectionQuestions.getOrNull(slotIndex % card.reflectionQuestions.size.coerceAtLeast(1))
            ?.takeIf { it.isNotBlank() }
            ?: meaning.reflectionPrompt

        return CardReflection(
            position = position,
            drawnCard = drawn,
            focusedMeaningVi = composedMeaning,
            suggestedActionVi = meaning.suggestedAction,
            reflectionPromptVi = prompt,
            valence = drawn.activeValence(),
            contextualInsightVi = domainText
        )
    }

    private fun buildSixPartSynthesis(
        packet: ReadingContextPacket,
        reflections: List<CardReflection>,
        usedOpenings: MutableSet<String>
    ): String {
        val topicVi = when (packet.focus) {
            ReadingFocus.GENERAL -> "Tổng quan"
            ReadingFocus.LOVE -> "Tình cảm"
            ReadingFocus.CAREER -> "Sự nghiệp"
            ReadingFocus.FAMILY -> "Gia đình"
            ReadingFocus.PERSONAL_GROWTH -> "Cảm xúc & Phát triển"
        }

        // 1. Context framing
        val contextOpening = pickUnusedOpening(
            sectionKey = "context",
            kb = packet.knowledgeBase,
            usedOpenings = usedOpenings,
            fallback = "Trong không gian chiêm nghiệm về $topicVi hôm nay,"
        ).replace("{topic_vi}", topicVi)

        val scenarioPart = packet.scenario?.let {
            " với bối cảnh ${it.labelVi} (${it.framingVi})"
        } ?: ""

        val probePart = packet.emotionalProbe?.let {
            " Tâm thế “${it.labelVi}” gợi nhắc bạn ưu tiên sự nhẹ nhàng và chân thực với cảm nhận của chính mình."
        } ?: ""

        // 2. Card connections & Archetypal Pairings
        val pairingText = packet.matchedPairings.firstOrNull()?.let {
            " Điểm nhấn đặc biệt từ cặp ${it.pairTitle}: ${it.synthesisVi}"
        } ?: ""

        // 3. Elemental rule
        val elementalText = when {
            packet.missingEarthInMultiCard ->
                packet.knowledgeBase.combinations.elementalRules
                    .firstOrNull { it.condition == "missing_earth_in_multi_card" }
                    ?.synthesisVi
                    ?.let { " $it" }
                    ?: ""
            packet.dominantElement != null ->
                packet.knowledgeBase.combinations.elementalRules
                    .firstOrNull { it.elements.contains(packet.dominantElement) }
                    ?.synthesisVi
                    ?.let { " $it" }
                    ?: ""
            else -> ""
        }

        // 4. Trajectory & Orientation Ratio
        val trajectoryRuleText = packet.knowledgeBase.combinations.valenceTrajectoryRules
            .firstOrNull { it.trajectory == packet.valenceTrajectory.name }
            ?.framingVi
            ?: "Dòng chảy năng lượng hiện tại mời bạn quan sát điềm tĩnh từng chuyển biến nhỏ."

        val uprightRatio = if (packet.drawnCards.isNotEmpty()) {
            packet.uprightCount.toFloat() / packet.drawnCards.size.toFloat()
        } else {
            1f
        }
        val ratioText = packet.knowledgeBase.combinations.orientationRatioRules
            .sortedByDescending { it.minUprightRatio }
            .firstOrNull { uprightRatio >= it.minUprightRatio }
            ?.framingVi
            ?: "Tỷ lệ ${packet.uprightCount}/${packet.drawnCards.size} lá Upright cho thấy sự cân bằng giữa chủ động bên ngoài và tự vấn bên trong."

        val leadCard = reflections.firstOrNull()?.drawnCard?.card?.nameEn ?: "lá bài"

        if (packet.drawnCards.size == 1) {
            val isDailyDraw = packet.userQuestionVi.isBlank() &&
                packet.scenario == null &&
                packet.focus == ReadingFocus.GENERAL
            return buildString {
                if (isDailyDraw) {
                    append("Với lá $leadCard hôm nay, hãy giữ nhịp quan sát nhẹ nhàng qua những việc đời thường thay vì vội kết luận.")
                } else {
                    append("Với chủ đề $topicVi hôm nay, lá $leadCard đặt ra một góc nhìn tập trung")
                    append(scenarioPart)
                    append(".")
                }
                append(probePart)
                append(" ")
                append(trajectoryRuleText)
            }.trim()
        }

        return buildString {
            append(contextOpening)
            append(" ")
            append(leadCard)
            append(" mở ra mạch chiêm nghiệm")
            append(scenarioPart)
            append(".")
            append(probePart)
            append(pairingText)
            append(" ")
            append(trajectoryRuleText)
            append(elementalText)
            append(" ")
            append(ratioText)
        }.trim()
    }

    private fun pickUnusedOpening(
        sectionKey: String,
        kb: TarotKnowledgeBase,
        usedOpenings: MutableSet<String>,
        fallback: String
    ): String {
        val variants = kb.templates.firstOrNull { it.key == sectionKey }?.openingVariantsVi.orEmpty()
        val chosen = variants.firstOrNull { it !in usedOpenings } ?: variants.firstOrNull() ?: fallback
        usedOpenings += chosen
        return chosen
    }

    private fun selectBalancedAction(reflections: List<CardReflection>): String =
        reflections.lastOrNull()?.suggestedActionVi
            ?: "Hãy dành năm phút yên tĩnh hít thở sâu và ghi lại một bước nhỏ khả thi nhất cho hôm nay."

    private fun selectClosingPrompt(
        reflections: List<CardReflection>,
        packet: ReadingContextPacket
    ): String = reflections.lastOrNull()?.reflectionPromptVi
        ?: packet.scenario?.let { "Trong bối cảnh ${it.labelVi}, điều gì giúp bạn thấy bình tĩnh nhất lúc này?" }
        ?: "Điều gì bên trong bạn đang cần được lắng nghe dịu dàng nhất hôm nay?"
}
