package com.cartavia.app.data.local

import com.cartavia.app.domain.model.ArchetypalPairing
import com.cartavia.app.domain.model.CombinationsKnowledge
import com.cartavia.app.domain.model.ElementalRule
import com.cartavia.app.domain.model.NarrativeSectionTemplate
import com.cartavia.app.domain.model.OrientationRatioRule
import com.cartavia.app.domain.model.ScenarioCategory
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadKnowledgeSpec
import com.cartavia.app.domain.model.SpreadSlotSpec
import com.cartavia.app.domain.model.ValenceTrajectoryRule
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SpreadSlotSpecDto(
    val index: Int,
    @SerialName("slot_role")
    val slotRole: String,
    @SerialName("label_en")
    val labelEn: String,
    @SerialName("label_vi")
    val labelVi: String,
    @SerialName("psychological_role_vi")
    val psychologicalRoleVi: String
) {
    fun toDomain() = SpreadSlotSpec(index, slotRole, labelEn, labelVi, psychologicalRoleVi)
}

@Serializable
data class SpreadKnowledgeSpecDto(
    val id: String,
    @SerialName("title_en")
    val titleEn: String,
    @SerialName("subtitle_vi")
    val subtitleVi: String,
    @SerialName("card_count")
    val cardCount: Int,
    val slots: List<SpreadSlotSpecDto>
) {
    fun toDomain() = SpreadKnowledgeSpec(id, titleEn, subtitleVi, cardCount, slots.map { it.toDomain() })
}

@Serializable
data class SpreadsCatalogDto(
    @SerialName("schema_version")
    val schemaVersion: String,
    val spreads: List<SpreadKnowledgeSpecDto>
)

@Serializable
data class ScenarioDefinitionDto(
    val id: String,
    val category: String,
    @SerialName("label_vi")
    val labelVi: String,
    @SerialName("framing_vi")
    val framingVi: String
) {
    fun toDomain() = ScenarioDefinition(
        id = id,
        category = ScenarioCategory.valueOf(category.uppercase()),
        labelVi = labelVi,
        framingVi = framingVi
    )
}

@Serializable
data class ScenariosCatalogDto(
    @SerialName("schema_version")
    val schemaVersion: String,
    val scenarios: List<ScenarioDefinitionDto>
)

@Serializable
data class ElementalRuleDto(
    val condition: String,
    val elements: List<String> = emptyList(),
    @SerialName("synthesis_vi")
    val synthesisVi: String
) {
    fun toDomain() = ElementalRule(condition, elements, synthesisVi)
}

@Serializable
data class ValenceTrajectoryRuleDto(
    val trajectory: String,
    @SerialName("min_delta")
    val minDelta: Float? = null,
    @SerialName("max_delta")
    val maxDelta: Float? = null,
    @SerialName("min_average")
    val minAverage: Float? = null,
    @SerialName("max_average")
    val maxAverage: Float? = null,
    @SerialName("framing_vi")
    val framingVi: String
) {
    fun toDomain() = ValenceTrajectoryRule(trajectory, minDelta, maxDelta, minAverage, maxAverage, framingVi)
}

@Serializable
data class OrientationRatioRuleDto(
    val id: String,
    @SerialName("min_upright_ratio")
    val minUprightRatio: Float,
    @SerialName("framing_vi")
    val framingVi: String
) {
    fun toDomain() = OrientationRatioRule(id, minUprightRatio, framingVi)
}

@Serializable
data class ArchetypalPairingDto(
    @SerialName("card_ids")
    val cardIds: List<String>,
    @SerialName("pair_title")
    val pairTitle: String,
    @SerialName("synthesis_vi")
    val synthesisVi: String
) {
    fun toDomain() = ArchetypalPairing(cardIds, pairTitle, synthesisVi)
}

@Serializable
data class CombinationsCatalogDto(
    @SerialName("schema_version")
    val schemaVersion: String,
    @SerialName("elemental_rules")
    val elementalRules: List<ElementalRuleDto> = emptyList(),
    @SerialName("valence_trajectory_rules")
    val valenceTrajectoryRules: List<ValenceTrajectoryRuleDto> = emptyList(),
    @SerialName("orientation_ratio_rules")
    val orientationRatioRules: List<OrientationRatioRuleDto> = emptyList(),
    @SerialName("archetypal_pairings")
    val archetypalPairings: List<ArchetypalPairingDto> = emptyList()
) {
    fun toDomain() = CombinationsKnowledge(
        elementalRules = elementalRules.map { it.toDomain() },
        valenceTrajectoryRules = valenceTrajectoryRules.map { it.toDomain() },
        orientationRatioRules = orientationRatioRules.map { it.toDomain() },
        archetypalPairings = archetypalPairings.map { it.toDomain() }
    )
}

@Serializable
data class NarrativeSectionTemplateDto(
    val key: String,
    @SerialName("title_vi")
    val titleVi: String,
    @SerialName("purpose_vi")
    val purposeVi: String,
    @SerialName("opening_variants_vi")
    val openingVariantsVi: List<String> = emptyList()
) {
    fun toDomain() = NarrativeSectionTemplate(key, titleVi, purposeVi, openingVariantsVi)
}

@Serializable
data class TemplatesCatalogDto(
    @SerialName("schema_version")
    val schemaVersion: String,
    val sections: List<NarrativeSectionTemplateDto>
)
