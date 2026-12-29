package com.cartavia.app.presentation.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartavia.app.core.database.JournalDrawnCardSnapshot
import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.domain.engine.AiProviderRouter
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.ReadingInterpreter
import com.cartavia.app.domain.engine.ShuffleEngine
import com.cartavia.app.domain.engine.SpreadEngine
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DeckScope
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeBank
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.EmotionalProbeSet
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.ScenarioCategory
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.repository.JournalRepository
import com.cartavia.app.domain.repository.TarotRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class ReadingUiState(
    val availableSpreads: List<SpreadDefinition> = emptyList(),
    val selectedSpread: SpreadDefinition? = null,
    val deckScope: DeckScope = DeckScope.FULL_DECK,
    val selectedFocus: ReadingFocus = ReadingFocus.GENERAL,
    val availableScenarios: List<ScenarioDefinition> = emptyList(),
    val selectedScenario: ScenarioDefinition? = null,
    val activeEmotionalProbeSet: EmotionalProbeSet = EmotionalProbeBank.selectForSession(0),
    val selectedEmotionalProbeOption: EmotionalProbeOption? = null,
    val question: String = "",
    val isCrisisDetected: Boolean = false,
    val precomputedDraws: List<DrawnCard> = emptyList(),
    val isShuffleCompleted: Boolean = false,
    val isDeckCutCompleted: Boolean = false,
    val selectedFanIndices: List<Int> = emptyList(),
    val revealedSlotIndices: Set<Int> = emptySet(),
    val interpretation: ReadingInterpretation? = null,
    val isGeneratingInterpretation: Boolean = false,
    val interpretationSourceLabel: String = ReadingInterpretation.OFFLINE_SOURCE_LABEL,
    val savedJournalEntryId: Long? = null,
    val hapticsEnabled: Boolean = true,
    val isDeckReady: Boolean = false
) {
    val requiredCardCount: Int
        get() = selectedSpread?.type?.cardCount ?: 1

    val areAllSlotsSelected: Boolean
        get() = selectedFanIndices.size == requiredCardCount && precomputedDraws.size == requiredCardCount

    val areAllCardsRevealed: Boolean
        get() = precomputedDraws.isNotEmpty() && revealedSlotIndices.size == requiredCardCount
}

