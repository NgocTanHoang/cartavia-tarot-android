package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.domain.engine.ReadingContextPacket
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.CuratedActionSpec
import com.cartavia.app.domain.model.CuratedPromptSpec
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadPosition
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineContentRetriever @Inject constructor(
    private val expertRuleEngine: ExpertRuleEngine
) {

    fun retrieveBestFragment(
        drawn: DrawnCard,
        position: SpreadPosition,
        cardConcepts: List<String>,
        packet: ReadingContextPacket,
        usedFragmentIds: Set<String>
    ): String? {
        val ranked = expertRuleEngine.rankFragments(
            drawn = drawn,
            position = position,
            cardConcepts = cardConcepts,
            packet = packet,
            alreadyUsedFragmentIds = usedFragmentIds
        )
        if (ranked.isEmpty()) return null
        val topBand = ranked.take(2)
        val idx = ((kotlin.math.abs(packet.sessionSeed) + position.index) % topBand.size).toInt()
        return topBand[idx].fragment.textVi
    }

    fun retrieveBestAction(
        concepts: List<String>,
        packet: ReadingContextPacket,
        fallbackAction: String
    ): String {
        if (packet.drawnCards.size == 1 &&
            packet.userQuestionVi.isBlank() &&
            packet.scenario == null &&
            packet.focus == ReadingFocus.GENERAL
        ) {
            return fallbackAction
        }
        val recentActions = packet.personalizationContext?.recentActionTexts.orEmpty().toSet()
        val focusName = packet.focus.name
        val scenarioId = packet.scenario?.id
        val intentName = packet.nlpAnalysis.primaryIntent.name
        val drawnCardIds = packet.drawnCards.map { it.card.id }.toSet()

        val eligible = packet.knowledgeBase.curatedActions
            .filter {
                it.reviewStatus.equals("APPROVED", ignoreCase = true) &&
                    it.textVi !in recentActions &&
                    isSafeEditorialText(it.textVi)
            }

        val focusPool = filterByFocus(eligible, focusName) { it.focus }
        val scored = focusPool.map { act ->
            val score = scoreCandidate(
                focusList = act.focus,
                scenarios = act.scenarios,
                intents = act.intents,
                applicableCards = act.applicableCards,
                itemConcepts = act.concepts,
                focusName = focusName,
                scenarioId = scenarioId,
                intentName = intentName,
                drawnCardIds = drawnCardIds,
                concepts = concepts
            )
            act to score
        }.filter { it.second >= 2 }
            .sortedWith(compareByDescending<Pair<CuratedActionSpec, Int>> { it.second }.thenBy { it.first.id })

        if (scored.isEmpty()) return fallbackAction
        val topScore = scored.first().second
        val topBand = scored.takeWhile { it.second >= topScore - 1 }.take(3)
        val idx = (kotlin.math.abs(packet.sessionSeed) % topBand.size).toInt()
        return topBand[idx].first.textVi.ifBlank { fallbackAction }
    }

    fun retrieveBestPrompt(
        concepts: List<String>,
        packet: ReadingContextPacket,
        fallbackPrompt: String
    ): String {
        if (packet.drawnCards.size == 1 &&
            packet.userQuestionVi.isBlank() &&
            packet.scenario == null &&
            packet.focus == ReadingFocus.GENERAL
        ) {
            return fallbackPrompt
        }
        val recentPrompts = packet.personalizationContext?.recentPromptTexts.orEmpty().toSet()
        val focusName = packet.focus.name
        val scenarioId = packet.scenario?.id
        val intentName = packet.nlpAnalysis.primaryIntent.name
        val drawnCardIds = packet.drawnCards.map { it.card.id }.toSet()

        val eligible = packet.knowledgeBase.curatedPrompts
            .filter {
                it.reviewStatus.equals("APPROVED", ignoreCase = true) &&
                    it.textVi !in recentPrompts &&
                    isSafeEditorialText(it.textVi)
            }

        val focusPool = filterByFocus(eligible, focusName) { it.focus }
        val scored = focusPool.map { prm ->
            val score = scoreCandidate(
                focusList = prm.focus,
                scenarios = prm.scenarios,
                intents = prm.intents,
                applicableCards = prm.applicableCards,
                itemConcepts = prm.concepts,
                focusName = focusName,
                scenarioId = scenarioId,
                intentName = intentName,
                drawnCardIds = drawnCardIds,
                concepts = concepts
            )
            prm to score
        }.filter { it.second >= 2 }
            .sortedWith(compareByDescending<Pair<CuratedPromptSpec, Int>> { it.second }.thenBy { it.first.id })

        if (scored.isEmpty()) return fallbackPrompt
        val topScore = scored.first().second
        val topBand = scored.takeWhile { it.second >= topScore - 1 }.take(3)
        val idx = (kotlin.math.abs(packet.sessionSeed) % topBand.size).toInt()
        return topBand[idx].first.textVi.ifBlank { fallbackPrompt }
    }

    private fun <T> filterByFocus(
        items: List<T>,
        focusName: String,
        focusSelector: (T) -> List<String>
    ): List<T> {
        val exact = items.filter { focusName in focusSelector(it) }
        if (exact.isNotEmpty()) return exact
        return items.filter { "GENERAL" in focusSelector(it) || focusSelector(it).isEmpty() }
    }

    private fun scoreCandidate(
        focusList: List<String>,
        scenarios: List<String>,
        intents: List<String>,
        applicableCards: List<String>,
        itemConcepts: List<String>,
        focusName: String,
        scenarioId: String?,
        intentName: String,
        drawnCardIds: Set<String>,
        concepts: List<String>
    ): Int {
        var score = 0
        if (focusName in focusList) score += 3
        if (focusList == listOf(focusName)) score += 2
        if (scenarioId != null) {
            if (scenarioId in scenarios) {
                score += 10
            } else if (scenarios.isNotEmpty()) {
                score -= 12
            }
        } else if (scenarios.isNotEmpty()) {
            score -= 1
        }
        if (intentName in intents) score += 4
        val cardHits = applicableCards.count { it in drawnCardIds }
        score += cardHits * 4
        val conceptHits = itemConcepts.count { it in concepts }
        score += conceptHits * 2
        return score
    }

    private fun isSafeEditorialText(text: String): Boolean {
        if (text.isBlank()) return false
        return !text.contains("{") && !INTERNAL_TOKEN_REGEX.containsMatchIn(text)
    }

    companion object {
        private val INTERNAL_TOKEN_REGEX = Regex("\\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\\b")
    }
}
