package com.cartavia.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "legal_consent_log")
data class LegalConsentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val termsVersion: String,
    val hasAcceptedTerms: Boolean,
    val hasConfirmedAge16Plus: Boolean,
    val acceptedAtEpochMillis: Long
)
