package com.cartavia.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        JournalEntryEntity::class,
        LegalConsentEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CartaviaDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun legalConsentDao(): LegalConsentDao
}
