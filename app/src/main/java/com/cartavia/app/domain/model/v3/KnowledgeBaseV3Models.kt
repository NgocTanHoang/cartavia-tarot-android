package com.cartavia.app.domain.model.v3

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * CARTAVIA Knowledge Base V3.0 — Six normalized logical models.
 * Preserves canonical English card names (`nameEn`), card IDs, and artwork IDs
 * while cleanly separating identity, orientation semantics, symbolism,
 * contextual meanings, directional relationships, and narrative evidence.
 */

@Serializable
data class KnowledgeBaseV3Manifest(
    @SerialName("schema_version") val schemaVersion: String = "3.0.0",
    @SerialName("knowledge_base_version") val knowledgeBaseVersion: String = "3.0.0",
    @SerialName("deck_id") val deckId: String = "cartavia_renaissance_editorial_v1",
    @SerialName("language") val language: String = "vi",
    @SerialName("card_count") val cardCount: Int = 78,
    @SerialName("semantics_count") val semanticsCount: Int = 156,
    @SerialName("contextual_meanings_count") val contextualMeaningsCount: Int = 780,
    @SerialName("symbolism_count") val symbolismCount: Int = 0,
    @SerialName("concepts_count") val conceptsCount: Int = 0,
    @SerialName("relationships_count") val relationshipsCount: Int = 0,
    @SerialName("files") val files: Map<String, String> = emptyMap(),
    @SerialName("hashes_sha256") val hashesSha256: Map<String, String> = emptyMap(),
    @SerialName("review_status") val reviewStatus: String = "PILOT_IN_PROGRESS",
    @SerialName("pilot_only") val pilotOnly: Boolean = false
)

/** MODEL 1 — Immutable Tarot card identity and artwork linkage. */
@Serializable
data class TarotCardIdentity(
    @SerialName("card_id") val cardId: String,
    @SerialName("name_en") val nameEn: String,
    @SerialName("arcana") val arcana: String,
    @SerialName("suit") val suit: String,
    @SerialName("rank") val rank: Int,
    @SerialName("element") val element: String,
    @SerialName("artwork_id") val artworkId: String,
    @SerialName("symbolism_ids") val symbolismIds: List<String> = emptyList()
)

/** MODEL 2 — Orientation-specific core semantics with explicit boundaries. */
@Serializable
data class CardSemantics(
    @SerialName("card_id") val cardId: String,
    @SerialName("orientation") val orientation: String, // "UPRIGHT" or "REVERSED"
    @SerialName("core_meaning") val coreMeaning: String,
    @SerialName("core_concepts") val coreConcepts: List<String>,
    @SerialName("supporting_concepts") val supportingConcepts: List<String> = emptyList(),
    @SerialName("semantic_tags") val semanticTags: List<String> = emptyList(),
    @SerialName("emotional_valence") val emotionalValence: Float,
    @SerialName("interpretation_boundaries") val interpretationBoundaries: List<String> = emptyList(),
    @SerialName("forbidden_inferences") val forbiddenInferences: List<String> = emptyList(),
    @SerialName("reversed_nuance_type") val reversedNuanceType: String? = null
)

/** MODEL 3 — Symbolism distinguishing visible CARTAVIA artwork from traditional reference. */
@Serializable
data class CardSymbolism(
    @SerialName("symbol_id") val symbolId: String,
    @SerialName("card_id") val cardId: String,
    @SerialName("visual_description") val visualDescription: String,
    @SerialName("symbolic_meaning") val symbolicMeaning: String,
    @SerialName("applicable_concepts") val applicableConcepts: List<String> = emptyList(),
    @SerialName("source_reference") val sourceReference: String,
    @SerialName("artwork_version") val artworkVersion: String
)

/** MODEL 4 — Focus-specific contextual meaning with optional evidence-gated examples. */
@Serializable
data class ContextualMeaning(
    @SerialName("card_id") val cardId: String,
    @SerialName("orientation") val orientation: String, // "UPRIGHT" or "REVERSED"
    @SerialName("focus") val focus: String, // GENERAL, LOVE, CAREER, FAMILY, PERSONAL_GROWTH
    @SerialName("meaning") val meaning: String,
    @SerialName("applicable_scenarios") val applicableScenarios: List<String> = emptyList(),
    @SerialName("excluded_scenarios") val excludedScenarios: List<String> = emptyList(),
    @SerialName("optional_examples") val optionalExamples: List<String> = emptyList(),
    @SerialName("evidence_requirements") val evidenceRequirements: List<String> = emptyList(),
    @SerialName("review_status") val reviewStatus: String = "PENDING_REVIEW"
)

