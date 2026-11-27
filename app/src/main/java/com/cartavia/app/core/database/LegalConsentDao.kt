package com.cartavia.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LegalConsentDao {
    @Query(
        "SELECT * FROM legal_consent_log " +
            "WHERE termsVersion = :version AND hasAcceptedTerms = 1 AND hasConfirmedAge16Plus = 1 " +
            "ORDER BY acceptedAtEpochMillis DESC LIMIT 1"
    )
    fun observeLatestAcceptedForVersion(version: String): Flow<LegalConsentEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LegalConsentEntity)
}
