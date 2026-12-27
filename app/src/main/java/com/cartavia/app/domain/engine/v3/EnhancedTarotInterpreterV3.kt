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
 * Isolated V3.0 offline interpreter backed by KnowledgeBaseV3 + EvidenceBuilder +
 * KnowledgeGraphV3 + NarrativeComposerV3.
 * Keeps EnhancedTarotInterpreter (V2.3) untouched as production baseline until G4.12 gate passes.
 */
@Singleton
class EnhancedTarotInterpreterV3 @Inject constructor(
    private val composerV3: NarrativeComposerV3,
    private val ruleBasedFallback: RuleBasedTarotInterpreter,
    private val safetyValidator: SafetyValidator
) {
    fun interpretV3(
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
    ): V3CompositionResult {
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
            return V3CompositionResult(
                interpretation = baseline,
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

        val composed = composerV3.compose(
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
