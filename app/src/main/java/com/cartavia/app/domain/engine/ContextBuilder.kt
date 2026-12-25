package com.cartavia.app.domain.engine

import com.cartavia.app.domain.model.ArchetypalPairing
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardRelationshipEdgeSpec
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.EnergyTrajectory
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.nlp.DetectedEmotion
import com.cartavia.app.domain.nlp.QuestionIntent
import com.cartavia.app.domain.nlp.QuestionType
import com.cartavia.app.domain.nlp.VietnameseNlpAnalysis
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import javax.inject.Inject
import javax.inject.Singleton

enum class ContradictorySignal {
    SHIFTING_POLARITY,
    QUESTION_NEGATION_WITH_BRIGHT_CARDS
}

data class PersonalizationContext(
    val recentTopics: List<String> = emptyList(),
    val recurringCardIds: List<String> = emptyList(),
    val recentPromptTexts: List<String> = emptyList(),
    val recentActionTexts: List<String> = emptyList(),
    val recentEmotions: List<String> = emptyList(),
    val recentReadingCount7Days: Int = 0
)

data class ReadingContextPacket(
    val spread: SpreadDefinition,
    val drawnCards: List<DrawnCard>,
    val focus: ReadingFocus,
    val scenario: ScenarioDefinition? = null,
    val emotionalProbe: EmotionalProbeOption? = null,
    val userQuestionVi: String = "",
    val knowledgeBase: TarotKnowledgeBase = TarotKnowledgeBase(),
    val valenceTrajectory: EnergyTrajectory,
    val averageValence: Float,
    val valenceDelta: Float,
    val uprightCount: Int,
    val reversedCount: Int,
    val dominantElement: String? = null,
    val missingEarthInMultiCard: Boolean = false,
    val matchedPairings: List<ArchetypalPairing> = emptyList(),
    val nlpAnalysis: VietnameseNlpAnalysis = VietnameseNlpAnalysis.empty(),
    val detectedIntent: QuestionIntent = QuestionIntent.UNKNOWN,
    val secondaryIntents: List<QuestionIntent> = emptyList(),
    val intentConfidence: Float = 0f,
    val detectedEmotions: List<DetectedEmotion> = emptyList(),
    val extractedEntities: List<String> = emptyList(),
    val questionType: QuestionType = QuestionType.BROAD_GENERAL,
    val relevantConcepts: List<String> = emptyList(),
    val cardRelationships: List<CardRelationshipEdgeSpec> = emptyList(),
    val internalSignals: List<ContradictorySignal> = emptyList(),
    @Deprecated("Internal signals must never be surfaced as raw strings; use internalSignals")
    val contradictorySignals: List<String> = emptyList(),
    val narrativeTone: String = "CALM_GROUNDED",
    val personalizationContext: PersonalizationContext? = null,
    val sessionSeed: Long = 0L
)

