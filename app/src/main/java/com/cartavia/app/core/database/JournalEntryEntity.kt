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
) {
    val displaySourceLabel: String
        get() = parseDisplayLabel(interpretationSourceLabel)

    val recordedEngineVersion: String?
        get() = parseEngineVersion(interpretationSourceLabel)

    val recordedKnowledgeBaseVersion: String?
        get() = parseKnowledgeBaseVersion(interpretationSourceLabel)

    companion object {
        private const val META_SEP = "||"

        /**
         * Preserves actual engine & KB versions inside the existing column
         * without requiring a Room schema migration.
         */
        fun encodeSourceMetadata(
            displayLabel: String,
            engineVersion: String?,
            knowledgeBaseVersion: String?
        ): String {
            val base = displayLabel.substringBefore(META_SEP).trim()
            if (engineVersion.isNullOrBlank() && knowledgeBaseVersion.isNullOrBlank()) {
                return base
            }
            return listOf(
                base,
                engineVersion.orEmpty().trim(),
                knowledgeBaseVersion.orEmpty().trim()
            ).joinToString(META_SEP)
        }

        fun parseDisplayLabel(raw: String): String =
            raw.substringBefore(META_SEP).trim().ifEmpty { "Bản chuẩn Offline" }

        fun parseEngineVersion(raw: String): String? =
            raw.split(META_SEP).getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }

        fun parseKnowledgeBaseVersion(raw: String): String? =
            raw.split(META_SEP).getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() }
    }
}
