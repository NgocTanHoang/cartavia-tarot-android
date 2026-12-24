package com.cartavia.app.presentation.journal

import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.domain.engine.JournalPersonalizationAnalyzer
import com.cartavia.app.domain.repository.JournalRepository
import kotlinx.serialization.json.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class InMemoryJournalRepository : JournalRepository {
        private val store = MutableStateFlow<List<JournalEntryEntity>>(emptyList())
        private var seq = 1L

        override fun observeEntries(topicLabelVi: String?): Flow<List<JournalEntryEntity>> =
            store.map { list ->
                val filtered = if (topicLabelVi == null) list else list.filter { it.topicLabelVi == topicLabelVi }
                filtered.sortedByDescending { it.createdAtEpochMillis }
            }

        override fun observeEntryById(id: Long): Flow<JournalEntryEntity?> =
            store.map { list -> list.firstOrNull { it.id == id } }

        override suspend fun getEntryById(id: Long): JournalEntryEntity? =
            store.value.firstOrNull { it.id == id }

        override suspend fun saveEntry(entry: JournalEntryEntity): Long {
            val id = if (entry.id == 0L) seq++ else entry.id
            store.value = store.value.filterNot { it.id == id } + entry.copy(id = id)
            return id
        }

        override suspend fun updatePersonalNote(id: Long, personalNoteVi: String) {
            store.value = store.value.map {
                if (it.id == id) it.copy(personalNoteVi = personalNoteVi) else it
            }
        }

        override suspend fun deleteEntry(id: Long) {
            store.value = store.value.filterNot { it.id == id }
        }
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `topic filtering, note update, and entry deletion update StateFlow cleanly`() = runTest {
        val repo = InMemoryJournalRepository()
        val id1 = repo.saveEntry(sampleEntry(100L, "Tổng quan"))
        val id2 = repo.saveEntry(sampleEntry(200L, "Sự nghiệp"))
        val vm = JournalViewModel(repo, JournalPersonalizationAnalyzer(Json { ignoreUnknownKeys = true }))

        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.entries.collect {}
        }
        advanceUntilIdle()
        assertEquals(2, vm.entries.value.size)

        vm.selectFilter(JournalTopicFilter.CAREER)
        advanceUntilIdle()
        assertEquals(1, vm.entries.value.size)
        assertEquals(id2, vm.entries.value.single().id)

        vm.selectFilter(JournalTopicFilter.ALL)
        advanceUntilIdle()
        assertEquals(2, vm.entries.value.size)

        var noteSaved = false
        vm.updatePersonalNote(id1, "  Cần giữ bình tĩnh  ") { noteSaved = true }
        advanceUntilIdle()
        assertTrue(noteSaved)
        assertEquals("Cần giữ bình tĩnh", repo.getEntryById(id1)?.personalNoteVi)

        var deleted = false
        vm.deleteEntry(id2) { deleted = true }
        advanceUntilIdle()
        assertTrue(deleted)
        assertEquals(1, vm.entries.value.size)

        collector.cancel()
    }

    private fun sampleEntry(ts: Long, topic: String) = JournalEntryEntity(
        createdAtEpochMillis = ts,
        spreadId = "DAILY_REFLECTION",
        spreadTitleEn = "One Card",
        topicLabelVi = topic,
        userQuestionVi = "",
        emotionalProbeLabelVi = null,
        drawnCardsJson = "[]",
        overallSynthesisVi = "Tổng hợp $topic",
        personalNoteVi = ""
    )
}
