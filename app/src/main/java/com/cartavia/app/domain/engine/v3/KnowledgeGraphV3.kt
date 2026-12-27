package com.cartavia.app.domain.engine.v3

import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.v3.CardRelationshipTypeV3
import com.cartavia.app.domain.model.v3.CardRelationshipV3
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import javax.inject.Inject
import javax.inject.Singleton

/** Debug-only trace object — NEVER surface internal ruleIds or codes directly to users. */
data class RelationshipSelectionTrace(
    val relationshipId: String,
    val sourceCardId: String,
    val targetCardId: String,
    val relationshipType: CardRelationshipTypeV3,
    val selectedConcepts: List<String>,
    val excludedConcepts: List<String>,
    val appliedConstraints: List<String>,
    val selectionReason: String,
    val priority: Int
)

data class KnowledgeGraphV3Result(
    val selectedRelationships: List<CardRelationshipV3>,
    val reinforcedConcepts: List<String>,
    val contradictoryConcepts: List<Pair<String, String>>,
    val debugTraces: List<RelationshipSelectionTrace>
)

@Singleton
class KnowledgeGraphV3 @Inject constructor() {

    fun resolve(
        drawnCards: List<DrawnCard>,
        spreadType: SpreadType,
        focus: ReadingFocus,
        scenarioId: String?,
        kb: KnowledgeBaseV3
    ): KnowledgeGraphV3Result {
        if (drawnCards.isEmpty()) {
            return KnowledgeGraphV3Result(emptyList(), emptyList(), emptyList(), emptyList())
        }

        val cardOriMap = drawnCards.associate {
            it.card.id to if (it.orientation == CardOrientation.REVERSED) "REVERSED" else "UPRIGHT"
        }
        val drawnIds = cardOriMap.keys
        val conceptCounts = mutableMapOf<String, Int>()
        val allConceptsByCard = mutableMapOf<String, List<String>>()

        drawnCards.forEach { drawn ->
            val ori = cardOriMap[drawn.card.id] ?: "UPRIGHT"
            val sem = kb.semanticsFor(drawn.card.id, ori)
            val concepts = (sem?.coreConcepts.orEmpty() + sem?.supportingConcepts.orEmpty()).distinct()
            allConceptsByCard[drawn.card.id] = concepts
            sem?.coreConcepts?.forEach { c ->
                conceptCounts[c] = (conceptCounts[c] ?: 0) + 1
            }
        }

        val reinforced = conceptCounts.filterValues { it >= 2 }.keys.sorted()

        // Detect explicit concept contradictions across drawn cards
        val conceptLookup = kb.concepts.associateBy { it.id }
        val presentConcepts = conceptCounts.keys.sorted()
        val contradictions = mutableListOf<Pair<String, String>>()
        for (i in presentConcepts.indices) {
            for (j in i + 1 until presentConcepts.size) {
                val a = presentConcepts[i]
                val b = presentConcepts[j]
                if (b in conceptLookup[a]?.contradicts.orEmpty() ||
                    a in conceptLookup[b]?.contradicts.orEmpty()
                ) {
                    contradictions += a to b
                }
            }
        }

        // Filter & rank directional explicit relationships deterministically
        val spreadName = spreadType.name
        val focusName = focus.name
        val traces = mutableListOf<RelationshipSelectionTrace>()
        val matched = kb.relationships.filter { rel ->
            if (rel.sourceCardId !in drawnIds || rel.targetCardId !in drawnIds) return@filter false
            if (rel.sourceCardId == rel.targetCardId) return@filter false

            val actualSrcOri = cardOriMap[rel.sourceCardId] ?: "UPRIGHT"
            val actualTgtOri = cardOriMap[rel.targetCardId] ?: "UPRIGHT"
            val oriMatch = (rel.sourceOrientation == "ANY" || rel.sourceOrientation.equals(actualSrcOri, true)) &&
                (rel.targetOrientation == "ANY" || rel.targetOrientation.equals(actualTgtOri, true))
            if (!oriMatch) return@filter false

            val spreadMatch = rel.applicableSpreads.isEmpty() || spreadName in rel.applicableSpreads
            val focusMatch = rel.applicableFocus.isEmpty() || focusName in rel.applicableFocus
            val excludedByScenario = scenarioId != null && scenarioId in rel.exclusions
            spreadMatch && focusMatch && !excludedByScenario
        }.sortedWith(
            compareByDescending<CardRelationshipV3> { it.priority }
                .thenBy { it.relationshipId }
        )

        // Prevent circular duplicate pairings (keep highest-priority rule per unordered pair)
        val seenPairs = mutableSetOf<Set<String>>()
        val deduped = mutableListOf<CardRelationshipV3>()
        for (rel in matched) {
            val pairKey = setOf(rel.sourceCardId, rel.targetCardId)
            if (pairKey in seenPairs) continue
            seenPairs += pairKey
            deduped += rel
            val srcConcepts = allConceptsByCard[rel.sourceCardId].orEmpty()
            val tgtConcepts = allConceptsByCard[rel.targetCardId].orEmpty()
            val excludedConcepts = contradictions
                .flatMap { listOf(it.first, it.second) }
                .filter { it !in rel.supportingConcepts }
                .distinct()
            traces += RelationshipSelectionTrace(
                relationshipId = rel.relationshipId,
                sourceCardId = rel.sourceCardId,
                targetCardId = rel.targetCardId,
                relationshipType = rel.relationshipType,
                selectedConcepts = (rel.supportingConcepts + (srcConcepts.intersect(tgtConcepts.toSet()))).distinct(),
                excludedConcepts = excludedConcepts,
                appliedConstraints = listOf(
                    "spread=$spreadName",
                    "focus=$focusName",
                    "srcOri=${cardOriMap[rel.sourceCardId]}",
                    "tgtOri=${cardOriMap[rel.targetCardId]}"
                ),
                selectionReason = "Explicit directional rule matched (priority=${rel.priority})",
                priority = rel.priority
            )
        }

        return KnowledgeGraphV3Result(
            selectedRelationships = deduped,
            reinforcedConcepts = reinforced,
            contradictoryConcepts = contradictions,
            debugTraces = traces
        )
    }
}
