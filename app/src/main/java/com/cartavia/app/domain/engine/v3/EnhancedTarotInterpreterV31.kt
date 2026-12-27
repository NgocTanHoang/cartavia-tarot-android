package com.cartavia.app.domain.engine.v3

import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import com.cartavia.app.domain.safety.InputSafetyResult
import com.cartavia.app.domain.safety.SafetyValidator
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug-only telemetry record. MUST NEVER contain raw user questions or journal text.
 */
data class OfflineEngineDiagnostic(
    val engineVersion: String,
    val knowledgeBaseVersion: String,
    val providerSource: String,
    val selectedComposer: String,
    val fallbackReason: String?,
    val interpretationLatencyMs: Long
)

/**
 * V3.1 Offline Interpreter combining KnowledgeBaseV3 + EvidenceBuilder +
 * KnowledgeGraphV3 + NarrativeComposerV31 + SafetyValidator.
 */
@Singleton
class EnhancedTarotInterpreterV31 @Inject constructor(
    private val composerV31: NarrativeComposerV31,
    private val ruleBasedFallback: RuleBasedTarotInterpreter,
    private val safetyValidator: SafetyValidator
) {
    fun interpretV31(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL,
        scenarioId: String? = null,
        scenarioLabelVi: String? = null,
        emotionalProbe: EmotionalProbeOption? = null,
        userQuestionVi: String = "",
        kbV3: KnowledgeBaseV3,
        legacyKbForFallback: TarotKnowledgeBase = TarotKnowledgeBase(),
        sessionSeed: Long = 0L
    ): V31CompositionResult {
        val baseline = ruleBasedFallback.interpretWithContext(
            spread = spread,
            drawnCards = drawnCards,
            focus = focus,
            scenario = null,
            emotionalProbe = emotionalProbe,
            userQuestionVi = userQuestionVi,
            knowledgeBase = legacyKbForFallback
        )

        if (safetyValidator.validateInput(userQuestionVi) is InputSafetyResult.CrisisIntercepted) {
            return V31CompositionResult(
                interpretation = baseline,
                narrativePlan = NarrativePlan("", "", "", "", "", "", "", emptyList()),
                evidenceList = emptyList(),
                extractedUserContext = ExtractedUserContext(
                    emptyList(), emptyList(), emptyList(), emptySet(),
                    hasQuestionForm = false, hasThirdPartyConcern = false,
                    hasHypothetical = false, hasDoubleNegation = false,
                    uncertaintyLevel = "UNKNOWN"
                ),
                graphResult = KnowledgeGraphV3Result(emptyList(), emptyList(), emptyList(), emptyList())
            )
        }

        val composed = composerV31.compose(
            spread = spread,
            drawnCards = drawnCards,
            focus = focus,
            scenarioId = scenarioId,
            scenarioLabelVi = scenarioLabelVi,
            emotionalProbe = emotionalProbe,
            userQuestionVi = userQuestionVi,
            kb = kbV3,
            sessionSeed = sessionSeed
        )
        val safeReading: ReadingInterpretation = safetyValidator.validateOrFallback(composed.interpretation, baseline)
        return composed.copy(interpretation = safeReading)
    }
}
