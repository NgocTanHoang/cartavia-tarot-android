package com.cartavia.app.domain.repository

import com.cartavia.app.core.database.JournalEntryEntity
import kotlinx.coroutines.flow.Flow

interface JournalRepository {
    fun observeEntries(topicLabelVi: String? = null): Flow<List<JournalEntryEntity>>
    fun observeEntryById(id: Long): Flow<JournalEntryEntity?>
    suspend fun getEntryById(id: Long): JournalEntryEntity?
    suspend fun saveEntry(entry: JournalEntryEntity): Long
    suspend fun updatePersonalNote(id: Long, personalNoteVi: String)
    suspend fun getRecentEntries(limit: Int = 20): List<JournalEntryEntity> = emptyList()
    suspend fun getEntriesSince(sinceEpochMillis: Long, limit: Int = 30): List<JournalEntryEntity> = emptyList()
    suspend fun deleteEntry(id: Long)
}
