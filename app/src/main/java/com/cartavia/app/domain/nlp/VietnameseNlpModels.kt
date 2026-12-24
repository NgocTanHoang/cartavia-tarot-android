package com.cartavia.app.domain.nlp

import com.cartavia.app.domain.engine.ReadingFocus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class QuestionIntent {
    DECISION_MAKING,
    CAREER_DIRECTION,
    RELATIONSHIP_CLARITY,
    EMOTIONAL_SUPPORT,
    CONFLICT_RESOLUTION,
    TIMING_EXPLORATION,
    SELF_REFLECTION,
    UNKNOWN
}

enum class DetectedEmotion {
    UNCERTAINTY,
    ANXIETY,
    FATIGUE,
    FRUSTRATION,
    GRIEF,
    HOPE,
    CURIOSITY,
    CALM
}

enum class QuestionType {
    YES_NO_DECISION,
    COMPARISON,
    WHY_REFLECTION,
    OPEN_GUIDANCE,
    BROAD_GENERAL
}

data class VietnameseNlpAnalysis(
    val rawText: String,
    val normalizedText: String,
    val detectedDomain: ReadingFocus?,
    val primaryIntent: QuestionIntent,
    val secondaryIntents: List<QuestionIntent>,
    val intentConfidence: Float,
    val detectedEmotions: List<DetectedEmotion>,
    val extractedEntities: List<String>,
    val hasNegation: Boolean,
    val negatedTokens: List<String>,
    val questionType: QuestionType,
    val lifeStageHint: String? = null,
    val inferredScenarioId: String? = null
) {
    companion object {
        fun empty(rawText: String = ""): VietnameseNlpAnalysis = VietnameseNlpAnalysis(
            rawText = rawText,
            normalizedText = "",
            detectedDomain = null,
            primaryIntent = QuestionIntent.UNKNOWN,
            secondaryIntents = emptyList(),
            intentConfidence = 0f,
            detectedEmotions = emptyList(),
            extractedEntities = emptyList(),
            hasNegation = false,
            negatedTokens = emptyList(),
            questionType = QuestionType.BROAD_GENERAL,
            lifeStageHint = null,
            inferredScenarioId = null
        )
    }
}

@Serializable
data class IntentKeywordsDatasetDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    val abbreviations: Map<String, String> = emptyMap(),
    @SerialName("negation_tokens") val negationTokens: List<String> = emptyList(),
    @SerialName("domain_keywords") val domainKeywords: Map<String, List<String>> = emptyMap(),
    @SerialName("intent_keywords") val intentKeywords: Map<String, List<String>> = emptyMap(),
    @SerialName("life_stage_keywords") val lifeStageKeywords: Map<String, List<String>> = emptyMap(),
    @SerialName("scenario_hints") val scenarioHints: Map<String, List<String>> = emptyMap()
)

@Serializable
data class EmotionKeywordsDatasetDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    @SerialName("emotion_keywords") val emotionKeywords: Map<String, List<String>> = emptyMap()
)

@Serializable
data class QuestionPatternRuleDto(
    val type: String,
    val patterns: List<String> = emptyList()
)

@Serializable
data class QuestionPatternsDatasetDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    @SerialName("question_patterns") val questionPatterns: List<QuestionPatternRuleDto> = emptyList(),
    @SerialName("entity_patterns") val entityPatterns: List<String> = emptyList()
)

data class VietnameseNlpLexicon(
    val intentDataset: IntentKeywordsDatasetDto = IntentKeywordsDatasetDto(),
    val emotionDataset: EmotionKeywordsDatasetDto = EmotionKeywordsDatasetDto(),
    val questionDataset: QuestionPatternsDatasetDto = QuestionPatternsDatasetDto()
)
