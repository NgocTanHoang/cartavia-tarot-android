package com.cartavia.app.domain.repository

import kotlinx.coroutines.flow.Flow

interface LegalConsentRepository {
    fun observeHasAcceptedCurrentTerms(): Flow<Boolean>
    suspend fun recordAcceptance(
        termsVersion: String = CURRENT_TERMS_VERSION,
        acceptedAtEpochMillis: Long = System.currentTimeMillis()
    )

    companion object {
        const val CURRENT_TERMS_VERSION = "terms_v1.0"
    }
}
