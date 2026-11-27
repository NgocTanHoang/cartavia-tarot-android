package com.cartavia.app.core.safety

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LegalConsentManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `initial state is unaccepted and persists version 1_0 with timestamp on accept`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tempFolder.newFile("test_legal_consent.preferences_pb") }
        )
        val manager = LegalConsentManager(dataStore)

        assertFalse(manager.hasAcceptedCurrentTerms("1.0").first())

        manager.acceptTerms(version = "1.0", timestampMillis = 1_764_000_000_000L)

        assertTrue(manager.hasAcceptedCurrentTerms("1.0").first())
        val record = manager.observeConsentRecord().first()
        assertNotNull(record)
        assertEquals("1.0", record?.acceptedTermsVersion)
        assertEquals(1_764_000_000_000L, record?.acceptedTimestampMillis)
    }

    @Test
    fun `incrementing terms version requires re-acceptance`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tempFolder.newFile("test_legal_reaccept.preferences_pb") }
        )
        val manager = LegalConsentManager(dataStore)

        manager.acceptTerms(version = "1.0", timestampMillis = 1_764_000_000_000L)
        assertTrue(manager.hasAcceptedCurrentTerms("1.0").first())
        assertFalse(manager.hasAcceptedCurrentTerms("1.1").first())
    }
}
