package com.cartavia.app.domain.repository

import com.cartavia.app.core.database.JournalEntryEntity
import kotlinx.coroutines.flow.Flow

interface JournalRepository {
    fun observeEntries(): Flow<List<JournalEntryEntity>>
    suspend fun saveEntry(entry: JournalEntryEntity)
}