@Serializable
enum class CardRelationshipTypeV3 {
    REINFORCES,
    CONTRASTS,
    BALANCES,
    TRANSFORMS,
    COMPLEMENTS,
    CREATES_TENSION,
    SUPPORTS_RECOVERY
}

/** MODEL 5 — Directional, orientation-aware card relationship rule. */
@Serializable
data class CardRelationshipV3(
    @SerialName("relationship_id") val relationshipId: String,
    @SerialName("source_card_id") val sourceCardId: String,
    @SerialName("target_card_id") val targetCardId: String,
    @SerialName("source_orientation") val sourceOrientation: String = "ANY", // UPRIGHT, REVERSED, ANY
    @SerialName("target_orientation") val targetOrientation: String = "ANY",
    @SerialName("relationship_type") val relationshipType: CardRelationshipTypeV3,
    @SerialName("applicable_spreads") val applicableSpreads: List<String> = emptyList(),
    @SerialName("applicable_focus") val applicableFocus: List<String> = emptyList(),
    @SerialName("supporting_concepts") val supportingConcepts: List<String> = emptyList(),
    @SerialName("synthesis_hint") val synthesisHint: String,
    @SerialName("exclusions") val exclusions: List<String> = emptyList(),
    @SerialName("priority") val priority: Int = 50
)

@Serializable
enum class EvidenceType {
    USER_STATED_FACT,
    USER_SELECTED_CONTEXT,
    USER_REPORTED_EMOTION,
    CARD_CORE_MEANING,
    CARD_SYMBOLISM,
    CONTEXTUAL_INTERPRETATION,
    CARD_RELATIONSHIP,
    OPTIONAL_EXAMPLE,
    REFLECTION_SUGGESTION
}

@Serializable
enum class EvidenceCertainty {
    EXPLICIT,
    HIGH,
    MODERATE,
    CONDITIONAL,
    SYMBOLIC,
    UNKNOWN
}

/** MODEL 6 — Grounded narrative evidence unit traceable to source facts or KB records. */
@Serializable
data class NarrativeEvidence(
    @SerialName("evidence_id") val evidenceId: String,
    @SerialName("evidence_type") val evidenceType: EvidenceType,
    @SerialName("source") val source: String,
    @SerialName("content") val content: String,
    @SerialName("source_card_id") val sourceCardId: String? = null,
    @SerialName("orientation") val orientation: String? = null,
    @SerialName("certainty") val certainty: EvidenceCertainty = EvidenceCertainty.SYMBOLIC,
    @SerialName("supported_by") val supportedBy: List<String> = emptyList(),
    @SerialName("allowed_usage") val allowedUsage: List<String> = emptyList(),
    @SerialName("forbidden_usage") val forbiddenUsage: List<String> = emptyList()
)

@Serializable
data class ConceptV3(
    @SerialName("id") val id: String,
    @SerialName("label_vi") val labelVi: String,
    @SerialName("related") val related: List<String> = emptyList(),
    @SerialName("contradicts") val contradicts: List<String> = emptyList()
)

@Serializable
data class ScenarioV3(
    @SerialName("id") val id: String,
    @SerialName("category") val category: String,
    @SerialName("label_vi") val labelVi: String,
    @SerialName("framing_vi") val framingVi: String
)

@Serializable
data class SpreadSlotV3(
    @SerialName("index") val index: Int,
    @SerialName("slot_role") val slotRole: String,
    @SerialName("label_en") val labelEn: String,
    @SerialName("label_vi") val labelVi: String,
    @SerialName("psychological_role_vi") val psychologicalRoleVi: String
)

@Serializable
data class SpreadV3(
    @SerialName("id") val id: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("subtitle_vi") val subtitleVi: String,
    @SerialName("card_count") val cardCount: Int,
    @SerialName("slots") val slots: List<SpreadSlotV3>
)

@Serializable
data class NarrativeRuleV3(
    @SerialName("rule_id") val ruleId: String,
    @SerialName("spread_type") val spreadType: String,
    @SerialName("description_vi") val descriptionVi: String,
    @SerialName("position_guidance") val positionGuidance: Map<String, String> = emptyMap(),
    @SerialName("avoid_phrases") val avoidPhrases: List<String> = emptyList()
)

@Serializable
data class SuggestedActionV3(
    @SerialName("id") val id: String,
    @SerialName("concepts") val concepts: List<String> = emptyList(),
    @SerialName("focus") val focus: List<String> = emptyList(),
    @SerialName("scenarios") val scenarios: List<String> = emptyList(),
    @SerialName("excluded_scenarios") val excludedScenarios: List<String> = emptyList(),
    @SerialName("text_vi") val textVi: String,
    @SerialName("review_status") val reviewStatus: String = "APPROVED"
)

