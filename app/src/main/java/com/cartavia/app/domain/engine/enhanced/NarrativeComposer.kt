package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.domain.engine.ContradictorySignal
import com.cartavia.app.domain.engine.ReadingContextPacket
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardReflection
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadPosition
import com.cartavia.app.domain.model.SpreadType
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
        val isSingleCard = packet.drawnCards.size == 1

        val reflections = packet.spread.positions.zip(packet.drawnCards).mapIndexed { index, (pos, drawn) ->
            if (isSingleCard) {
                composeSingleCardReflection(
                    position = pos,
                    drawn = drawn,
                    packet = packet,
                    usedSentences = usedSentences,
                    usedFragmentIds = usedFragmentIds,
                    usedConceptClusters = usedConceptClusters
                )
            } else {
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
        }

        val synthesis = if (isSingleCard) {
            composeSingleCardSynthesis(packet, reflections.firstOrNull(), usedSentences)
        } else {
            composeMultiCardSynthesis(packet, reflections, usedSentences)
        }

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
            overallSynthesis = cleanPunctuation(synthesis),
            closingSuggestedActionVi = cleanPunctuation(action),
            closingReflectionPromptVi = cleanPunctuation(closingPrompt),
            journalPromptsVi = reflections.map { cleanPunctuation(it.reflectionPromptVi) }.distinct(),
            engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL,
            interpreterVersion = INTERPRETER_VERSION,
            knowledgeBaseVersion = packet.knowledgeBase.knowledgeBaseVersion
        )
    }

    private fun composeSingleCardReflection(
        position: SpreadPosition,
        drawn: DrawnCard,
        packet: ReadingContextPacket,
        usedSentences: MutableSet<String>,
        usedFragmentIds: MutableSet<String>,
        usedConceptClusters: MutableSet<String>
    ): CardReflection {
        val card = drawn.card
        val meaning = drawn.activeMeaning()
        val isReversed = drawn.orientation == CardOrientation.REVERSED
        val orientationLabel = if (isReversed) "Reversed" else "Upright"
        val cardConcepts = knowledgeGraph.resolveConceptsForCard(drawn, packet.knowledgeBase)
        val coreDomainText = resolveCoreDomainText(drawn, packet, slotIndex = 0)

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

        val composed = buildString {
            append(card.nameEn)
            append(" (")
            append(orientationLabel)
            append(") — ")
            val coreDedup = deduplicateSentence(coreDomainText, usedSentences)
            append(coreDedup)
            recordConceptCluster(coreDedup, usedConceptClusters)

            val nuance = card.positionNuances.present
            if (nuance.isNotBlank() &&
                !isSemanticallyDuplicate(nuance, usedSentences) &&
                !sharesConceptCluster(nuance, usedConceptClusters)
            ) {
                append(" ")
                append(deduplicateSentence(nuance, usedSentences))
                recordConceptCluster(nuance, usedConceptClusters)
            }

            if (isReversed) {
                val revNote = SINGLE_CARD_REVERSED_NOTES[(kotlin.math.abs(packet.sessionSeed) % SINGLE_CARD_REVERSED_NOTES.size).toInt()]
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

        val prompt = card.reflectionQuestions.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: meaning.reflectionPrompt

        return CardReflection(
            position = position,
            drawnCard = drawn,
            focusedMeaningVi = cleanPunctuation(composed),
            suggestedActionVi = ensureWordBudgetAction(meaning.suggestedAction),
            reflectionPromptVi = prompt,
            valence = drawn.activeValence(),
            contextualInsightVi = coreDomainText
        )
    }

    private fun composeSingleCardSynthesis(
        packet: ReadingContextPacket,
        reflection: CardReflection?,
        usedSentences: MutableSet<String>
    ): String {
        val drawn = reflection?.drawnCard ?: return ""
        val cardName = drawn.card.nameEn
        val orientationLabel = if (drawn.orientation == CardOrientation.REVERSED) "Reversed" else "Upright"
        val topicVi = focusLabelVi(packet.focus)
        val isDailyDraw = packet.userQuestionVi.isBlank() &&
            packet.scenario == null &&
            packet.focus == ReadingFocus.GENERAL

        if (isDailyDraw) {
            val dailyTemplates = listOf(
                "Trong nhịp sống hôm nay, lá $cardName ($orientationLabel) gợi nhắc một điểm quan sát gọn nhẹ để bạn lắng nghe cách mình phản hồi qua từng việc nhỏ.",
                "Lá $cardName ($orientationLabel) là điểm tựa quan sát cho ngày hôm nay; bạn có thể giữ tâm thế thoải mái để nhận ra điều gì đang cần sự chú ý của mình.",
                "Cho lần rút bài hằng ngày với $cardName ($orientationLabel), hãy xem đây như một lời nhắc dịu dàng giúp bạn hiện diện rõ ràng hơn trong các lựa chọn nhỏ hôm nay."
            )
            val base = dailyTemplates[(kotlin.math.abs(packet.sessionSeed) % dailyTemplates.size).toInt()]
            val sym = drawn.card.symbolism.takeIf { it.isNotBlank() && !isSemanticallyDuplicate(it, usedSentences) }
            return if (sym != null) "$base $sym" else base
        }

        val entityNote = formatEntityClause(packet.extractedEntities)
        val scenarioNote = packet.scenario?.let {
            " trong bối cảnh ${it.labelVi} (${it.framingVi})"
        } ?: ""

        val opener = if (packet.userQuestionVi.isNotBlank()) {
            "Đặt $cardName ($orientationLabel) cạnh băn khoăn về $topicVi$entityNote$scenarioNote,"
        } else {
            "Nhìn vào $cardName ($orientationLabel) trong chủ đề $topicVi$scenarioNote,"
        }

        val leadInsight = when (packet.questionType) {
            QuestionType.YES_NO_DECISION ->
                " lá bài không áp đặt câu trả lời có hay không cứng nhắc, mà làm rõ yếu tố cần cân nhắc để bạn tự quyết định."
            QuestionType.COMPARISON ->
                " lá bài gợi ý bạn đối chiếu trực tiếp giá trị cốt lõi của từng hướng đi trước khi chốt."
            else ->
                " trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức."
        }

        val signalText = renderInternalSignals(packet.internalSignals, isSingleCard = true, usedSentences = usedSentences)

        val personalizationNote = packet.personalizationContext?.let { ctx ->
            if (ctx.recentReadingCount7Days >= 3 && ctx.recentTopics.count { it == topicVi } >= 2) {
                " Gần đây bạn nhiều lần quay lại chủ đề $topicVi; hãy để ý xem góc nhìn của mình hôm nay đã thay đổi ra sao."
            } else ""
        } ?: ""

        return buildString {
            append(opener)
            append(leadInsight)
            append(signalText)
            append(personalizationNote)
        }.trim()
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
        val coreDomainText = resolveCoreDomainText(drawn, packet, slotIndex)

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
                val revNote = SINGLE_CARD_REVERSED_NOTES[((kotlin.math.abs(packet.sessionSeed) + slotIndex) % SINGLE_CARD_REVERSED_NOTES.size).toInt()]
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
            focusedMeaningVi = cleanPunctuation(composed),
            suggestedActionVi = ensureWordBudgetAction(meaning.suggestedAction),
            reflectionPromptVi = prompt,
            valence = drawn.activeValence(),
            contextualInsightVi = coreDomainText
        )
    }

    private fun composeMultiCardSynthesis(
        packet: ReadingContextPacket,
        reflections: List<CardReflection>,
        usedSentences: MutableSet<String>
    ): String {
        val topicVi = focusLabelVi(packet.focus)
        val entityNote = formatEntityClause(packet.extractedEntities)
        val scenarioNote = packet.scenario?.let {
            " trong bối cảnh ${it.labelVi} (${it.framingVi})"
        } ?: ""

        val cards = reflections.map { it.drawnCard.card.nameEn }
        val spreadSynthesisLead = when (packet.spread.type) {
            SpreadType.THREE_CARD_FLOW -> {
                val past = cards.getOrNull(0) ?: "Quá khứ"
                val present = cards.getOrNull(1) ?: "Hiện tại"
                val future = cards.getOrNull(2) ?: "Tương lai"
                "Nhìn xuyên suốt dòng thời gian về $topicVi$entityNote$scenarioNote, nền tảng từ $past đang dẫn tới điểm tựa $present, còn $future chỉ gợi ra xu hướng có thể mở ra nếu bạn giữ cách tiếp cận hiện tại chứ không phải kết cục cố định."
            }
            SpreadType.SITUATION_CHALLENGE_ADVICE -> {
                val situation = cards.getOrNull(0) ?: "Tình huống"
                val challenge = cards.getOrNull(1) ?: "Thử thách"
                val advice = cards.getOrNull(2) ?: "Gợi mở"
                "Xét theo cấu trúc Tình huống – Thử thách – Gợi mở cho chủ đề $topicVi$entityNote$scenarioNote, bối cảnh $situation đang chạm vào nút thắt $challenge, từ đó $advice đề xuất một hướng tiếp cận trực tiếp để tháo gỡ."
            }
            SpreadType.MIND_BODY_SPIRIT -> {
                val mind = cards.getOrNull(0) ?: "Tâm trí"
                val body = cards.getOrNull(1) ?: "Thân thể"
                val spirit = cards.getOrNull(2) ?: "Nội tâm"
                "Nhìn qua ba chiều Tâm trí – Thân thể – Nội tâm về chủ đề $topicVi$entityNote$scenarioNote, dòng suy nghĩ $mind đang phản chiếu qua trải nghiệm thể chất $body, và điểm tựa giá trị $spirit giúp bạn giữ được sự cân bằng bên trong."
            }
            else -> {
                val openings = packet.knowledgeBase.transitions.synthesisOpeningsVi
                val openingTemplate = if (openings.isNotEmpty()) {
                    val idx = (kotlin.math.abs(packet.sessionSeed) % openings.size).toInt()
                    openings[idx]
                } else {
                    "Tổng hợp các vị trí trong chủ đề {topic_vi},"
                }.replace("{topic_vi}", topicVi)
                val leadCard = cards.firstOrNull() ?: "trải bài"
                "$openingTemplate $leadCard đặt điểm tựa quan sát chính$entityNote$scenarioNote."
            }
        }

        val questionTypeNote = when (packet.questionType) {
            QuestionType.YES_NO_DECISION ->
                " Thay vì áp đặt câu trả lời có hoặc không cứng nhắc, trải bài soi chiếu các yếu tố cần cân nhắc để bạn tự quyết định."
            QuestionType.COMPARISON ->
                " Các lá bài đặt những hướng đi cạnh nhau để bạn nhìn rõ giá trị cốt lõi của từng lựa chọn."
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

        // Apply valence trajectory framing only where semantically meaningful (chronological / 5-card spreads)
        val trajectoryText = if (packet.spread.type != SpreadType.MIND_BODY_SPIRIT &&
            packet.spread.type != SpreadType.SITUATION_CHALLENGE_ADVICE
        ) {
            packet.knowledgeBase.combinations.valenceTrajectoryRules
                .firstOrNull { it.trajectory == packet.valenceTrajectory.name }
                ?.framingVi
                ?.takeIf { !isSemanticallyDuplicate(it, usedSentences) }
                ?.let { " $it" }
                ?: ""
        } else ""

        val signalText = renderInternalSignals(packet.internalSignals, isSingleCard = false, usedSentences = usedSentences)

        val personalizationNote = packet.personalizationContext?.let { ctx ->
            if (ctx.recentReadingCount7Days >= 3 && ctx.recentTopics.count { it == topicVi } >= 2) {
                " Trong những lần gần đây, bạn nhiều lần quay lại chủ đề $topicVi; bạn có thể đối chiếu điều gì đã thay đổi trong góc nhìn của mình."
            } else ""
        } ?: ""

        return buildString {
            append(spreadSynthesisLead)
            append(questionTypeNote)
            append(relationshipText)
            append(trajectoryText)
            append(signalText)
            append(personalizationNote)
        }.trim()
    }

    private fun resolveCoreDomainText(
        drawn: DrawnCard,
        packet: ReadingContextPacket,
        slotIndex: Int
    ): String {
        val card = drawn.card
        val meaning = drawn.activeMeaning()
        return when (packet.focus) {
            ReadingFocus.GENERAL -> {
                val variants = meaning.coreMeaningVariants
                if (variants.isNotEmpty()) {
                    val idx = ((kotlin.math.abs(packet.sessionSeed) + slotIndex) % variants.size).toInt()
                    variants[idx]
                } else meaning.general
            }
            ReadingFocus.LOVE -> meaning.love
            ReadingFocus.CAREER -> meaning.career
            ReadingFocus.FAMILY -> if (drawn.orientation == CardOrientation.REVERSED) {
                meaning.coreMeaningVariants.firstOrNull()?.ifBlank { meaning.general } ?: meaning.general
            } else {
                card.domains.family.ifBlank { meaning.general }
            }
            ReadingFocus.PERSONAL_GROWTH -> if (drawn.orientation == CardOrientation.REVERSED) {
                meaning.coreMeaningVariants.firstOrNull()?.ifBlank { meaning.general } ?: meaning.general
            } else {
                card.domains.personalGrowth.ifBlank { meaning.general }
            }
        }
    }

    private fun renderInternalSignals(
        signals: List<ContradictorySignal>,
        isSingleCard: Boolean,
        usedSentences: MutableSet<String>
    ): String {
        val mapped = signals.mapNotNull { sig ->
            when (sig) {
                ContradictorySignal.QUESTION_NEGATION_WITH_BRIGHT_CARDS ->
                    if (isSingleCard) {
                        "Dù câu hỏi mang theo chút băn khoăn hay dè dặt, lá bài vẫn gợi ra một điểm sáng thực tế để bạn cân nhắc."
                    } else {
                        "Dù câu hỏi mang theo chút băn khoăn hay dè dặt, trải bài vẫn gợi ra một điểm sáng thực tế để bạn cân nhắc."
                    }
                ContradictorySignal.SHIFTING_POLARITY ->
                    if (isSingleCard) null
                    else "Các lá bài mang hai sắc thái đối lập nhau, phản ánh sự chuyển dịch đáng lưu tâm giữa các khía cạnh trong câu chuyện."
            }
        }.firstOrNull { !isSemanticallyDuplicate(it, usedSentences) }

        return if (mapped != null) " $mapped" else ""
    }

    private fun formatEntityClause(entities: List<String>): String {
        val formatted = entities
            .map { token ->
                val clean = token.trim()
                when (clean.lowercase()) {
                    "it" -> "IT"
                    "cv" -> "CV"
                    "hr" -> "HR"
                    "ai" -> "AI"
                    "ui" -> "UI"
                    "ux" -> "UX"
                    "qa" -> "QA"
                    else -> clean
                }
            }
            .filter { it.length >= 2 }
            .distinct()
            .take(3)
        return if (formatted.isNotEmpty()) {
            " (xoay quanh ${formatted.joinToString(", ")})"
        } else ""
    }

    private fun focusLabelVi(focus: ReadingFocus): String = when (focus) {
        ReadingFocus.GENERAL -> "Tổng quan"
        ReadingFocus.LOVE -> "Tình cảm"
        ReadingFocus.CAREER -> "Sự nghiệp"
        ReadingFocus.FAMILY -> "Gia đình"
        ReadingFocus.PERSONAL_GROWTH -> "Cảm xúc & Phát triển"
    }

    private fun cleanPunctuation(text: String): String =
        text.replace(Regex("\\s+"), " ")
            .replace("..", ".")
            .replace(" .", ".")
            .replace(" ,", ",")
            .trim()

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
        val suffix = "Hãy thực hiện bước nhỏ này một cách thoải mái, không áp lực và lắng nghe cảm nhận của bản thân."
        val combined = (raw.trim().trimEnd('.') + ". " + suffix).split(Regex("\\s+")).filter { it.isNotBlank() }
        return if (combined.size <= 40) combined.joinToString(" ") else combined.take(38).joinToString(" ") + "."
    }

    companion object {
        const val INTERPRETER_VERSION = "enhanced-offline-2.3"

        private val SINGLE_CARD_REVERSED_NOTES = listOf(
            "Chiều Reversed mời bạn quay về quan sát nhịp bên trong và điều chỉnh nhẹ nhàng thay vì vội kết luận.",
            "Ở chiều Reversed, thông điệp nghiêng về sự rà soát chậm rãi và tháo gỡ điểm vướng mắc từ bên trong.",
            "Lá bài xuất hiện theo chiều Reversed nhấn mạnh nhu cầu tạm lùi một nhịp để kiểm chứng lại kỳ vọng của chính mình.",
            "Chiều Reversed nhắc bạn chú ý đến phần cảm xúc hoặc thói quen còn bị nén lại trước khi quyết định bước tiếp."
        )

        private val CONCEPT_CLUSTERS = mapOf(
            "NEW_BEGINNING_CLUSTER" to listOf("khởi đầu mới", "hành trình mới", "chương mới", "bước đầu tiên"),
            "PAUSE_REFLECT_CLUSTER" to listOf("tạm dừng", "khoảng lặng", "chậm lại", "lắng xuống"),
            "BOUNDARY_CLUSTER" to listOf("ranh giới rõ ràng", "ranh giới lành mạnh", "giữ ranh giới"),
            "RECOVERY_CLUSTER" to listOf("hồi phục nhịp nhàng", "khoảng nghỉ", "chăm sóc bản thân")
        )
    }
}
