package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.PersonalizationContext
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.ReadingInterpreter
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.safety.InputSafetyResult
import com.cartavia.app.domain.safety.SafetyValidator
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EnhancedTarotInterpreter @Inject constructor(
    private val contextBuilder: ContextBuilder,
    private val narrativeComposer: NarrativeComposer,
    private val ruleBasedFallback: RuleBasedTarotInterpreter,
    private val safetyValidator: SafetyValidator
) : ReadingInterpreter {

    override fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?
    ): ReadingInterpretation = interpretEnhanced(
        spread = spread,
        drawnCards = drawnCards,
        focus = focus,
        emotionalProbe = emotionalProbe
    )

    fun interpretEnhanced(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL,
        scenario: ScenarioDefinition? = null,
        emotionalProbe: EmotionalProbeOption? = null,
        userQuestionVi: String = "",
        knowledgeBase: TarotKnowledgeBase = TarotKnowledgeBase(),
        personalizationContext: PersonalizationContext? = null,
        sessionSeed: Long? = null
    ): ReadingInterpretation {
        val baseline = ruleBasedFallback.interpretWithContext(
            spread = spread,
            drawnCards = drawnCards,
            focus = focus,
            scenario = scenario,
            emotionalProbe = emotionalProbe,
            userQuestionVi = userQuestionVi,
            knowledgeBase = knowledgeBase
        )

        if (safetyValidator.validateInput(userQuestionVi) is InputSafetyResult.CrisisIntercepted) {
            return baseline
        }

        val packet = if (sessionSeed != null) {
            contextBuilder.build(
                spread = spread,
                drawnCards = drawnCards,
                focus = focus,
                scenario = scenario,
                emotionalProbe = emotionalProbe,
                userQuestionVi = userQuestionVi,
                knowledgeBase = knowledgeBase,
                personalizationContext = personalizationContext,
                sessionSeed = sessionSeed
            )
        } else {
            contextBuilder.build(
                spread = spread,
                drawnCards = drawnCards,
                focus = focus,
                scenario = scenario,
                emotionalProbe = emotionalProbe,
                userQuestionVi = userQuestionVi,
                knowledgeBase = knowledgeBase,
                personalizationContext = personalizationContext
            )
        }

        val candidate = runCatching { narrativeComposer.compose(packet) }.getOrNull() ?: return baseline
        return safetyValidator.validateOrFallback(candidate, baseline)
    }
}
