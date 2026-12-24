package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.domain.engine.ReadingContextPacket
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardReflection
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadPosition
import com.cartavia.app.domain.nlp.QuestionType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NarrativeComposer @Inject constructor(
    private val knowledgeGraph: TarotKnowledgeGraph,
    private val retriever: OfflineContentRetriever
) {

    fun compose(packet: ReadingContextPacket): ReadingInterpretation {
        val usedSentences = mutableSetOf<String>()
        val usedFragmentIds = mutableSetOf<String>()
        val usedConnectors = mutableSetOf<String>()
        val usedConceptClusters = mutableSetOf<String>()

        val reflections = packet.spread.positions.zip(packet.drawnCards).mapIndexed { index, (pos, drawn) ->
            composeSlotReflection(
                slotIndex = index,
                position = pos,
                drawn = drawn,
                packet = packet,
                usedSentences = usedSentences,
                usedFragmentIds = usedFragmentIds,
                usedConnectors = usedConnectors,
                usedConceptClusters = usedConceptClusters
            )
        }

        val synthesis = composeOverallSynthesis(packet, reflections, usedSentences)
        val fallbackAction = reflections.lastOrNull()?.suggestedActionVi
            ?: "Hãy dành mười phút yên tĩnh hít thở chậm và ghi lại một bước nhỏ thiết thực nhất mà bạn có thể thực hiện nhẹ nhàng trong hôm nay."
        val action = ensureWordBudgetAction(
            retriever.retrieveBestAction(packet.relevantConcepts, packet, fallbackAction)
        )
        val fallbackPrompt = reflections.lastOrNull()?.reflectionPromptVi
            ?: "Điều gì bên trong bạn đang cần được lắng nghe rõ ràng và dịu dàng nhất lúc này?"
        val closingPrompt = retriever.retrieveBestPrompt(packet.relevantConcepts, packet, fallbackPrompt)

        return ReadingInterpretation(
            spreadType = packet.spread.type,
            reflections = reflections,
            energyTrajectory = packet.valenceTrajectory,
            averageValence = packet.averageValence,
            valenceDelta = packet.valenceDelta,
            overallSynthesis = synthesis,
            closingSuggestedActionVi = action,
            closingReflectionPromptVi = closingPrompt,
            journalPromptsVi = reflections.map { it.reflectionPromptVi }.distinct(),
            engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL,
            interpreterVersion = INTERPRETER_VERSION,
            knowledgeBaseVersion = packet.knowledgeBase.knowledgeBaseVersion
        )
    }

    private fun composeSlotReflection(
        slotIndex: Int,
        position: SpreadPosition,
        drawn: DrawnCard,
        packet: ReadingContextPacket,
        usedSentences: MutableSet<String>,
        usedFragmentIds: MutableSet<String>,
        usedConnectors: MutableSet<String>,
        usedConceptClusters: MutableSet<String>
    ): CardReflection {
        val card = drawn.card
        val meaning = drawn.activeMeaning()
        val isReversed = drawn.orientation == CardOrientation.REVERSED
        val orientationLabel = if (isReversed) "Reversed" else "Upright"
        val cardConcepts = knowledgeGraph.resolveConceptsForCard(drawn, packet.knowledgeBase)

        val coreDomainText = when (packet.focus) {
            ReadingFocus.GENERAL -> {
                val variants = meaning.coreMeaningVariants
                if (variants.isNotEmpty()) {
                    val idx = ((kotlin.math.abs(packet.sessionSeed) + slotIndex) % variants.size).toInt()
                    variants[idx]
                } else meaning.general
            }
            ReadingFocus.LOVE -> meaning.love
            ReadingFocus.CAREER -> meaning.career
            ReadingFocus.FAMILY -> card.domains.family.ifBlank { meaning.general }
            ReadingFocus.PERSONAL_GROWTH -> card.domains.personalGrowth.ifBlank { meaning.general }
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

        val connector = if (slotIndex == 0) {
            val firstOpenings = listOf(
                "Tại vị trí ${position.labelVi},",
                "Mở đầu ở vị trí ${position.labelVi},",
                "Ở điểm tựa ${position.labelVi},",
                "Nhìn vào vị trí ${position.labelVi},"
            )
            firstOpenings[(kotlin.math.abs(packet.sessionSeed) % firstOpenings.size).toInt()]
        } else {
            val prevCard = packet.drawnCards.getOrNull(slotIndex - 1)?.card
            val relType = prevCard?.let { prev ->
                packet.cardRelationships.firstOrNull {
                    (it.sourceId == prev.id && it.targetId == card.id) ||
                        (it.targetId == prev.id && it.sourceId == card.id)
                }?.type?.name
            }
            val pool = when (relType) {
                "CONTRASTING", "TENSION" ->
                    packet.knowledgeBase.transitions.contrastConnectorsVi.ifEmpty {
                        packet.knowledgeBase.transitions.slotConnectorsVi
                    }
                "REINFORCING", "COMPLEMENTARY" ->
                    packet.knowledgeBase.transitions.reinforceConnectorsVi.ifEmpty {
                        packet.knowledgeBase.transitions.slotConnectorsVi
                    }
                else -> packet.knowledgeBase.transitions.slotConnectorsVi
            }
            val available = pool.filter { it !in usedConnectors }
            val picked = if (available.isNotEmpty()) {
                val idx = ((kotlin.math.abs(packet.sessionSeed) + slotIndex) % available.size).toInt()
                available[idx]
            } else {
                "Tiếp nối mạch suy tư,"
            }
            usedConnectors += picked
            "$picked ở vị trí ${position.labelVi},"
        }

        val fragment = retriever.retrieveBestFragment(
            drawn = drawn,
            position = position,
            cardConcepts = cardConcepts,
            packet = packet,
            usedFragmentIds = usedFragmentIds
        )?.also { text ->
            packet.knowledgeBase.narrativeFragments.firstOrNull { it.textVi == text }?.id?.let {
                usedFragmentIds += it
            }
        }

        val reversedNotes = listOf(
            "Chiều Reversed mời bạn quay về quan sát nhịp bên trong và điều chỉnh nhẹ nhàng thay vì vội kết luận.",
            "Ở chiều Reversed, thông điệp nghiêng về sự rà soát chậm rãi và tháo gỡ điểm vướng mắc từ bên trong.",
            "Lá bài xuất hiện theo chiều Reversed nhấn mạnh nhu cầu tạm lùi một nhịp để kiểm chứng lại kỳ vọng của chính mình.",
            "Chiều Reversed nhắc bạn chú ý đến phần cảm xúc hoặc thói quen còn bị nén lại trước khi quyết định bước tiếp."
        )

        val composed = buildString {
            append(connector)
            append(" ")
            append(card.nameEn)
            append(" (")
            append(orientationLabel)
            append(") — ")
            val coreDedup = deduplicateSentence(coreDomainText, usedSentences)
            append(coreDedup)
            recordConceptCluster(coreDedup, usedConceptClusters)

            if (slotNuance.isNotBlank() &&
                !isSemanticallyDuplicate(slotNuance, usedSentences) &&
                !sharesConceptCluster(slotNuance, usedConceptClusters)
            ) {
                append(" ")
                append(deduplicateSentence(slotNuance, usedSentences))
                recordConceptCluster(slotNuance, usedConceptClusters)
            }

            if (isReversed) {
                val revNote = reversedNotes[((kotlin.math.abs(packet.sessionSeed) + slotIndex) % reversedNotes.size).toInt()]
                if (!isSemanticallyDuplicate(revNote, usedSentences)) {
                    append(" ")
                    append(deduplicateSentence(revNote, usedSentences))
                }
            }

            if (!fragment.isNullOrBlank() &&
                !isSemanticallyDuplicate(fragment, usedSentences) &&
                !sharesConceptCluster(fragment, usedConceptClusters)
            ) {
                append(" ")
                append(deduplicateSentence(fragment, usedSentences))
                recordConceptCluster(fragment, usedConceptClusters)
            }
        }.trim()

        val prompt = card.reflectionQuestions.getOrNull(slotIndex % card.reflectionQuestions.size.coerceAtLeast(1))
            ?.takeIf { it.isNotBlank() }
            ?: meaning.reflectionPrompt

        return CardReflection(
            position = position,
            drawnCard = drawn,
            focusedMeaningVi = composed,
            suggestedActionVi = ensureWordBudgetAction(meaning.suggestedAction),
            reflectionPromptVi = prompt,
            valence = drawn.activeValence(),
            contextualInsightVi = coreDomainText
        )
    }

    private fun composeOverallSynthesis(
        packet: ReadingContextPacket,
        reflections: List<CardReflection>,
        usedSentences: MutableSet<String>
    ): String {
        val topicVi = when (packet.focus) {
            ReadingFocus.GENERAL -> "Tổng quan"
            ReadingFocus.LOVE -> "Tình cảm"
            ReadingFocus.CAREER -> "Sự nghiệp"
            ReadingFocus.FAMILY -> "Gia đình"
            ReadingFocus.PERSONAL_GROWTH -> "Cảm xúc & Phát triển"
        }

        val openings = packet.knowledgeBase.transitions.synthesisOpeningsVi
        val openingTemplate = if (openings.isNotEmpty()) {
            val idx = (kotlin.math.abs(packet.sessionSeed) % openings.size).toInt()
            openings[idx]
        } else {
            "Tổng hòa các lá bài trong phiên chiêm nghiệm về {topic_vi} hôm nay,"
        }.replace("{topic_vi}", topicVi)

        val entityNote = if (packet.extractedEntities.isNotEmpty()) {
            " xoay quanh mối quan tâm về ${packet.extractedEntities.take(3).joinToString(", ")}"
        } else ""

        val scenarioNote = packet.scenario?.let {
            " trong bối cảnh ${it.labelVi} (${it.framingVi})"
        } ?: ""

        val questionTypeNote = when (packet.questionType) {
            QuestionType.YES_NO_DECISION ->
                " Thay vì áp đặt một câu trả lời có hoặc không cứng nhắc, trải bài soi chiếu những yếu tố cần cân nhắc để bạn tự quyết định."
            QuestionType.COMPARISON ->
                " Các lá bài đặt hai hướng đi cạnh nhau để bạn nhìn rõ giá trị cốt lõi của từng lựa chọn."
            else -> ""
        }

        val relationships = knowledgeGraph.resolveRelationshipsBetweenDrawnCards(
            packet.drawnCards,
            packet.knowledgeBase
        )
        val relationshipText = relationships
            .map { it.synthesisVi }
            .filter { it.isNotBlank() && !isSemanticallyDuplicate(it, usedSentences) }
            .take(2)
            .joinToString(" ")
            .let { if (it.isNotBlank()) " $it" else "" }

        val trajectoryText = packet.knowledgeBase.combinations.valenceTrajectoryRules
            .firstOrNull { it.trajectory == packet.valenceTrajectory.name }
            ?.framingVi
            ?.takeIf { !isSemanticallyDuplicate(it, usedSentences) }
            ?.let { " $it" }
            ?: ""

        val contradictionText = packet.contradictorySignals
            .firstOrNull()
            ?.takeIf { !isSemanticallyDuplicate(it, usedSentences) }
            ?.let { " $it" }
            ?: ""

        val personalizationNote = packet.personalizationContext?.let { ctx ->
            if (ctx.recentReadingCount7Days >= 3 && ctx.recentTopics.count { it == topicVi } >= 2) {
                " Trong những lần chiêm nghiệm gần đây, bạn nhiều lần quay lại chủ đề $topicVi; bạn có thể đối chiếu điều gì đã thay đổi trong góc nhìn của mình."
            } else ""
        } ?: ""

        val leadCard = reflections.firstOrNull()?.drawnCard?.card?.nameEn ?: "trải bài"
        val leadVerbs = listOf(
            "$leadCard mở ra trọng tâm suy ngẫm",
            "$leadCard đặt điểm tựa quan sát chính",
            "hình ảnh từ $leadCard gợi ý trục suy tư"
        )
        val leadPhrase = leadVerbs[(kotlin.math.abs(packet.sessionSeed) % leadVerbs.size).toInt()]

        return buildString {
            append(openingTemplate)
            append(" ")
            append(leadPhrase)
            append(entityNote)
            append(scenarioNote)
            append(".")
            append(questionTypeNote)
            append(relationshipText)
            append(trajectoryText)
            append(contradictionText)
            append(personalizationNote)
        }.trim()
    }

    private fun recordConceptCluster(sentence: String, usedClusters: MutableSet<String>) {
        val norm = normalizeForDedup(sentence)
        CONCEPT_CLUSTERS.forEach { (clusterId, phrases) ->
            if (phrases.any { it in norm }) {
                usedClusters += clusterId
            }
        }
    }

    private fun sharesConceptCluster(sentence: String, usedClusters: Set<String>): Boolean {
        val norm = normalizeForDedup(sentence)
        return CONCEPT_CLUSTERS.any { (clusterId, phrases) ->
            clusterId in usedClusters && phrases.any { it in norm }
        }
    }

    private fun isSemanticallyDuplicate(candidate: String, usedSentences: Set<String>): Boolean {
        val normCand = normalizeForDedup(candidate)
        if (normCand.isBlank()) return true
        if (normCand in usedSentences) return true
        val candTokens = normCand.split(' ').filter { it.length > 2 }.toSet()
        if (candTokens.isEmpty()) return false
        return usedSentences.any { existing ->
            val existingTokens = existing.split(' ').filter { it.length > 2 }.toSet()
            if (existingTokens.isEmpty()) false
            else {
                val overlap = candTokens.intersect(existingTokens).size.toDouble() /
                    minOf(candTokens.size, existingTokens.size).coerceAtLeast(1)
                overlap >= 0.72
            }
        }
    }

    private fun deduplicateSentence(sentence: String, usedSentences: MutableSet<String>): String {
        usedSentences += normalizeForDedup(sentence)
        return sentence.trim()
    }

    private fun normalizeForDedup(text: String): String =
        text.lowercase().replace(Regex("[^\\p{L}\\p{Nd}\\s]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun ensureWordBudgetAction(raw: String): String {
        val words = raw.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size in 25..40) return raw.trim()
        if (words.size > 40) return words.take(38).joinToString(" ").trimEnd(',', ';') + "."
        // Pad short card-level actions cleanly to 25-40 Vietnamese words without altering meaning
        val suffix = "Hãy thực hiện bước nhỏ này một cách thoải mái, không áp lực và lắng nghe cảm nhận của bản thân."
        val combined = (raw.trim().trimEnd('.') + ". " + suffix).split(Regex("\\s+")).filter { it.isNotBlank() }
        return if (combined.size <= 40) combined.joinToString(" ") else combined.take(38).joinToString(" ") + "."
    }

    companion object {
        const val INTERPRETER_VERSION = "enhanced-offline-2.2"

        private val CONCEPT_CLUSTERS = mapOf(
            "NEW_BEGINNING_CLUSTER" to listOf("khởi đầu mới", "hành trình mới", "chương mới", "bước đầu tiên"),
            "PAUSE_REFLECT_CLUSTER" to listOf("tạm dừng", "khoảng lặng", "chậm lại", "lắng xuống"),
            "BOUNDARY_CLUSTER" to listOf("ranh giới rõ ràng", "ranh giới lành mạnh", "giữ ranh giới"),
            "RECOVERY_CLUSTER" to listOf("hồi phục nhịp nhàng", "khoảng nghỉ", "chăm sóc bản thân")
        )
    }
}
