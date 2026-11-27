package com.cartavia.app.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartavia.app.core.util.ResultState
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.repository.TarotRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.Normalizer
import javax.inject.Inject

enum class CollectionFilter(val labelVi: String) {
    ALL("Tất cả (78)"),
    MAJOR("Ẩn Chính (22)"),
    MINOR("Ẩn Phụ (56)"),
    WANDS("Gậy (14)"),
    CUPS("Cốc (14)"),
    SWORDS("Kiếm (14)"),
    PENTACLES("Tiền (14)")
}

data class LibraryUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val selectedFilter: CollectionFilter = CollectionFilter.ALL,
    val cards: List<TarotCard> = emptyList()
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    tarotRepository: TarotRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(CollectionFilter.ALL)

    val uiState: StateFlow<LibraryUiState> = combine(
        tarotRepository.observeDeck(),
        searchQuery,
        selectedFilter
    ) { deckState, query, filter ->
        when (deckState) {
            is ResultState.Loading -> LibraryUiState(
                isLoading = true,
                searchQuery = query,
                selectedFilter = filter
            )

            is ResultState.Error -> LibraryUiState(
                isLoading = false,
                errorMessage = deckState.message,
                searchQuery = query,
                selectedFilter = filter
            )

            is ResultState.Success -> {
                val filtered = deckState.data
                    .filter { card -> matchesFilter(card, filter) }
                    .filter { card -> matchesQuery(card, query) }
                LibraryUiState(
                    isLoading = false,
                    searchQuery = query,
                    selectedFilter = filter,
                    cards = filtered
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: CollectionFilter) {
        selectedFilter.value = filter
    }

    private fun matchesFilter(card: TarotCard, filter: CollectionFilter): Boolean = when (filter) {
        CollectionFilter.ALL -> true
        CollectionFilter.MAJOR -> card.arcana == Arcana.MAJOR
        CollectionFilter.MINOR -> card.arcana == Arcana.MINOR
        CollectionFilter.WANDS -> card.suit == Suit.WANDS
        CollectionFilter.CUPS -> card.suit == Suit.CUPS
        CollectionFilter.SWORDS -> card.suit == Suit.SWORDS
        CollectionFilter.PENTACLES -> card.suit == Suit.PENTACLES
    }

    private fun matchesQuery(card: TarotCard, query: String): Boolean {
        if (query.isBlank()) return true
        val normalizedQuery = normalizeText(query)
        return normalizeText(card.nameVi).contains(normalizedQuery) ||
            normalizeText(card.nameEn).contains(normalizedQuery) ||
            normalizeText(card.romanNumeral).contains(normalizedQuery) ||
            card.keywords.upright.any { normalizeText(it).contains(normalizedQuery) }
    }

    private fun normalizeText(value: String): String {
        val lowered = value.lowercase().replace('đ', 'd')
        val decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "").trim()
    }

    private companion object {
        val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    }
}
