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
    val overallSynthesis: String,
    val closingSuggestedActionVi: String,
    val closingReflectionPromptVi: String,
    val journalPromptsVi: List<String>,
    val engineSourceLabel: String = OFFLINE_SOURCE_LABEL,
    val interpreterVersion: String = "rule-based-1.0",
    val knowledgeBaseVersion: String = "2.3.0"
) {
    /** Backward-compatible alias for overallSynthesis. */
    val synthesisVi: String
        get() = overallSynthesis

    companion object {
        const val OFFLINE_SOURCE_LABEL = "Bản chuẩn Offline"
    }
}
