package com.cartavia.app.domain.model

enum class EnergyTrajectory {
    ASCENDING_RECOVERY,
    SUSTAINED_MOMENTUM,
    DESCENDING_CAUTION,
    INTERNAL_CONTEMPLATION,
    BALANCED_EQUILIBRIUM
}

data class CardReflection(
    val position: SpreadPosition,
    val drawnCard: DrawnCard,
    val focusedMeaningVi: String,
    val suggestedActionVi: String,
    val reflectionPromptVi: String,
    val valence: Float,
    val contextualInsightVi: String
)

data class ReadingInterpretation(
    val spreadType: SpreadType,
    val reflections: List<CardReflection>,
    val energyTrajectory: EnergyTrajectory,
    val averageValence: Float,
    val valenceDelta: Float,
    val synthesisVi: String,
    val journalPromptsVi: List<String>
)
