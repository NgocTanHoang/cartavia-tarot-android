package com.cartavia.app.data.repository

import com.cartavia.app.core.database.LegalConsentDao
import com.cartavia.app.core.database.LegalConsentEntity
import com.cartavia.app.domain.repository.LegalConsentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineLegalConsentRepository @Inject constructor(
    private val legalConsentDao: LegalConsentDao
) : LegalConsentRepository {

    override fun observeHasAcceptedCurrentTerms(): Flow<Boolean> =
        legalConsentDao
            .observeLatestAcceptedForVersion(LegalConsentRepository.CURRENT_TERMS_VERSION)
            .map { it != null }

    override suspend fun recordAcceptance(
        termsVersion: String,
        acceptedAtEpochMillis: Long
    ) {
        legalConsentDao.insert(
            LegalConsentEntity(
                termsVersion = termsVersion,
                hasAcceptedTerms = true,
                hasConfirmedAge16Plus = true,
                acceptedAtEpochMillis = acceptedAtEpochMillis
            )
        )
    }
}