@Singleton
class ContextBuilder @Inject constructor(
    private val nlpAnalyzer: VietnameseNlpAnalyzer
) {
    constructor() : this(VietnameseNlpAnalyzer())

    fun build(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL,
        scenario: ScenarioDefinition? = null,
        emotionalProbe: EmotionalProbeOption? = null,
        userQuestionVi: String = "",
        knowledgeBase: TarotKnowledgeBase = TarotKnowledgeBase(),
        personalizationContext: PersonalizationContext? = null,
        sessionSeed: Long = computeStableSeed(spread, drawnCards, focus, userQuestionVi)
    ): ReadingContextPacket {
        val nlp = nlpAnalyzer.analyze(userQuestionVi, knowledgeBase.nlpLexicon)
        // Explicit user selection always overrides uncertain automatic NLP inference
        val effectiveFocus = if (focus == ReadingFocus.GENERAL && nlp.detectedDomain != null) {
            nlp.detectedDomain
        } else {
            focus
        }
        val effectiveScenario = scenario ?: nlp.inferredScenarioId?.let { hintedId ->
            knowledgeBase.scenarios.firstOrNull { it.id == hintedId }
        }

        val valences = drawnCards.map { it.activeValence() }
        val averageValence = if (valences.isNotEmpty()) valences.average().toFloat() else 0f
        val valenceDelta = if (valences.size >= 2) valences.last() - valences.first() else 0f

        val uprightCount = drawnCards.count { it.orientation == CardOrientation.UPRIGHT }
        val reversedCount = drawnCards.size - uprightCount

        val trajectory = computeTrajectory(valences, averageValence, valenceDelta)

        val elementCounts = drawnCards
            .map { it.card.element.uppercase() }
            .groupingBy { it }
            .eachCount()
        val dominantElement = elementCounts.maxByOrNull { it.value }?.takeIf { it.value >= 2 }?.key
        val missingEarth = drawnCards.size >= 3 && (elementCounts["EARTH"] ?: 0) == 0

        val drawnIds = drawnCards.map { it.card.id }.toSet()
        val matchedPairings = knowledgeBase.combinations.archetypalPairings.filter { pairing ->
            pairing.cardIds.isNotEmpty() && pairing.cardIds.all { it in drawnIds }
        }

        val cardRelMatches = knowledgeBase.cardRelationships.filter { edge ->
            edge.sourceId in drawnIds && edge.targetId in drawnIds
        }

        val mappingById = knowledgeBase.cardConceptMappings.associateBy { it.cardId }
        val relevantConcepts = drawnCards.flatMap { drawn ->
            val mapping = mappingById[drawn.card.id]
            if (mapping != null) {
                if (drawn.orientation == CardOrientation.REVERSED) mapping.reversedConcepts
                else mapping.uprightConcepts
            } else {
                emptyList()
            }
        }.distinct()

        val signals = buildList {
            if (drawnCards.size >= 2 && uprightCount > 0 && reversedCount > 0 && kotlin.math.abs(valenceDelta) >= 0.7f) {
                add(ContradictorySignal.SHIFTING_POLARITY)
            }
            if (nlp.hasNegation && averageValence >= 0.4f) {
                add(ContradictorySignal.QUESTION_NEGATION_WITH_BRIGHT_CARDS)
            }
        }

        val narrativeTone = when {
            DetectedEmotion.GRIEF in nlp.detectedEmotions || DetectedEmotion.FATIGUE in nlp.detectedEmotions ->
                "GENTLE_SUPPORTIVE"
            DetectedEmotion.UNCERTAINTY in nlp.detectedEmotions || DetectedEmotion.ANXIETY in nlp.detectedEmotions ->
                "CALM_GROUNDED"
            trajectory == EnergyTrajectory.SUSTAINED_MOMENTUM ->
                "WARM_ENCOURAGING"
            else -> "CLEAR_EDITORIAL"
        }

        return ReadingContextPacket(
            spread = spread,
            drawnCards = drawnCards,
            focus = effectiveFocus,
            scenario = effectiveScenario,
            emotionalProbe = emotionalProbe,
            userQuestionVi = userQuestionVi.trim(),
            knowledgeBase = knowledgeBase,
            valenceTrajectory = trajectory,
            averageValence = averageValence,
            valenceDelta = valenceDelta,
            uprightCount = uprightCount,
            reversedCount = reversedCount,
            dominantElement = dominantElement,
            missingEarthInMultiCard = missingEarth,
            matchedPairings = matchedPairings,
            nlpAnalysis = nlp,
            detectedIntent = nlp.primaryIntent,
            secondaryIntents = nlp.secondaryIntents,
            intentConfidence = nlp.intentConfidence,
            detectedEmotions = nlp.detectedEmotions,
            extractedEntities = nlp.extractedEntities,
            questionType = nlp.questionType,
            relevantConcepts = relevantConcepts,
            cardRelationships = cardRelMatches,
            internalSignals = signals,
            contradictorySignals = emptyList(),
            narrativeTone = narrativeTone,
            personalizationContext = personalizationContext,
            sessionSeed = sessionSeed
        )
    }

    private fun computeStableSeed(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        question: String
    ): Long {
        var h = 1125899906842597L
        h = 31L * h + spread.type.name.hashCode()
        h = 31L * h + focus.name.hashCode()
        h = 31L * h + question.trim().hashCode()
        drawnCards.forEach { d ->
            h = 31L * h + d.card.id.hashCode()
            h = 31L * h + d.orientation.name.hashCode()
        }
        return h
    }

    private fun computeTrajectory(
        valences: List<Float>,
        averageValence: Float,
        valenceDelta: Float
    ): EnergyTrajectory {
        if (valences.isEmpty()) return EnergyTrajectory.BALANCED_EQUILIBRIUM
        if (valences.size == 1) {
            return when {
                averageValence >= 0.5f -> EnergyTrajectory.SUSTAINED_MOMENTUM
                averageValence < 0f -> EnergyTrajectory.INTERNAL_CONTEMPLATION
                else -> EnergyTrajectory.BALANCED_EQUILIBRIUM
            }
        }
        val first = valences.first()
        val last = valences.last()
        return when {
            first < 0f && last >= 0.5f -> EnergyTrajectory.ASCENDING_RECOVERY
            valenceDelta >= 0.4f -> EnergyTrajectory.ASCENDING_RECOVERY
            averageValence >= 0.5f && valenceDelta > -0.3f -> EnergyTrajectory.SUSTAINED_MOMENTUM
            valenceDelta <= -0.4f -> EnergyTrajectory.DESCENDING_CAUTION
            averageValence < 0f -> EnergyTrajectory.INTERNAL_CONTEMPLATION
            else -> EnergyTrajectory.BALANCED_EQUILIBRIUM
        }
    }
}
