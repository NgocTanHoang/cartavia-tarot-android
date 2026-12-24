package com.cartavia.app.data.repository

import com.cartavia.app.core.database.JournalDao
import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineJournalRepository @Inject constructor(
    private val journalDao: JournalDao
) : JournalRepository {

    override fun observeEntries(topicLabelVi: String?): Flow<List<JournalEntryEntity>> {
        return if (topicLabelVi.isNullOrBlank()) {
            journalDao.observeAll()
        } else {
            journalDao.observeByTopic(topicLabelVi)
        }
    }

    override fun observeEntryById(id: Long): Flow<JournalEntryEntity?> = journalDao.observeById(id)

    override suspend fun getEntryById(id: Long): JournalEntryEntity? = journalDao.getById(id)

    override suspend fun saveEntry(entry: JournalEntryEntity): Long = journalDao.insert(entry)

    override suspend fun updatePersonalNote(id: Long, personalNoteVi: String) {
        journalDao.updatePersonalNote(id = id, personalNoteVi = personalNoteVi)
    }

    override suspend fun getRecentEntries(limit: Int): List<JournalEntryEntity> =
        journalDao.getRecentEntries(limit)

    override suspend fun getEntriesSince(sinceEpochMillis: Long, limit: Int): List<JournalEntryEntity> =
        journalDao.getEntriesSince(sinceEpochMillis, limit)

    override suspend fun deleteEntry(id: Long) {
        journalDao.deleteById(id)
    }
}
