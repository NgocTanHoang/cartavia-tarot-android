package com.cartavia.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
data class JournalDrawnCardSnapshot(
    val cardId: String,
    val cardNameEn: String,
    val isReversed: Boolean,
    val slotLabelVi: String,
    val romanNumeral: String? = null
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val createdAtEpochMillis: Long,
    val spreadId: String,
    val spreadTitleEn: String,
    val topicLabelVi: String,
    val userQuestionVi: String,
    val emotionalProbeLabelVi: String? = null,
    val drawnCardsJson: String,
    val overallSynthesisVi: String,
    val personalNoteVi: String = "",
    val interpretationSourceLabel: String = "Chế độ Offline"
)
