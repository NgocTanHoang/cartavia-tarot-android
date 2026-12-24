package com.cartavia.app.domain.engine

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.cartavia.app.core.database.JournalDrawnCardSnapshot
import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.core.theme.ThemePreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class JournalPersonalizationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true }

    private fun createThemeRepo(scope: TestScope): ThemePreferencesRepository {
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { tempFolder.newFile("pers_prefs_${System.nanoTime()}.preferences_pb") }
        )
        return ThemePreferencesRepository(dataStore)
    }

    @Test
    fun `journal personalization defaults to disabled and produces non-superstitious reflection insights`() = runTest {
        val repo = createThemeRepo(this)
        assertFalse(repo.enableJournalPersonalization.first())

        val analyzer = JournalPersonalizationAnalyzer(json)
        val now = 1_800_000_000_000L
        val snapshots = json.encodeToString(
            listOf(JournalDrawnCardSnapshot("major_17", "The Star", false, "Hiện tại", "XVII"))
        )
        val entries = (1..3).map { i ->
            JournalEntryEntity(
                id = i.toLong(),
                createdAtEpochMillis = now - i * 3_600_000L,
                spreadId = "DAILY_REFLECTION",
                spreadTitleEn = "One Card",
                topicLabelVi = "Sự nghiệp",
                userQuestionVi = "Câu hỏi $i",
                drawnCardsJson = snapshots,
                overallSynthesisVi = "Tổng hợp $i"
            )
        }

        val ctx = analyzer.buildPersonalizationContext(entries, now)
        assertEquals(3, ctx.recentReadingCount7Days)
        assertTrue("major_17" in ctx.recurringCardIds)

        val summary = analyzer.buildReflectionSummary(entries, now)
        assertEquals(3, summary.weeklyReadingCount)
        assertNotNull(summary.insightCopyVi)
        assertFalse(summary.insightCopyVi!!.contains("vũ trụ"))
        assertFalse(summary.insightCopyVi!!.contains("thông điệp"))
    }
}
