package com.cartavia.app.domain.model

import com.cartavia.app.domain.nlp.VietnameseNlpLexicon

enum class ScenarioCategory {
    LOVE,
    CAREER,
    FAMILY,
    PERSONAL_GROWTH
}

data class SpreadSlotSpec(
    val index: Int,
    val slotRole: String,
    val labelEn: String,
    val labelVi: String,
    val psychologicalRoleVi: String
)

data class SpreadKnowledgeSpec(
    val id: String,
    val titleEn: String,
    val subtitleVi: String,
    val cardCount: Int,
    val slots: List<SpreadSlotSpec>
)

data class ScenarioDefinition(
    val id: String,
    val category: ScenarioCategory,
    val labelVi: String,
    val framingVi: String
)

data class ElementalRule(
    val condition: String,
    val elements: List<String>,
    val synthesisVi: String
)

data class ValenceTrajectoryRule(
    val trajectory: String,
    val minDelta: Float? = null,
    val maxDelta: Float? = null,
    val minAverage: Float? = null,
    val maxAverage: Float? = null,
    val framingVi: String
)

data class OrientationRatioRule(
    val id: String,
    val minUprightRatio: Float,
    val framingVi: String
)

data class ArchetypalPairing(
    val cardIds: List<String>,
    val pairTitle: String,
    val synthesisVi: String
)

data class CombinationsKnowledge(
    val elementalRules: List<ElementalRule> = emptyList(),
    val valenceTrajectoryRules: List<ValenceTrajectoryRule> = emptyList(),
    val orientationRatioRules: List<OrientationRatioRule> = emptyList(),
    val archetypalPairings: List<ArchetypalPairing> = emptyList()
)

data class NarrativeSectionTemplate(
    val key: String,
    val titleVi: String,
    val purposeVi: String,
    val openingVariantsVi: List<String>
)

data class ConceptNodeSpec(
    val id: String,
    val labelVi: String,
    val related: List<String> = emptyList()
)

data class CardConceptMappingSpec(
    val cardId: String,
    val uprightConcepts: List<String> = emptyList(),
    val reversedConcepts: List<String> = emptyList(),
    val element: String = ""
)

enum class CardRelationshipType {
    COMPLEMENTARY,
    CONTRASTING,
    REINFORCING,
    TRANSITION,
    RESOLUTION,
    TENSION,
    SHARED_THEME
}

data class CardRelationshipEdgeSpec(
    val sourceId: String,
    val targetId: String,
    val type: CardRelationshipType,
    val synthesisVi: String
)

data class NarrativeFragmentSpec(
    val id: String,
    val applicableCards: List<String> = emptyList(),
    val orientation: String? = null,
    val concepts: List<String> = emptyList(),
    val focus: List<String> = emptyList(),
    val intent: List<String> = emptyList(),
    val scenario: List<String> = emptyList(),
    val position: List<String> = emptyList(),
    val tone: String = "CALM_GROUNDED",
    val textVi: String,
    val version: String = "1.0.0",
    val reviewStatus: String = "APPROVED"
)

data class TransitionsKnowledgeSpec(
    val slotConnectorsVi: List<String> = emptyList(),
    val contrastConnectorsVi: List<String> = emptyList(),
    val reinforceConnectorsVi: List<String> = emptyList(),
    val synthesisOpeningsVi: List<String> = emptyList()
)

data class CuratedPromptSpec(
    val id: String,
    val concepts: List<String> = emptyList(),
    val focus: List<String> = emptyList(),
    val scenarios: List<String> = emptyList(),
    val intents: List<String> = emptyList(),
    val applicableCards: List<String> = emptyList(),
    val textVi: String,
    val version: String = "1.0.0",
    val reviewStatus: String = "APPROVED"
)

data class CuratedActionSpec(
    val id: String,
    val concepts: List<String> = emptyList(),
    val focus: List<String> = emptyList(),
    val scenarios: List<String> = emptyList(),
    val intents: List<String> = emptyList(),
    val applicableCards: List<String> = emptyList(),
    val textVi: String,
    val version: String = "1.0.0",
    val reviewStatus: String = "APPROVED"
)

data class TarotKnowledgeBase(
    val spreads: List<SpreadKnowledgeSpec> = emptyList(),
    val scenarios: List<ScenarioDefinition> = emptyList(),
    val combinations: CombinationsKnowledge = CombinationsKnowledge(),
    val templates: List<NarrativeSectionTemplate> = emptyList(),
    val concepts: List<ConceptNodeSpec> = emptyList(),
    val cardConceptMappings: List<CardConceptMappingSpec> = emptyList(),
    val cardRelationships: List<CardRelationshipEdgeSpec> = emptyList(),
    val narrativeFragments: List<NarrativeFragmentSpec> = emptyList(),
    val transitions: TransitionsKnowledgeSpec = TransitionsKnowledgeSpec(),
    val curatedPrompts: List<CuratedPromptSpec> = emptyList(),
    val curatedActions: List<CuratedActionSpec> = emptyList(),
    val nlpLexicon: VietnameseNlpLexicon = VietnameseNlpLexicon(),
    val knowledgeBaseVersion: String = "2.3.0"
)
