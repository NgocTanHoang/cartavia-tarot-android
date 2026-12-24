package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardRelationshipEdgeSpec
import com.cartavia.app.domain.model.CardRelationshipType
import com.cartavia.app.domain.model.ConceptNodeSpec
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import javax.inject.Inject
import javax.inject.Singleton

data class KnowledgeGraphValidationResult(
    val isValid: Boolean,
    val coveredCardCount: Int,
    val unknownCardReferences: List<String>
)

@Singleton
class TarotKnowledgeGraph @Inject constructor() {

    fun validate(
        deck: List<TarotCard>,
        knowledgeBase: TarotKnowledgeBase
    ): KnowledgeGraphValidationResult {
        val knownIds = deck.map { it.id }.toSet()
        val unknownRefs = mutableListOf<String>()
        knowledgeBase.cardConceptMappings.forEach { mapping ->
            if (mapping.cardId !in knownIds) unknownRefs += mapping.cardId
        }
        knowledgeBase.cardRelationships.forEach { edge ->
            if (edge.sourceId !in knownIds) unknownRefs += edge.sourceId
            if (edge.targetId !in knownIds) unknownRefs += edge.targetId
        }
        val coveredIds = knowledgeBase.cardConceptMappings.map { it.cardId }.toSet()
        return KnowledgeGraphValidationResult(
            isValid = unknownRefs.isEmpty() && knownIds.all { it in coveredIds },
            coveredCardCount = knownIds.count { it in coveredIds },
            unknownCardReferences = unknownRefs.distinct()
        )
    }

    fun resolveConceptsForCard(
        drawn: DrawnCard,
        knowledgeBase: TarotKnowledgeBase
    ): List<String> {
        val mapping = knowledgeBase.cardConceptMappings.firstOrNull { it.cardId == drawn.card.id }
        val direct = if (mapping != null) {
            if (drawn.orientation == CardOrientation.REVERSED) mapping.reversedConcepts
            else mapping.uprightConcepts
        } else {
            emptyList()
        }
        if (direct.isNotEmpty()) return direct

        // Fallback derivation from card suit & orientation
        return if (drawn.orientation == CardOrientation.REVERSED) {
            listOf("INTROSPECTION", "PATIENCE", "ACCEPTANCE")
        } else {
            listOf("CLARITY", "EXPLORATION", "BALANCE")
        }
    }

    fun findRelatedConcepts(
        concepts: List<String>,
        knowledgeBase: TarotKnowledgeBase
    ): List<String> {
        val byId: Map<String, ConceptNodeSpec> = knowledgeBase.concepts.associateBy { it.id }
        return concepts.flatMap { c -> byId[c]?.related.orEmpty() }
            .filter { it !in concepts }
            .distinct()
    }

    fun resolveRelationshipsBetweenDrawnCards(
        drawnCards: List<DrawnCard>,
        knowledgeBase: TarotKnowledgeBase
    ): List<CardRelationshipEdgeSpec> {
        val drawnIds = drawnCards.map { it.card.id }.toSet()
        val explicit = knowledgeBase.cardRelationships.filter {
            it.sourceId in drawnIds && it.targetId in drawnIds
        }
        if (explicit.isNotEmpty() || drawnCards.size < 2) return explicit

        // Synthesize deterministic concept-level relationship when no explicit pair rule matches
        val first = drawnCards.first()
        val last = drawnCards.last()
        val c1 = resolveConceptsForCard(first, knowledgeBase).toSet()
        val c2 = resolveConceptsForCard(last, knowledgeBase).toSet()
        val shared = c1.intersect(c2)
        return if (shared.isNotEmpty()) {
            listOf(
                CardRelationshipEdgeSpec(
                    sourceId = first.card.id,
                    targetId = last.card.id,
                    type = CardRelationshipType.SHARED_THEME,
                    synthesisVi = "${first.card.nameEn} và ${last.card.nameEn} cùng xoay quanh trục chiêm nghiệm chung."
                )
            )
        } else {
            emptyList()
        }
    }
}
