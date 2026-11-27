package com.cartavia.app.presentation.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.repository.TarotRepository
import com.cartavia.app.presentation.navigation.CartaviaDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CardDetailUiState(
    val isLoading: Boolean = true,
    val card: TarotCard? = null
)

@HiltViewModel
class CardDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tarotRepository: TarotRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<CartaviaDestination.CardDetail>()

    private val _uiState = MutableStateFlow(CardDetailUiState())
    val uiState: StateFlow<CardDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = tarotRepository.getCardById(route.cardId)
            _uiState.value = CardDetailUiState(isLoading = false, card = loaded)
        }
    }
}
