package com.cartavia.app.data.repository

import com.cartavia.app.core.database.JournalDao
import com.cartavia.app.core.database.JournalEntryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineJournalRepositoryTest {

    private class FakeJournalDao : JournalDao {
        private val entries = MutableStateFlow<List<JournalEntryEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<JournalEntryEntity>> =
            entries.map { list -> list.sortedByDescending { it.createdAtEpochMillis } }

        override fun observeByTopic(topicLabelVi: String): Flow<List<JournalEntryEntity>> =
            entries.map { list ->
                list.filter { it.topicLabelVi == topicLabelVi }
                    .sortedByDescending { it.createdAtEpochMillis }
            }

        override fun observeById(id: Long): Flow<JournalEntryEntity?> =
            entries.map { list -> list.firstOrNull { it.id == id } }

        override suspend fun getById(id: Long): JournalEntryEntity? =
            entries.value.firstOrNull { it.id == id }

        override suspend fun insert(entry: JournalEntryEntity): Long {
            val assignedId = if (entry.id == 0L) nextId++ else entry.id
            val stored = entry.copy(id = assignedId)
            entries.value = entries.value.filterNot { it.id == assignedId } + stored
            return assignedId
        }

        override suspend fun updatePersonalNote(id: Long, personalNoteVi: String) {
            entries.value = entries.value.map {
                if (it.id == id) it.copy(personalNoteVi = personalNoteVi) else it
            }
        }

        override suspend fun getRecentEntries(limit: Int): List<JournalEntryEntity> =
            entries.value.sortedByDescending { it.createdAtEpochMillis }.take(limit)

        override suspend fun getEntriesSince(sinceEpochMillis: Long, limit: Int): List<JournalEntryEntity> =
            entries.value.filter { it.createdAtEpochMillis >= sinceEpochMillis }
                .sortedByDescending { it.createdAtEpochMillis }
                .take(limit)

        override suspend fun deleteById(id: Long) {
            entries.value = entries.value.filterNot { it.id == id }
        }
    }

    @Test
    fun `saveEntry, topic filtering, updatePersonalNote, and deleteEntry work end to end`() = runTest {
        val repo = OfflineJournalRepository(FakeJournalDao())

        val id1 = repo.saveEntry(
            JournalEntryEntity(
                createdAtEpochMillis = 1000L,
                spreadId = "DAILY_REFLECTION",
                spreadTitleEn = "One Card",
                topicLabelVi = "Tổng quan",
                userQuestionVi = "",
                emotionalProbeLabelVi = "Sương sớm tĩnh lặng",
                drawnCardsJson = "[]",
                overallSynthesisVi = "Tổng hợp 1",
                personalNoteVi = ""
            )
        )
        val id2 = repo.saveEntry(
            JournalEntryEntity(
                createdAtEpochMillis = 2000L,
                spreadId = "THREE_CARD_FLOW",
                spreadTitleEn = "Past – Present – Future",
                topicLabelVi = "Tình cảm",
                userQuestionVi = "Câu hỏi tình cảm",
                emotionalProbeLabelVi = null,
                drawnCardsJson = "[]",
                overallSynthesisVi = "Tổng hợp 2",
                personalNoteVi = "Ghi chú ban đầu"
            )
        )

        val all = repo.observeEntries(null).first()
        assertEquals(listOf(id2, id1), all.map { it.id })

        val loveOnly = repo.observeEntries("Tình cảm").first()
        assertEquals(1, loveOnly.size)
        assertEquals(id2, loveOnly.single().id)

        repo.updatePersonalNote(id1, "Ghi chú mới cho ngày hôm nay")
        assertEquals("Ghi chú mới cho ngày hôm nay", repo.getEntryById(id1)?.personalNoteVi)

        repo.deleteEntry(id2)
        assertNull(repo.getEntryById(id2))
        assertEquals(1, repo.observeEntries(null).first().size)
    }
}
