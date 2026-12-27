package com.cartavia.app.domain.engine.plan

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SemanticPlanInternalMetadata(
    @SerialName("session_seed") val sessionSeed: Long,
    @SerialName("valence_trajectory") val valenceTrajectory: String,
    @SerialName("average_valence") val averageValence: Float,
    @SerialName("internal_signals") val internalSignals: List<String> = emptyList(),
    @SerialName("fallback_synthesis_vi") val fallbackSynthesisVi: String = ""
)

@Serializable
data class SemanticContentPlan(
    @SerialName("schema_version") val schemaVersion: String = SCHEMA_VERSION,
    @SerialName("engine_version") val engineVersion: String,
    @SerialName("knowledge_base_version") val knowledgeBaseVersion: String,
    @SerialName("focus") val focus: String,
    @SerialName("intent") val intent: String,
    @SerialName("scenario_id") val scenarioId: String? = null,
    @SerialName("scenario_label_vi") val scenarioLabelVi: String? = null,
    @SerialName("emotion") val emotion: String,
    @SerialName("spread_type") val spreadType: String,
    @SerialName("spread_code") val spreadCode: String,
    @SerialName("cards") val cards: List<CardSemanticPlan>,
    @SerialName("relationships_vi") val relationshipsVi: List<String>,
    @SerialName("central_synthesis_vi") val centralSynthesisVi: String,
    @SerialName("permitted_narrative_direction_vi") val permittedNarrativeDirectionVi: String,
    @SerialName("required_semantic_constraints") val requiredSemanticConstraints: List<String>,
    @SerialName("forbidden_interpretations") val forbiddenInterpretations: List<String>,
    @SerialName("tone") val tone: String = "CALM",
    @SerialName("max_output_tokens") val maxOutputTokens: Int = 120,
    @SerialName("user_facts") val userFacts: List<String> = emptyList(),
    @SerialName("observed_context") val observedContext: List<String> = emptyList(),
    @SerialName("required_concepts") val requiredConcepts: List<String> = emptyList(),
    @SerialName("optional_examples") val optionalExamples: List<String> = emptyList(),
    @SerialName("forbidden_claims") val forbiddenClaims: List<String> = emptyList(),
    @SerialName("evidence_ids") val evidenceIds: List<String> = emptyList(),
    @SerialName("narrative_tone") val narrativeTone: String = "CALM",
    @SerialName("uncertainty_level") val uncertaintyLevel: String = "CONDITIONAL",
    @SerialName("internal_metadata") val internalMetadata: SemanticPlanInternalMetadata? = null
) {
    companion object {
        const val SCHEMA_VERSION = "1.2.0"
    }
}
