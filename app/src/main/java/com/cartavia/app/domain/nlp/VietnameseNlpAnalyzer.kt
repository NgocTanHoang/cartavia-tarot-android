package com.cartavia.app.domain.nlp

import com.cartavia.app.domain.engine.ReadingFocus
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Deterministic Vietnamese NLP analyzer for reading questions.
 * Operates completely offline with built-in fallback rules when optional JSON datasets are absent.
 */
@Singleton
class VietnameseNlpAnalyzer @Inject constructor() {

    fun analyze(
        rawQuestion: String,
        lexicon: VietnameseNlpLexicon = defaultBuiltInLexicon()
    ): VietnameseNlpAnalysis {
        if (rawQuestion.isBlank()) {
            return VietnameseNlpAnalysis.empty(rawQuestion)
        }

        val activeLexicon = if (lexicon.intentDataset.intentKeywords.isEmpty()) {
            defaultBuiltInLexicon()
        } else {
            lexicon
        }

        val normalized = VietnameseTextNormalizer.normalize(
            rawText = rawQuestion,
            extraAbbreviations = activeLexicon.intentDataset.abbreviations
        )

        val negationMatches = activeLexicon.intentDataset.negationTokens.filter { neg ->
            normalized.containsPhrase(neg)
        }

        val domainScores = activeLexicon.intentDataset.domainKeywords.mapNotNull { (key, phrases) ->
            val focus = ReadingFocus.entries.firstOrNull { it.name == key } ?: return@mapNotNull null
            val matched = phrases.filter { normalized.containsPhrase(it) }
            if (matched.isNotEmpty()) {
                val weightedScore: Int = matched.sumOf { phrase ->
                    val w: Int = if (phrase.trim().contains(' ')) 2 else 1
                    w
                }
                val earliestPos = matched.minOf { phrase ->
                    earliestPhraseIndex(normalized, phrase)
                }
                Triple(focus, weightedScore, earliestPos)
            } else null
        }.sortedWith(
            compareByDescending<Triple<ReadingFocus, Int, Int>> { it.second }
                .thenBy { it.third }
        )
        val detectedDomain = domainScores.firstOrNull()?.first

        val intentScores = activeLexicon.intentDataset.intentKeywords.mapNotNull { (key, phrases) ->
            val intent = QuestionIntent.entries.firstOrNull { it.name == key } ?: return@mapNotNull null
            val matched = phrases.filter { normalized.containsPhrase(it) }
            if (matched.isNotEmpty()) {
                val score = when (intent) {
                    QuestionIntent.CONFLICT_RESOLUTION -> matched.size * 8
                    QuestionIntent.DECISION_MAKING -> matched.sumOf { phrase ->
                        val w: Int = if (phrase.trim() == "chọn") 2 else 6
                        w
                    }
                    QuestionIntent.EMOTIONAL_SUPPORT -> matched.size * 3
                    QuestionIntent.RELATIONSHIP_CLARITY,
                    QuestionIntent.CAREER_DIRECTION,
                    QuestionIntent.TIMING_EXPLORATION,
                    QuestionIntent.SELF_REFLECTION -> minOf(matched.size, 2) * 2
                    QuestionIntent.UNKNOWN -> 0
                }
                intent to score
            } else null
        }.sortedWith(compareByDescending<Pair<QuestionIntent, Int>> { it.second }.thenBy { it.first.ordinal })

        val topIntentScore = intentScores.firstOrNull()?.second ?: 0
        val intentConfidence = when {
            intentScores.isEmpty() -> 0f
            topIntentScore >= 6 -> 0.90f
            topIntentScore >= 3 -> 0.75f
            topIntentScore >= 1 -> 0.55f
            else -> 0.0f
        }
        val primaryIntent = if (intentConfidence < 0.45f) {
            QuestionIntent.UNKNOWN
        } else {
            intentScores.firstOrNull()?.first ?: QuestionIntent.UNKNOWN
        }
        val secondaryIntents = intentScores.drop(1).map { it.first }

        val emotionLexicon = activeLexicon.emotionDataset.emotionKeywords.ifEmpty {
            defaultBuiltInLexicon().emotionDataset.emotionKeywords
        }
        val detectedEmotions = emotionLexicon.mapNotNull { (key, phrases) ->
            val emotion = DetectedEmotion.entries.firstOrNull { it.name == key } ?: return@mapNotNull null
            val hits = phrases.count { normalized.containsPhrase(it) }
            if (hits > 0) emotion to hits else null
        }.sortedByDescending { it.second }.map { it.first }

        val entityList = activeLexicon.questionDataset.entityPatterns.ifEmpty {
            defaultBuiltInLexicon().questionDataset.entityPatterns
        }
        val extractedEntities = entityList.filter { normalized.containsPhrase(it) }.distinct()

        val patternRules = activeLexicon.questionDataset.questionPatterns.ifEmpty {
            defaultBuiltInLexicon().questionDataset.questionPatterns
        }
        val questionType = detectQuestionType(normalized, patternRules)

        val lifeStageHint = activeLexicon.intentDataset.lifeStageKeywords.entries
            .firstOrNull { (_, phrases) -> phrases.any { normalized.containsPhrase(it) } }
            ?.key

        val inferredScenarioId = activeLexicon.intentDataset.scenarioHints.entries
            .firstOrNull { (_, phrases) -> phrases.any { normalized.containsPhrase(it) } }
            ?.key

        return VietnameseNlpAnalysis(
            rawText = rawQuestion,
            normalizedText = normalized.normalizedText,
            detectedDomain = detectedDomain,
            primaryIntent = primaryIntent,
            secondaryIntents = secondaryIntents,
            intentConfidence = intentConfidence,
            detectedEmotions = detectedEmotions,
            extractedEntities = extractedEntities,
            hasNegation = negationMatches.isNotEmpty(),
            negatedTokens = negationMatches,
            questionType = questionType,
            lifeStageHint = lifeStageHint,
            inferredScenarioId = inferredScenarioId
        )
    }