@HiltViewModel
class ReadingViewModel @Inject constructor(
    private val tarotRepository: TarotRepository,
    private val journalRepository: JournalRepository,
    private val spreadEngine: SpreadEngine,
    private val shuffleEngine: ShuffleEngine,
    private val interpretationEngine: ReadingInterpreter,
    private val crisisKeywordFilter: CrisisKeywordFilter
) : ViewModel() {

    private var probeRotationIndex = 0
    private var interpretationJob: Job? = null

    private val _uiState = MutableStateFlow(
        ReadingUiState(
            availableSpreads = spreadEngine.getAllSpreads(),
            selectedSpread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
            activeEmotionalProbeSet = EmotionalProbeBank.selectForSession(probeRotationIndex)
        )
    )
    val uiState: StateFlow<ReadingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            tarotRepository.getDeck()
            val kb = runCatching { tarotRepository.getKnowledgeBase() }.getOrNull()
            _uiState.update {
                it.copy(
                    isDeckReady = true,
                    availableScenarios = kb?.scenarios.orEmpty()
                )
            }
        }
    }

    fun selectSpread(type: SpreadType) {
        val definition = spreadEngine.getSpread(type)
        _uiState.update {
            it.copy(
                selectedSpread = definition,
                precomputedDraws = emptyList(),
                isShuffleCompleted = false,
                isDeckCutCompleted = false,
                selectedFanIndices = emptyList(),
                revealedSlotIndices = emptySet(),
                interpretation = null,
                isCrisisDetected = false
            )
        }
    }

    fun selectFocus(focus: ReadingFocus) {
        _uiState.update { state ->
            val targetCategory = when (focus) {
                ReadingFocus.LOVE -> ScenarioCategory.LOVE
                ReadingFocus.CAREER -> ScenarioCategory.CAREER
                ReadingFocus.FAMILY -> ScenarioCategory.FAMILY
                ReadingFocus.PERSONAL_GROWTH -> ScenarioCategory.PERSONAL_GROWTH
                ReadingFocus.GENERAL -> null
            }
            val keepScenario = state.selectedScenario?.takeIf { it.category == targetCategory }
            state.copy(selectedFocus = focus, selectedScenario = keepScenario)
        }
    }

    fun toggleScenario(scenario: ScenarioDefinition) {
        _uiState.update { state ->
            val next = if (state.selectedScenario?.id == scenario.id) null else scenario
            state.copy(selectedScenario = next)
        }
    }

    fun selectDeckScope(scope: DeckScope) {
        _uiState.update { it.copy(deckScope = scope) }
    }

    fun toggleEmotionalProbeOption(option: EmotionalProbeOption) {
        _uiState.update { state ->
            val next = if (state.selectedEmotionalProbeOption == option) null else option
            state.copy(selectedEmotionalProbeOption = next)
        }
    }

    fun updateQuestion(input: String) {
        val clamped = input.take(MAX_QUESTION_LENGTH)
        _uiState.update { it.copy(question = clamped, isCrisisDetected = false) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(hapticsEnabled = enabled) }
    }

    /**
     * Evaluates CrisisKeywordFilter BEFORE shuffling or drawing.
     * Returns true if safe to proceed (and locks precomputedDraws via SecureRandom),
     * or false if crisis indicators were detected (halting all card drawing).
     */
    suspend fun submitIntentionAndLockDraw(): Boolean {
        val current = _uiState.value
        if (crisisKeywordFilter.containsCrisisIndicators(current.question)) {
            _uiState.update {
                it.copy(
                    isCrisisDetected = true,
                    precomputedDraws = emptyList(),
                    interpretation = null,
                    selectedFanIndices = emptyList(),
                    revealedSlotIndices = emptySet()
                )
            }
            return false
        }

        val spread = current.selectedSpread ?: spreadEngine.getSpread(SpreadType.DAILY_REFLECTION)
        val deck = tarotRepository.getDeck()
        val drawn = shuffleEngine.shuffleAndDraw(
            deck = deck,
            count = spread.type.cardCount,
            allowReversed = true,
            reversedProbability = ShuffleEngine.DEFAULT_REVERSED_PROBABILITY,
            deckScope = current.deckScope
        )
        val baselineInterpretation = interpretationEngine.interpret(
            spread = spread,
            drawnCards = drawn,
            focus = current.selectedFocus,
            emotionalProbe = current.selectedEmotionalProbeOption
        )
        val shouldGenerateAsync = interpretationEngine.supportsAsyncCloudGeneration()

        _uiState.update {
            it.copy(
                selectedSpread = spread,
                isCrisisDetected = false,
                precomputedDraws = drawn,
                isShuffleCompleted = false,
                isDeckCutCompleted = false,
                selectedFanIndices = emptyList(),
                revealedSlotIndices = emptySet(),
                interpretation = baselineInterpretation,
                isGeneratingInterpretation = shouldGenerateAsync,
                interpretationSourceLabel = baselineInterpretation.engineSourceLabel,
                savedJournalEntryId = null,
                isDeckReady = true
            )
        }

        if (shouldGenerateAsync) {
            interpretationJob?.cancel()
            val sessionSeed = System.nanoTime()
            interpretationJob = viewModelScope.launch {
                val aiInterpretation = if (interpretationEngine is AiProviderRouter) {
                    val kb = runCatching { tarotRepository.getKnowledgeBase() }.getOrDefault(
                        com.cartavia.app.domain.model.TarotKnowledgeBase()
                    )
                    interpretationEngine.routeAndInterpret(
                        spread = spread,
                        drawnCards = drawn,
                        focus = current.selectedFocus,
                        scenario = current.selectedScenario,
                        emotionalProbe = current.selectedEmotionalProbeOption,
                        userQuestionVi = current.question,
                        knowledgeBase = kb,
                        sessionSeed = sessionSeed
                    )
                } else {
                    val effectiveQuestion = buildString {
                        current.selectedScenario?.let {
                            append("[Bối cảnh: ${it.labelVi} — ${it.framingVi}] ")
                        }
                        append(current.question)
                    }.trim()
                    interpretationEngine.interpretAsync(
                        spread = spread,
                        drawnCards = drawn,
                        focus = current.selectedFocus,
                        emotionalProbe = current.selectedEmotionalProbeOption,
                        userQuestionVi = effectiveQuestion
                    )
                }
                _uiState.update { state ->
                    if (state.precomputedDraws == drawn) {
                        state.copy(
                            interpretation = aiInterpretation,
                            isGeneratingInterpretation = false,
                            interpretationSourceLabel = aiInterpretation.engineSourceLabel
                        )
                    } else {
                        state
                    }
                }
            }
        }
        return true
    }

    fun markShuffleCompleted() {
        _uiState.update { it.copy(isShuffleCompleted = true) }
    }

    fun markDeckCutCompleted() {
        _uiState.update { it.copy(isShuffleCompleted = true, isDeckCutCompleted = true) }
    }

    fun selectFanCard(fanIndex: Int) {
        _uiState.update { state ->
            if (state.selectedFanIndices.contains(fanIndex) ||
                state.selectedFanIndices.size >= state.requiredCardCount
            ) {
                state
            } else {
                state.copy(
                    isDeckCutCompleted = true,
                    selectedFanIndices = state.selectedFanIndices + fanIndex
                )
            }
        }
    }

    fun revealSlot(slotIndex: Int) {
        _uiState.update { state ->
            if (slotIndex in 0 until state.requiredCardCount) {
                state.copy(revealedSlotIndices = state.revealedSlotIndices + slotIndex)
            } else {
                state
            }
        }
    }

    fun revealAllCards() {
        _uiState.update { state ->
            state.copy(revealedSlotIndices = (0 until state.requiredCardCount).toSet())
        }
    }

    fun saveCurrentReadingToJournal(onSaved: (Long) -> Unit = {}) {
        val current = _uiState.value
        val existingId = current.savedJournalEntryId
        if (existingId != null) {
            onSaved(existingId)
            return
        }
        val spread = current.selectedSpread ?: return
        val interpretation = current.interpretation ?: return

        val topicLabelVi = when (current.selectedFocus) {
            ReadingFocus.GENERAL -> "Tổng quan"
            ReadingFocus.LOVE -> "Tình cảm"
            ReadingFocus.CAREER -> "Sự nghiệp"
            ReadingFocus.FAMILY -> "Gia đình"
            ReadingFocus.PERSONAL_GROWTH -> "Phát triển"
        }

        val snapshots = interpretation.reflections.map { reflection ->
            val card = reflection.drawnCard.card
            JournalDrawnCardSnapshot(
                cardId = card.id,
                cardNameEn = card.nameEn,
                isReversed = reflection.drawnCard.orientation == CardOrientation.REVERSED,
                slotLabelVi = reflection.position.labelVi,
                romanNumeral = if (card.arcana == Arcana.MAJOR) card.romanNumeral else null
            )
        }

        val entry = JournalEntryEntity(
            createdAtEpochMillis = System.currentTimeMillis(),
            spreadId = spread.type.name,
            spreadTitleEn = spread.type.titleEn,
            topicLabelVi = topicLabelVi,
            userQuestionVi = current.question.trim(),
            emotionalProbeLabelVi = current.selectedEmotionalProbeOption?.labelVi,
            drawnCardsJson = Json.encodeToString(snapshots),
            overallSynthesisVi = interpretation.overallSynthesis,
            personalNoteVi = "",
            interpretationSourceLabel = JournalEntryEntity.encodeSourceMetadata(
                displayLabel = interpretation.engineSourceLabel,
                engineVersion = interpretation.interpreterVersion,
                knowledgeBaseVersion = interpretation.knowledgeBaseVersion
            )
        )

        viewModelScope.launch {
            val insertedId = journalRepository.saveEntry(entry)
            _uiState.update { it.copy(savedJournalEntryId = insertedId) }
            onSaved(insertedId)
        }
    }

    fun resetSession() {
        probeRotationIndex = (probeRotationIndex + 1) % EmotionalProbeBank.sets.size
        _uiState.update {
            ReadingUiState(
                availableSpreads = spreadEngine.getAllSpreads(),
                selectedSpread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
                availableScenarios = it.availableScenarios,
                activeEmotionalProbeSet = EmotionalProbeBank.selectForSession(probeRotationIndex),
                hapticsEnabled = it.hapticsEnabled,
                isDeckReady = it.isDeckReady
            )
        }
    }

    companion object {
        const val MAX_QUESTION_LENGTH = 250
    }
}
