package com.cartavia.app.domain.engine

import com.cartavia.app.BuildConfig
import com.cartavia.app.core.theme.AiRoutingMode
import com.cartavia.app.core.theme.ThemePreferencesRepository
import com.cartavia.app.data.local.slm.LocalSlmInterpreter
import com.cartavia.app.data.local.v3.KnowledgeBaseV3Provider
import com.cartavia.app.data.remote.BackendCardSlotPayload
import com.cartavia.app.data.remote.BackendClientMetadata
import com.cartavia.app.data.remote.BackendInterpretRequest
import com.cartavia.app.data.remote.CartaviaBackendGateway
import com.cartavia.app.data.remote.GeminiCallResult
import com.cartavia.app.data.remote.GeminiReadingPayload
import com.cartavia.app.data.remote.ModelQuotaTracker
import com.cartavia.app.data.remote.NetworkConnectivityChecker
import com.cartavia.app.domain.engine.enhanced.EnhancedTarotInterpreter
import com.cartavia.app.domain.engine.v3.EnhancedTarotInterpreterV31
import com.cartavia.app.domain.engine.v3.NarrativeComposerV31
import com.cartavia.app.domain.engine.v3.OfflineEngineDiagnostic
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.repository.JournalRepository
import com.cartavia.app.domain.safety.InputSafetyResult
import com.cartavia.app.domain.safety.PromptSafetyPolicy
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiProviderRouter @Inject constructor(
    private val ruleBasedInterpreter: RuleBasedTarotInterpreter,
    private val enhancedInterpreter: EnhancedTarotInterpreter,
    private val localSlmInterpreter: LocalSlmInterpreter,
    private val backendGateway: CartaviaBackendGateway,
    private val debugCloudFallback: ResilientReadingInterpreter,
    private val quotaTracker: ModelQuotaTracker,
    private val networkChecker: NetworkConnectivityChecker,
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val safetyValidator: SafetyValidator,
    private val journalRepository: JournalRepository,
    private val journalPersonalizationAnalyzer: JournalPersonalizationAnalyzer
) : ReadingInterpreter {

    @Inject lateinit var v31Interpreter: EnhancedTarotInterpreterV31
    @Inject lateinit var kbV3Provider: KnowledgeBaseV3Provider

    /**
     * Internal-beta rollout toggle (G4.14): true in debug/internal-beta builds via
     * BuildConfig.ENABLE_V31_INTERNAL_BETA, false in public release until V3.1.1
     * completes human evaluation.
     */
    @Volatile var preferV31InDebug: Boolean = BuildConfig.ENABLE_V31_INTERNAL_BETA

    /** Debug-only diagnostic snapshot; NEVER stores raw user questions or journal text. */
    @Volatile var lastDiagnostic: OfflineEngineDiagnostic? = null
        private set

    override fun supportsAsyncCloudGeneration(): Boolean = true

    override fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?
    ): ReadingInterpretation = enhancedInterpreter.interpretEnhanced(
        spread = spread,
        drawnCards = drawnCards,
        focus = focus,
        emotionalProbe = emotionalProbe
    ).copy(engineSourceLabel = BADGE_OFFLINE_RULES)

    override suspend fun interpretAsync(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?,
        userQuestionVi: String
    ): ReadingInterpretation = routeAndInterpret(
        spread = spread,
        drawnCards = drawnCards,
        focus = focus,
        scenario = null,
        emotionalProbe = emotionalProbe,
        userQuestionVi = userQuestionVi,
        knowledgeBase = TarotKnowledgeBase()
    )

    suspend fun routeAndInterpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL,
        scenario: ScenarioDefinition? = null,
        emotionalProbe: EmotionalProbeOption? = null,
        userQuestionVi: String = "",
        knowledgeBase: TarotKnowledgeBase = TarotKnowledgeBase(),
        isDebugBuild: Boolean = BuildConfig.DEBUG,
        sessionSeed: Long? = null
    ): ReadingInterpretation {
        val basicFallback = ruleBasedInterpreter.interpretWithContext(
            spread = spread,
            drawnCards = drawnCards,
            focus = focus,
            scenario = scenario,
            emotionalProbe = emotionalProbe,
            userQuestionVi = userQuestionVi,
            knowledgeBase = knowledgeBase
        ).copy(engineSourceLabel = BADGE_OFFLINE_RULES)

        // Layer 1: Input safety check BEFORE any interpretation, personalization, SLM, or network call
        if (safetyValidator.validateInput(userQuestionVi) is InputSafetyResult.CrisisIntercepted) {
            return basicFallback
        }

        val personalizationEnabled = runCatching {
            themePreferencesRepository.enableJournalPersonalization.first()
        }.getOrDefault(false)

        val personalizationCtx = if (personalizationEnabled) {
            runCatching {
                val recent = journalRepository.getRecentEntries(limit = 20)
                journalPersonalizationAnalyzer.buildPersonalizationContext(recent)
            }.getOrNull()
        } else {
            null
        }

        val tStartNs = System.nanoTime()
        var selectedComposer = "NarrativeComposerV2.3"
        var fallbackReason: String? = null

        val v31Candidate = if (
            isDebugBuild &&
            preferV31InDebug &&
            ::v31Interpreter.isInitialized &&
            ::kbV3Provider.isInitialized
        ) {
            val kbV3 = kbV3Provider.getOrLoad()
            if (kbV3 != null) {
                runCatching {
                    val res = v31Interpreter.interpretV31(
                        spread = spread,
                        drawnCards = drawnCards,
                        focus = focus,
                        scenarioId = scenario?.id,
                        scenarioLabelVi = scenario?.labelVi,
                        emotionalProbe = emotionalProbe,
                        userQuestionVi = userQuestionVi,
                        kbV3 = kbV3,
                        legacyKbForFallback = knowledgeBase,
                        sessionSeed = sessionSeed ?: 0L
                    ).interpretation.copy(engineSourceLabel = BADGE_OFFLINE_RULES)
                    selectedComposer = NarrativeComposerV31.INTERPRETER_VERSION_V31
                    res
                }.getOrElse { t ->
                    if (t is CancellationException) throw t
                    fallbackReason = "v31_error:${t.javaClass.simpleName}"
                    null
                }
            } else {
                fallbackReason = "kb_v3_load_failed:${kbV3Provider.lastLoadError ?: "null"}"
                null
            }
        } else {
            null
        }

        val enhancedOffline = (v31Candidate ?: runCatching {
            enhancedInterpreter.interpretEnhanced(
                spread = spread,
                drawnCards = drawnCards,
                focus = focus,
                scenario = scenario,
                emotionalProbe = emotionalProbe,
                userQuestionVi = userQuestionVi,
                knowledgeBase = knowledgeBase,
                personalizationContext = personalizationCtx,
                sessionSeed = sessionSeed
            ).copy(engineSourceLabel = BADGE_OFFLINE_RULES)
        }.getOrElse { t ->
            if (t is CancellationException) throw t
            selectedComposer = "RuleBasedTarotInterpreter"
            fallbackReason = "enhanced_error:${t.javaClass.simpleName}"
            basicFallback
        }).let { candidate ->
            val safe = safetyValidator.validateOrFallback(candidate, basicFallback)
            if (safe !== candidate) {
                selectedComposer = "RuleBasedTarotInterpreter"
                fallbackReason = "output_safety_fallback"
            }
            safe
        }

        if (isDebugBuild) {
            lastDiagnostic = OfflineEngineDiagnostic(
                engineVersion = enhancedOffline.interpreterVersion,
                knowledgeBaseVersion = enhancedOffline.knowledgeBaseVersion,
                providerSource = enhancedOffline.engineSourceLabel,
                selectedComposer = selectedComposer,
                fallbackReason = fallbackReason,
                interpretationLatencyMs = (System.nanoTime() - tStartNs) / 1_000_000L
            )
        }

        val routingMode = runCatching { themePreferencesRepository.aiRoutingMode.first() }
            .getOrDefault(AiRoutingMode.AUTO)
        val useCloudAi = runCatching { themePreferencesRepository.useAiInterpretation.first() }
            .getOrDefault(true)
        val useLocalSlm = runCatching { themePreferencesRepository.useLocalSlm.first() }
            .getOrDefault(false)

        // AUTO and OFFLINE_RULES run strictly offline with Enhanced Offline Engine (zero network, zero SLM)
        if (routingMode == AiRoutingMode.AUTO || routingMode == AiRoutingMode.OFFLINE_RULES) {
            return enhancedOffline
        }

        if (routingMode == AiRoutingMode.ONLINE_DEEP &&
            useCloudAi &&
            networkChecker.isOnline() &&
            quotaTracker.isAvailable(BACKEND_PROXY_KEY)
        ) {
            val cloudResult = tryBackendProxy(
                spread = spread,
                drawnCards = drawnCards,
                focus = focus,
                scenario = scenario,
                emotionalProbe = emotionalProbe,
                userQuestionVi = userQuestionVi,
                baseline = enhancedOffline
            )
            if (cloudResult != null) {
                return cloudResult
            }

            // Developer-only local Gemini key override gated strictly behind BuildConfig.DEBUG
            if (isDebugBuild) {
                val devResult = try {
                    debugCloudFallback.interpretAsync(
                        spread = spread,
                        drawnCards = drawnCards,
                        focus = focus,
                        emotionalProbe = emotionalProbe,
                        userQuestionVi = userQuestionVi
                    )
                } catch (c: CancellationException) {
                    throw c
                } catch (_: Throwable) {
                    null
                }
                if (devResult != null && devResult.engineSourceLabel != ReadingInterpretation.OFFLINE_SOURCE_LABEL) {
                    return safetyValidator.validateOrFallback(
                        candidate = devResult.copy(engineSourceLabel = BADGE_ONLINE_DEEP),
                        safeFallback = enhancedOffline
                    )
                }
            }
            return enhancedOffline
        }

        // LOCAL_SLM is strictly experimental, gated behind BuildConfig.ENABLE_EXPERIMENTAL_SLM & opt-in flag
        if (routingMode == AiRoutingMode.LOCAL_SLM &&
            BuildConfig.ENABLE_EXPERIMENTAL_SLM &&
            useLocalSlm
        ) {
            val slmResult = try {
                localSlmInterpreter.interpretAsync(
                    spread = spread,
                    drawnCards = drawnCards,
                    focus = focus,
                    emotionalProbe = emotionalProbe,
                    userQuestionVi = userQuestionVi
                )
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
                null
            }
            if (slmResult != null && slmResult.engineSourceLabel != ReadingInterpretation.OFFLINE_SOURCE_LABEL) {
                return safetyValidator.validateOrFallback(
                    candidate = slmResult.copy(engineSourceLabel = BADGE_LOCAL_SLM),
                    safeFallback = enhancedOffline
                )
            }
        }

        return enhancedOffline
    }

    private suspend fun tryBackendProxy(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        scenario: ScenarioDefinition?,
        emotionalProbe: EmotionalProbeOption?,
        userQuestionVi: String,
        baseline: ReadingInterpretation
    ): ReadingInterpretation? {
        val request = BackendInterpretRequest(
            spreadId = spread.type.name,
            spreadTitleEn = spread.type.titleEn,
            focusDomain = focus.name,
            scenarioId = scenario?.id,
            emotionalProbeId = emotionalProbe?.name,
            userQuestionVi = userQuestionVi.trim(),
            cards = spread.positions.zip(drawnCards).map { (pos, drawn) ->
                BackendCardSlotPayload(
                    slotIndex = pos.index,
                    slotRole = pos.labelEn,
                    cardId = drawn.card.id,
                    cardNameEn = drawn.card.nameEn,
                    orientation = if (drawn.orientation == CardOrientation.REVERSED) "Reversed" else "Upright"
                )
            },
            clientMetadata = BackendClientMetadata(
                systemPromptVersion = PromptSafetyPolicy.SYSTEM_PROMPT_VERSION,
                knowledgeVersion = "2.1.0",
                safetyPolicyVersion = "1.0",
                aiMode = if (spread.type.cardCount >= 3) "DEEP" else "STANDARD"
            )
        )

        return when (val response = backendGateway.requestInterpretation(request)) {
            is GeminiCallResult.Success -> {
                val merged = mergePayload(baseline, response.payload, BADGE_ONLINE_DEEP)
                safetyValidator.validateOrFallback(merged, baseline)
            }

            is GeminiCallResult.QuotaOrServiceUnavailable -> {
                quotaTracker.markQuotaOrServerFailure(BACKEND_PROXY_KEY)
                null
            }

            is GeminiCallResult.Failure -> null
        }
    }

    private fun mergePayload(
        baseline: ReadingInterpretation,
        payload: GeminiReadingPayload,
        sourceBadge: String
    ): ReadingInterpretation {
        val mergedReflections = baseline.reflections.mapIndexed { index, reflection ->
            val aiSlot = payload.positionInterpretations.getOrNull(index)?.trim()
            if (!aiSlot.isNullOrBlank()) reflection.copy(focusedMeaningVi = aiSlot) else reflection
        }
        return baseline.copy(
            reflections = mergedReflections,
            overallSynthesis = payload.overallSynthesis.trim(),
            closingSuggestedActionVi = payload.combinedGuidance.trim(),
            closingReflectionPromptVi = payload.reflectionPrompt.trim(),
            engineSourceLabel = sourceBadge
        )
    }

    companion object {
        const val BACKEND_PROXY_KEY = "cartavia_backend_proxy"
        const val BADGE_OFFLINE_RULES = "Bản chuẩn Offline"
        const val BADGE_LOCAL_SLM = "AI Thiết bị"
        const val BADGE_ONLINE_DEEP = "AI Chuyên sâu"
    }
}
