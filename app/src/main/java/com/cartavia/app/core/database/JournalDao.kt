package com.cartavia.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE topicLabelVi = :topicLabelVi ORDER BY createdAtEpochMillis DESC")
    fun observeByTopic(topicLabelVi: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<JournalEntryEntity?>

    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: JournalEntryEntity): Long

    @Query("UPDATE journal_entries SET personalNoteVi = :personalNoteVi WHERE id = :id")
    suspend fun updatePersonalNote(id: Long, personalNoteVi: String)

    @Query("SELECT * FROM journal_entries ORDER BY createdAtEpochMillis DESC LIMIT :limit")
    suspend fun getRecentEntries(limit: Int = 20): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE createdAtEpochMillis >= :sinceEpochMillis ORDER BY createdAtEpochMillis DESC LIMIT :limit")
    suspend fun getEntriesSince(sinceEpochMillis: Long, limit: Int = 30): List<JournalEntryEntity>

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}
