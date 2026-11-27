package com.cartavia.app.presentation.legal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartavia.app.domain.repository.LegalConsentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TermsGateViewModel @Inject constructor(
    private val legalConsentRepository: LegalConsentRepository
) : ViewModel() {

    val hasAcceptedCurrentTerms: StateFlow<Boolean?> =
        legalConsentRepository.observeHasAcceptedCurrentTerms()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )

    fun acceptTermsAndAgeGate() {
        viewModelScope.launch {
            legalConsentRepository.recordAcceptance(
                termsVersion = LegalConsentRepository.CURRENT_TERMS_VERSION,
                acceptedAtEpochMillis = System.currentTimeMillis()
            )
        }
    }
}