@Serializable
data class ReflectionPromptV3(
    @SerialName("id") val id: String,
    @SerialName("concepts") val concepts: List<String> = emptyList(),
    @SerialName("focus") val focus: List<String> = emptyList(),
    @SerialName("scenarios") val scenarios: List<String> = emptyList(),
    @SerialName("text_vi") val textVi: String,
    @SerialName("review_status") val reviewStatus: String = "APPROVED"
)

@Serializable
data class TransitionV3(
    @SerialName("id") val id: String,
    @SerialName("transition_type") val transitionType: String,
    @SerialName("spread_types") val spreadTypes: List<String> = emptyList(),
    @SerialName("text_vi") val textVi: String,
    @SerialName("review_status") val reviewStatus: String = "APPROVED"
)

// JSON envelope wrappers for normalized files
@Serializable data class CardsV3File(val schema_version: String = "3.0.0", val cards: List<TarotCardIdentity>)
@Serializable data class CardSemanticsV3File(val schema_version: String = "3.0.0", val semantics: List<CardSemantics>)
@Serializable data class CardSymbolismV3File(val schema_version: String = "3.0.0", val symbolism: List<CardSymbolism>)
@Serializable data class ContextualMeaningsV3File(val schema_version: String = "3.0.0", val contextual_meanings: List<ContextualMeaning>)
@Serializable data class ConceptsV3File(val schema_version: String = "3.0.0", val concepts: List<ConceptV3>)
@Serializable data class RelationshipsV3File(val schema_version: String = "3.0.0", val relationships: List<CardRelationshipV3>)
@Serializable data class ScenariosV3File(val schema_version: String = "3.0.0", val scenarios: List<ScenarioV3>)
@Serializable data class SpreadsV3File(val schema_version: String = "3.0.0", val spreads: List<SpreadV3>)
@Serializable data class NarrativeRulesV3File(val schema_version: String = "3.0.0", val rules: List<NarrativeRuleV3>)
@Serializable data class SuggestedActionsV3File(val schema_version: String = "3.0.0", val actions: List<SuggestedActionV3>)
@Serializable data class ReflectionPromptsV3File(val schema_version: String = "3.0.0", val prompts: List<ReflectionPromptV3>)
@Serializable data class TransitionsV3File(val schema_version: String = "3.0.0", val transitions: List<TransitionV3>)

data class KnowledgeBaseV3(
    val manifest: KnowledgeBaseV3Manifest,
    val cards: List<TarotCardIdentity>,
    val semantics: List<CardSemantics>,
    val symbolism: List<CardSymbolism>,
    val contextualMeanings: List<ContextualMeaning>,
    val concepts: List<ConceptV3>,
    val relationships: List<CardRelationshipV3>,
    val scenarios: List<ScenarioV3>,
    val spreads: List<SpreadV3>,
    val narrativeRules: List<NarrativeRuleV3>,
    val suggestedActions: List<SuggestedActionV3>,
    val reflectionPrompts: List<ReflectionPromptV3>,
    val transitions: List<TransitionV3>
) {
    private val cardsById: Map<String, TarotCardIdentity> by lazy { cards.associateBy { it.cardId } }
    private val semanticsKeyMap: Map<Pair<String, String>, CardSemantics> by lazy {
        semantics.associateBy { it.cardId to it.orientation.uppercase() }
    }
    private val contextualKeyMap: Map<Triple<String, String, String>, ContextualMeaning> by lazy {
        contextualMeanings.associateBy {
            Triple(it.cardId, it.orientation.uppercase(), it.focus.uppercase())
        }
    }
    private val symbolismByCard: Map<String, List<CardSymbolism>> by lazy {
        symbolism.groupBy { it.cardId }
    }
    val conceptIds: Set<String> by lazy { concepts.map { it.id }.toSet() }
    val scenarioIds: Set<String> by lazy { scenarios.map { it.id }.toSet() }

    fun cardById(cardId: String): TarotCardIdentity? = cardsById[cardId]

    fun semanticsFor(cardId: String, orientation: String): CardSemantics? =
        semanticsKeyMap[cardId to orientation.uppercase()]

    /**
     * Looks up exact card × orientation × focus meaning.
     * Falls back ONLY to GENERAL within the SAME orientation — NEVER crosses orientation!
     */
    fun contextualMeaningFor(
        cardId: String,
        orientation: String,
        focus: String
    ): ContextualMeaning? {
        val ori = orientation.uppercase()
        val f = focus.uppercase()
        return contextualKeyMap[Triple(cardId, ori, f)]
            ?: contextualKeyMap[Triple(cardId, ori, "GENERAL")]
    }

    fun symbolismFor(cardId: String): List<CardSymbolism> = symbolismByCard[cardId].orEmpty()
}