    private fun earliestPhraseIndex(normalized: NormalizedVietnameseText, phrase: String): Int {
        val normPhrase = VietnameseTextNormalizer.normalize(phrase).normalizedText
        if (normPhrase.isBlank()) return Int.MAX_VALUE
        val direct = " ${normalized.normalizedText} ".indexOf(" $normPhrase ")
        if (direct >= 0) return direct
        val strippedPhrase = VietnameseTextNormalizer.stripAccents(normPhrase)
        val strippedIdx = " ${normalized.accentStrippedText} ".indexOf(" $strippedPhrase ")
        return if (strippedIdx >= 0) strippedIdx else Int.MAX_VALUE
    }

    private fun detectQuestionType(
        normalized: NormalizedVietnameseText,
        rules: List<QuestionPatternRuleDto>
    ): QuestionType {
        for (rule in rules) {
            val matched = rule.patterns.any { pattern ->
                val regex = Regex(pattern, RegexOption.IGNORE_CASE)
                regex.containsMatchIn(normalized.normalizedText) ||
                    regex.containsMatchIn(normalized.accentStrippedText)
            }
            if (matched) {
                return QuestionType.entries.firstOrNull { it.name == rule.type }
                    ?: QuestionType.OPEN_GUIDANCE
            }
        }
        return QuestionType.BROAD_GENERAL
    }

