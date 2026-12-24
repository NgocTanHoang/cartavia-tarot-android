package com.cartavia.app.data.local.slm

import com.cartavia.app.core.theme.ThemePreferencesRepository
import com.cartavia.app.data.remote.GeminiReadingPayload
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.ReadingInterpreter
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.safety.PromptSafetyPolicy
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalSlmInterpreter @Inject constructor(
    private val slmRuntime: SlmRuntimeGateway,
    private val ruleBasedInterpreter: RuleBasedTarotInterpreter,
    private val safetyValidator: SafetyValidator,
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val json: Json
) : ReadingInterpreter {

    override fun supportsAsyncCloudGeneration(): Boolean = true

    override fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?
    ): ReadingInterpretation = ruleBasedInterpreter.interpret(spread, drawnCards, focus, emotionalProbe)

    override suspend fun interpretAsync(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?,
        userQuestionVi: String
    ): ReadingInterpretation {
        val baseline = ruleBasedInterpreter.interpret(spread, drawnCards, focus, emotionalProbe)
        val enabled = runCatching { themePreferencesRepository.useLocalSlm.first() }.getOrDefault(false)
        if (!enabled) return baseline

        val modelId = runCatching { themePreferencesRepository.selectedSlmModelId.first() }
            .getOrDefault(ThemePreferencesRepository.DEFAULT_SLM_MODEL_ID)
        val profile = slmRuntime.ramProfile()
        val effectiveSpec = SlmModelCatalog.resolveEffectiveModel(
            spec = SlmModelCatalog.findById(modelId),
            profile = profile
        )
        if (!slmRuntime.isModelFilePresent(effectiveSpec)) return baseline

        val useGpu = runCatching { themePreferencesRepository.slmUseGpuBackend.first() }.getOrDefault(false)
        val effectiveUseGpu = useGpu && profile.allowGpuDelegate
        val systemPrompt = PromptSafetyPolicy.buildSystemPrompt(spread.type.cardCount)
        val userPrompt = buildCompactSlmPrompt(spread, drawnCards, focus, emotionalProbe, userQuestionVi)

        return when (val result = slmRuntime.generate(effectiveSpec, effectiveUseGpu, systemPrompt, userPrompt)) {
            is SlmGenerationResult.Success -> {
                val parsed = parseSlmPayload(result.rawText) ?: return baseline
                val mergedReflections = baseline.reflections.mapIndexed { index, reflection ->
                    val aiSlot = parsed.positionInterpretations.getOrNull(index)?.trim()
                    if (!aiSlot.isNullOrBlank()) reflection.copy(focusedMeaningVi = aiSlot) else reflection
                }
                val candidate = baseline.copy(
                    reflections = mergedReflections,
                    overallSynthesis = parsed.overallSynthesis.trim(),
                    closingSuggestedActionVi = parsed.combinedGuidance.trim(),
                    closingReflectionPromptVi = parsed.reflectionPrompt.trim(),
                    engineSourceLabel = "Offline SLM · ${effectiveSpec.displayName}"
                )
                safetyValidator.validateOrFallback(candidate, baseline)
            }

            is SlmGenerationResult.MemoryGuardTriggered -> {
                themePreferencesRepository.setUseLocalSlm(false)
                baseline
            }

            is SlmGenerationResult.Failure -> baseline
        }
    }

    private fun parseSlmPayload(raw: String): GeminiReadingPayload? = runCatching {
        val withoutThink = raw.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()
        val cleaned = withoutThink
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val payload = json.decodeFromString<GeminiReadingPayload>(cleaned)
        if (payload.overallSynthesis.isBlank() ||
            payload.combinedGuidance.isBlank() ||
            payload.reflectionPrompt.isBlank()
        ) null else payload
    }.getOrNull()

    private fun buildCompactSlmPrompt(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?,
        userQuestionVi: String
    ): String {
        val cardsLine = spread.positions.zip(drawnCards).joinToString("\n") { (pos, drawn) ->
            val dir = if (drawn.orientation == CardOrientation.REVERSED) "Reversed" else "Upright"
            "- ${pos.labelVi}: ${drawn.card.nameEn} ($dir)"
        }
        return """
            /no_think
            Spread: ${spread.type.titleEn} | Focus: ${focus.name}
            Mood: ${emotionalProbe?.labelVi ?: "None"}
            Question: ${userQuestionVi.trim().ifBlank { "General reflection" }}
            Cards:
            $cardsLine
        """.trimIndent()
    }
}
