package com.cartavia.app.core.safety

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class LegalConsentRecord(
    val acceptedTermsVersion: String,
    val acceptedTimestampMillis: Long
)

@Singleton
class LegalConsentManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    fun hasAcceptedCurrentTerms(
        requiredVersion: String = CURRENT_TERMS_VERSION
    ): Flow<Boolean> = dataStore.data.map { prefs ->
        val version = prefs[KEY_ACCEPTED_TERMS_VERSION]
        val timestamp = prefs[KEY_ACCEPTED_TIMESTAMP]
        version == requiredVersion && timestamp != null && timestamp > 0L
    }

    fun observeConsentRecord(): Flow<LegalConsentRecord?> = dataStore.data.map { prefs ->
        val version = prefs[KEY_ACCEPTED_TERMS_VERSION]
        val timestamp = prefs[KEY_ACCEPTED_TIMESTAMP]
        if (version != null && timestamp != null) {
            LegalConsentRecord(
                acceptedTermsVersion = version,
                acceptedTimestampMillis = timestamp
            )
        } else {
            null
        }
    }

    suspend fun acceptTerms(
        version: String = CURRENT_TERMS_VERSION,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_ACCEPTED_TERMS_VERSION] = version
            prefs[KEY_ACCEPTED_TIMESTAMP] = timestampMillis
        }
    }

    companion object {
        const val CURRENT_TERMS_VERSION = "1.0"
        val KEY_ACCEPTED_TERMS_VERSION = stringPreferencesKey("accepted_terms_version")
        val KEY_ACCEPTED_TIMESTAMP = longPreferencesKey("accepted_timestamp")
    }
}
