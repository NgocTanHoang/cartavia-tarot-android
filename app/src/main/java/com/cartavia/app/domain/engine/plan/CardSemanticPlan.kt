package com.cartavia.app.domain.engine.plan

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CardSemanticPlan(
    @SerialName("card_id") val cardId: String,
    @SerialName("card_name_en") val cardNameEn: String,
    @SerialName("orientation") val orientation: String,
    @SerialName("position_label_en") val positionLabelEn: String,
    @SerialName("position_role") val positionRole: String,
    @SerialName("core_meaning_vi") val coreMeaningVi: String,
    @SerialName("contextual_meaning_vi") val contextualMeaningVi: String = "",
    @SerialName("optional_example_vi") val optionalExampleVi: String = "",
    @SerialName("concepts") val concepts: List<String>,
    @SerialName("symbolism_keywords") val symbolismKeywords: List<String>
)
