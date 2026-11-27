package com.cartavia.app.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartavia.app.core.safety.LegalConsentManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LegalDisclaimerViewModel @Inject constructor(
    private val legalConsentManager: LegalConsentManager
) : ViewModel() {

    val hasAcceptedCurrentTerms: StateFlow<Boolean?> =
        legalConsentManager.hasAcceptedCurrentTerms(LegalConsentManager.CURRENT_TERMS_VERSION)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )

    fun acceptTerms() {
        viewModelScope.launch {
            legalConsentManager.acceptTerms(
                version = LegalConsentManager.CURRENT_TERMS_VERSION,
                timestampMillis = System.currentTimeMillis()
            )
        }
    }
}
