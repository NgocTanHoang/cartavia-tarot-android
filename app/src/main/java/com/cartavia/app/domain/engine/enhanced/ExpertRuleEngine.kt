package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.domain.engine.ReadingContextPacket
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.NarrativeFragmentSpec
import com.cartavia.app.domain.model.SpreadPosition
import javax.inject.Inject
import javax.inject.Singleton

data class InterpretationCandidate(
    val fragment: NarrativeFragmentSpec,
    val score: Double
)

@Singleton
class ExpertRuleEngine @Inject constructor() {

    fun rankFragments(
        drawn: DrawnCard,
        position: SpreadPosition,
        cardConcepts: List<String>,
        packet: ReadingContextPacket,
        alreadyUsedFragmentIds: Set<String>
    ): List<InterpretationCandidate> {
        val orientationName = if (drawn.orientation == CardOrientation.REVERSED) "REVERSED" else "UPRIGHT"
        val focusName = packet.focus.name
        val intentName = packet.detectedIntent.name
        val scenarioId = packet.scenario?.id
        val posRole = normalizePositionRole(position.labelEn)
        val excludedActions = packet.personalizationContext?.recentActionTexts.orEmpty()

        return packet.knowledgeBase.narrativeFragments
            .asSequence()
            .filter { frag ->
                // Hard constraints BEFORE scoring
                frag.textVi.isNotBlank() &&
                    frag.reviewStatus.equals("APPROVED", ignoreCase = true) &&
                    frag.id !in alreadyUsedFragmentIds &&
                    frag.textVi !in excludedActions &&
                    (frag.applicableCards.isEmpty() || drawn.card.id in frag.applicableCards) &&
                    (frag.orientation == null || frag.orientation.equals(orientationName, ignoreCase = true)) &&
                    (frag.focus.isEmpty() || focusName in frag.focus) &&
                    (frag.position.isEmpty() || posRole in frag.position) &&
                    (frag.scenario.isEmpty() || (scenarioId != null && scenarioId in frag.scenario))
            }
            .map { frag ->
                val score = computeNormalizedScore(
                    frag = frag,
                    drawn = drawn,
                    cardConcepts = cardConcepts,
                    focusName = focusName,
                    intentName = intentName,
                    scenarioId = scenarioId,
                    posRole = posRole,
                    packet = packet
                )
                InterpretationCandidate(frag, score)
            }
            .sortedWith(
                compareByDescending<InterpretationCandidate> { it.score }
                    .thenBy { it.fragment.id } // Deterministic tie-breaking
            )
            .toList()
    }

    private fun computeNormalizedScore(
        frag: NarrativeFragmentSpec,
        drawn: DrawnCard,
        cardConcepts: List<String>,
        focusName: String,
        intentName: String,
        scenarioId: String?,
        posRole: String,
        packet: ReadingContextPacket
    ): Double {
        val signals = mutableListOf<Pair<Double, Double>>() // (weight, value)

        val conceptOverlap = if (frag.concepts.isEmpty() || cardConcepts.isEmpty()) 0.3 else {
            frag.concepts.count { it in cardConcepts }.toDouble() / frag.concepts.size.coerceAtLeast(1)
        }
        val cardSignal = if (drawn.card.id in frag.applicableCards) 1.0 else conceptOverlap
        signals += 0.25 to cardSignal

        val questionSignal = when {
            scenarioId != null && scenarioId in frag.scenario -> 1.0
            intentName in frag.intent -> 0.85
            focusName in frag.focus -> 0.6
            else -> 0.3
        }
        signals += 0.20 to questionSignal

        val posSignal = if (posRole in frag.position) 1.0 else 0.4
        signals += 0.15 to posSignal

        val relSignal = if (packet.cardRelationships.isNotEmpty() &&
            frag.concepts.any { it in packet.relevantConcepts }
        ) 0.9 else 0.4
        signals += 0.15 to relSignal

        val emotionSignal = if (packet.detectedEmotions.isNotEmpty() || packet.emotionalProbe != null) {
            if (frag.tone == packet.narrativeTone) 1.0 else 0.45
        } else null
        if (emotionSignal != null) signals += 0.10 to emotionSignal

        val trajectorySignal = if (frag.tone == packet.narrativeTone) 0.85 else 0.5
        signals += 0.10 to trajectorySignal

        val historySignal = packet.personalizationContext?.let { ctx ->
            if (ctx.recentPromptTexts.any { frag.textVi.contains(it) }) 0.1 else 0.8
        }
        if (historySignal != null) signals += 0.05 to historySignal

        val totalWeight = signals.sumOf { it.first }.coerceAtLeast(1e-6)
        return signals.sumOf { it.first * it.second } / totalWeight
    }

    private fun normalizePositionRole(labelEn: String): String = when {
        labelEn.contains("Past", ignoreCase = true) || labelEn.contains("Foundation", ignoreCase = true) -> "PAST"
        labelEn.contains("Future", ignoreCase = true) || labelEn.contains("Awareness", ignoreCase = true) -> "FUTURE"
        labelEn.contains("Challenge", ignoreCase = true) || labelEn.contains("Influencing", ignoreCase = true) -> "CHALLENGE"
        labelEn.contains("Advice", ignoreCase = true) || labelEn.contains("Approach", ignoreCase = true) -> "ADVICE"
        else -> "PRESENT"
    }
}
