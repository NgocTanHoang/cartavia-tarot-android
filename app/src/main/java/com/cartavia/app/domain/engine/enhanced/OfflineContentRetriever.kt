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
        val recentActions = packet.personalizationContext?.recentActionTexts.orEmpty().toSet()
        val focusName = packet.focus.name
        val candidates = packet.knowledgeBase.curatedActions
            .filter { it.reviewStatus.equals("APPROVED", ignoreCase = true) && it.textVi !in recentActions }
            .sortedWith(
                compareByDescending<CuratedActionSpec> { act ->
                    val focusHit = if (focusName in act.focus) 2 else 0
                    val conceptHits = act.concepts.count { it in concepts }
                    focusHit + conceptHits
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
        val recentPrompts = packet.personalizationContext?.recentPromptTexts.orEmpty().toSet()
        val focusName = packet.focus.name
        val candidates = packet.knowledgeBase.curatedPrompts
            .filter { it.reviewStatus.equals("APPROVED", ignoreCase = true) && it.textVi !in recentPrompts }
            .sortedWith(
                compareByDescending<CuratedPromptSpec> { prm ->
                    val focusHit = if (focusName in prm.focus) 2 else 0
                    val conceptHits = prm.concepts.count { it in concepts }
                    focusHit + conceptHits
                }.thenBy { it.id }
            )
        val chosen = candidates.firstOrNull()?.textVi
        return if (!chosen.isNullOrBlank()) chosen else fallbackPrompt
    }
}
