package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.domain.engine.ReadingContextPacket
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
        // For Daily Draw or broad General readings with no user question, prefer the drawn card's curated action
        if (packet.drawnCards.size == 1 &&
            packet.userQuestionVi.isBlank() &&
            packet.scenario == null &&
            packet.focus == com.cartavia.app.domain.engine.ReadingFocus.GENERAL
        ) {
            return fallbackAction
        }
        val recentActions = packet.personalizationContext?.recentActionTexts.orEmpty().toSet()
        val focusName = packet.focus.name
        val approved = packet.knowledgeBase.curatedActions
            .filter { it.reviewStatus.equals("APPROVED", ignoreCase = true) && it.textVi !in recentActions }
        val exactFocus = approved.filter { focusName in it.focus }
        val pool = if (exactFocus.isNotEmpty()) {
            exactFocus
        } else {
            approved.filter { "GENERAL" in it.focus || it.focus.isEmpty() }
        }
        val candidates = pool.sortedWith(
            compareByDescending<CuratedActionSpec> { act ->
                val conceptHits = act.concepts.count { it in concepts }
                val focusStrict = if (act.focus == listOf(focusName)) 1 else 0
                conceptHits * 2 + focusStrict
            }.thenBy { it.id }
        )
        val chosen = candidates.firstOrNull()?.textVi
        return if (!chosen.isNullOrBlank()) chosen else fallbackAction
    }

    fun retrieveBestPrompt(
        concepts: List<String>,
        packet: ReadingContextPacket,
        fallbackPrompt: String
    ): String {
        if (packet.drawnCards.size == 1 &&
            packet.userQuestionVi.isBlank() &&
            packet.scenario == null &&
            packet.focus == com.cartavia.app.domain.engine.ReadingFocus.GENERAL
        ) {
            return fallbackPrompt
        }
        val recentPrompts = packet.personalizationContext?.recentPromptTexts.orEmpty().toSet()
        val focusName = packet.focus.name
        val approved = packet.knowledgeBase.curatedPrompts
            .filter { it.reviewStatus.equals("APPROVED", ignoreCase = true) && it.textVi !in recentPrompts }
        val exactFocus = approved.filter { focusName in it.focus }
        val pool = if (exactFocus.isNotEmpty()) {
            exactFocus
        } else {
            approved.filter { "GENERAL" in it.focus || it.focus.isEmpty() }
        }
        val candidates = pool.sortedWith(
            compareByDescending<CuratedPromptSpec> { prm ->
                val conceptHits = prm.concepts.count { it in concepts }
                val focusStrict = if (prm.focus == listOf(focusName)) 1 else 0
                conceptHits * 2 + focusStrict
            }.thenBy { it.id }
        )
        val chosen = candidates.firstOrNull()?.textVi
        return if (!chosen.isNullOrBlank()) chosen else fallbackPrompt
    }
}
