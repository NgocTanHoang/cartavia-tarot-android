package com.cartavia.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val createdAtEpochMillis: Long,
    val spreadType: String,
    val cardIdsCsv: String,
    val reflectionNote: String
)