    companion object {
        fun defaultBuiltInLexicon(): VietnameseNlpLexicon = VietnameseNlpLexicon(
            intentDataset = IntentKeywordsDatasetDto(
                negationTokens = listOf("không", "chưa", "chẳng", "đừng", "thiếu", "ngừng", "từ bỏ"),
                domainKeywords = mapOf(
                    "CAREER" to listOf("công việc", "sự nghiệp", "nghề", "cv", "phỏng vấn", "it", "tốt nghiệp", "thăng chức", "đồng nghiệp"),
                    "LOVE" to listOf("tình cảm", "tình yêu", "người yêu", "hẹn hò", "tìm hiểu", "yêu xa", "chia tay", "hàn gắn", "cãi vã"),
                    "FAMILY" to listOf("gia đình", "bố mẹ", "cha mẹ", "người thân", "con cái"),
                    "PERSONAL_GROWTH" to listOf("bản thân", "cảm xúc", "mất phương hướng", "buồn", "mệt mỏi", "áp lực", "thay đổi")
                ),
                intentKeywords = mapOf(
                    "DECISION_MAKING" to listOf("có nên", "nên hay không", "quyết định", "tiếp tục hay", "chọn", "biết nên", "nên theo"),
                    "CAREER_DIRECTION" to listOf("ngành", "công việc", "sự nghiệp", "tốt nghiệp", "cv", "phỏng vấn", "tìm việc"),
                    "RELATIONSHIP_CLARITY" to listOf("tình cảm", "mối quan hệ", "hẹn hò", "hàn gắn", "chia tay", "tìm hiểu", "yêu xa"),
                    "EMOTIONAL_SUPPORT" to listOf("buồn", "mệt", "áp lực", "lo lắng", "bất an", "nặng lòng", "mất phương hướng"),
                    "CONFLICT_RESOLUTION" to listOf("mâu thuẫn", "cãi vã", "bất đồng", "hòa giải"),
                    "TIMING_EXPLORATION" to listOf("lúc này", "hiện tại", "sắp tới", "khi nào"),
                    "SELF_REFLECTION" to listOf("nhìn lại", "bài học", "tự vấn", "tâm thế")
                ),
                lifeStageKeywords = mapOf(
                    "FRESH_GRADUATE" to listOf("vừa tốt nghiệp", "mới ra trường"),
                    "CAREER_TRANSITION" to listOf("đổi nghề", "chuyển việc", "nghỉ việc"),
                    "RECOVERY_PHASE" to listOf("sau chia tay", "vượt biến cố")
                ),
                scenarioHints = mapOf(
                    "job_search" to listOf("gửi cv", "tìm việc", "chưa được gọi", "thất nghiệp"),
                    "interview" to listOf("phỏng vấn"),
                    "career_change" to listOf("đổi nghề", "chuyển ngành"),
                    "first_date" to listOf("tìm hiểu", "buổi hẹn đầu"),
                    "long_distance" to listOf("yêu xa"),
                    "relationship_conflict" to listOf("cãi vã", "mâu thuẫn"),
                    "breakup_recovery" to listOf("chia tay"),
                    "reconciliation" to listOf("hàn gắn"),
                    "family_disagreement" to listOf("bất đồng gia đình", "bố mẹ"),
                    "lost_direction" to listOf("mất phương hướng", "mông lung")
                )
            ),
            emotionDataset = EmotionKeywordsDatasetDto(
                emotionKeywords = mapOf(
                    "UNCERTAINTY" to listOf("chưa biết", "băn khoăn", "phân vân", "có nên", "mông lung"),
                    "ANXIETY" to listOf("lo lắng", "bất an", "áp lực", "căng thẳng"),
                    "FATIGUE" to listOf("mệt mỏi", "chùng xuống", "chưa được gọi"),
                    "GRIEF" to listOf("buồn", "thất vọng", "chia tay"),
                    "HOPE" to listOf("hy vọng", "sẵn sàng", "khởi đầu mới")
                )
            ),
            questionDataset = QuestionPatternsDatasetDto(
                questionPatterns = listOf(
                    QuestionPatternRuleDto("YES_NO_DECISION", listOf("có nên", "nên hay không", "được không")),
                    QuestionPatternRuleDto("COMPARISON", listOf("hay là", "giữa .* và")),
                    QuestionPatternRuleDto("WHY_REFLECTION", listOf("tại sao", "vì sao")),
                    QuestionPatternRuleDto("OPEN_GUIDANCE", listOf("như thế nào", "cần làm gì", "nên chú ý"))
                ),
                entityPatterns = listOf("cv", "phỏng vấn", "it", "công việc", "ngành", "tốt nghiệp", "tình cảm", "gia đình")
            )
        )
    }
}
