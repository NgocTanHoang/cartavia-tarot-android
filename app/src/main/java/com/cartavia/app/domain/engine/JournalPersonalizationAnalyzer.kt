package com.cartavia.app.domain.engine

import com.cartavia.app.core.database.JournalDrawnCardSnapshot
import com.cartavia.app.core.database.JournalEntryEntity
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class RecurringCardInsight(
    val cardId: String,
    val cardNameEn: String,
    val count: Int
)

data class JournalReflectionSummary(
    val weeklyReadingCount: Int = 0,
    val recentTopics: List<String> = emptyList(),
    val recurringCards: List<RecurringCardInsight> = emptyList(),
    val latestEntryId: Long? = null,
    val insightCopyVi: String? = null
)

@Singleton
class JournalPersonalizationAnalyzer @Inject constructor(
    private val json: Json
) {

    fun buildPersonalizationContext(
        recentEntries: List<JournalEntryEntity>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): PersonalizationContext {
        if (recentEntries.isEmpty()) return PersonalizationContext()

        val sevenDaysAgo = nowEpochMillis - SEVEN_DAYS_MS
        val recentTopics = recentEntries.map { it.topicLabelVi }.filter { it.isNotBlank() }
        val recentEmotions = recentEntries.mapNotNull { it.emotionalProbeLabelVi }.filter { it.isNotBlank() }

        val cardCounts = mutableMapOf<String, Int>()
        recentEntries.forEach { entry ->
            decodeCards(entry.drawnCardsJson).forEach { snap ->
                cardCounts[snap.cardId] = (cardCounts[snap.cardId] ?: 0) + 1
            }
        }
        val recurringIds = cardCounts.entries
            .filter { it.value >= 2 }
            .sortedByDescending { it.value }
            .map { it.key }

        return PersonalizationContext(
            recentTopics = recentTopics,
            recurringCardIds = recurringIds,
            recentPromptTexts = emptyList(),
            recentActionTexts = emptyList(),
            recentEmotions = recentEmotions,
            recentReadingCount7Days = recentEntries.count { it.createdAtEpochMillis >= sevenDaysAgo }
        )
    }

    fun buildReflectionSummary(
        recentEntries: List<JournalEntryEntity>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): JournalReflectionSummary {
        if (recentEntries.isEmpty()) return JournalReflectionSummary()

        val sevenDaysAgo = nowEpochMillis - SEVEN_DAYS_MS
        val weeklyCount = recentEntries.count { it.createdAtEpochMillis >= sevenDaysAgo }
        val topicCounts = recentEntries
            .map { it.topicLabelVi }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
        val recentTopics = topicCounts.map { it.key }.take(3)

        val cardStats = mutableMapOf<String, Pair<String, Int>>()
        recentEntries.forEach { entry ->
            decodeCards(entry.drawnCardsJson).forEach { snap ->
                val prev = cardStats[snap.cardId]
                cardStats[snap.cardId] = snap.cardNameEn to ((prev?.second ?: 0) + 1)
            }
        }
        val recurring = cardStats.entries
            .filter { it.value.second >= 2 }
            .sortedByDescending { it.value.second }
            .take(3)
            .map { RecurringCardInsight(it.key, it.value.first, it.value.second) }

        val topTopic = topicCounts.firstOrNull()
        val insightCopy = when {
            topTopic != null && topTopic.value >= 3 ->
                "Trong ${topTopic.value} lần trải bài gần đây, bạn đều lựa chọn chủ đề ${topTopic.key.lowercase()}. Bạn có muốn nhìn lại điều đã thay đổi trong góc nhìn của mình không?"
            recurring.isNotEmpty() -> {
                val topCard = recurring.first()
                "Lá ${topCard.cardNameEn} xuất hiện ${topCard.count} lần trong nhật ký gần đây — một chủ đề bạn đang quan tâm nhiều hơn trong giai đoạn này."
            }
            weeklyCount > 0 ->
                "Tuần này bạn đã lưu $weeklyCount phiên chiêm nghiệm trên thiết bị."
            else -> null
        }

        return JournalReflectionSummary(
            weeklyReadingCount = weeklyCount,
            recentTopics = recentTopics,
            recurringCards = recurring,
            latestEntryId = recentEntries.firstOrNull()?.id,
            insightCopyVi = insightCopy
        )
    }

    private fun decodeCards(rawJson: String): List<JournalDrawnCardSnapshot> = runCatching {
        json.decodeFromString<List<JournalDrawnCardSnapshot>>(rawJson)
    }.getOrDefault(emptyList())

    private companion object {
        const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
