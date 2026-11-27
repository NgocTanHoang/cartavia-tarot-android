package com.cartavia.app.presentation.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.domain.engine.OfflineInterpretationEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.ShuffleEngine
import com.cartavia.app.domain.engine.SpreadEngine
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.repository.TarotRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReadingUiState(
    val availableSpreads: List<SpreadDefinition> = emptyList(),
    val selectedSpread: SpreadDefinition? = null,
    val selectedFocus: ReadingFocus = ReadingFocus.GENERAL,
    val question: String = "",
    val isCrisisDetected: Boolean = false,
    val precomputedDraws: List<DrawnCard> = emptyList(),
    val isShuffleCompleted: Boolean = false,
    val selectedFanIndices: List<Int> = emptyList(),
    val revealedSlotIndices: Set<Int> = emptySet(),
    val interpretation: ReadingInterpretation? = null,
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
    private val spreadEngine: SpreadEngine,
    private val shuffleEngine: ShuffleEngine,
    private val interpretationEngine: OfflineInterpretationEngine,
    private val crisisKeywordFilter: CrisisKeywordFilter
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ReadingUiState(
            availableSpreads = spreadEngine.getAllSpreads(),
            selectedSpread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION)
        )
    )
    val uiState: StateFlow<ReadingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            tarotRepository.getDeck()
            _uiState.update { it.copy(isDeckReady = true) }
        }
    }

    fun selectSpread(type: SpreadType) {
        val definition = spreadEngine.getSpread(type)
        _uiState.update {
            it.copy(
                selectedSpread = definition,
                precomputedDraws = emptyList(),
                isShuffleCompleted = false,
                selectedFanIndices = emptyList(),
                revealedSlotIndices = emptySet(),
                interpretation = null,
                isCrisisDetected = false
            )
        }
    }

    fun selectFocus(focus: ReadingFocus) {
        _uiState.update { it.copy(selectedFocus = focus) }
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
            reversedProbability = ShuffleEngine.DEFAULT_REVERSED_PROBABILITY
        )
        val interpretation = interpretationEngine.interpret(
            spread = spread,
            drawnCards = drawn,
            focus = current.selectedFocus
        )

        _uiState.update {
            it.copy(
                selectedSpread = spread,
                isCrisisDetected = false,
                precomputedDraws = drawn,
                isShuffleCompleted = false,
                selectedFanIndices = emptyList(),
                revealedSlotIndices = emptySet(),
                interpretation = interpretation,
                isDeckReady = true
            )
        }
        return true
    }

    fun markShuffleCompleted() {
        _uiState.update { it.copy(isShuffleCompleted = true) }
    }

    fun selectFanCard(fanIndex: Int) {
        _uiState.update { state ->
            if (state.selectedFanIndices.contains(fanIndex) ||
                state.selectedFanIndices.size >= state.requiredCardCount
            ) {
                state
            } else {
                state.copy(selectedFanIndices = state.selectedFanIndices + fanIndex)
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

    fun resetSession() {
        _uiState.update {
            ReadingUiState(
                availableSpreads = spreadEngine.getAllSpreads(),
                selectedSpread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
                hapticsEnabled = it.hapticsEnabled,
                isDeckReady = it.isDeckReady
            )
        }
    }

    companion object {
        const val MAX_QUESTION_LENGTH = 250
    }
}
