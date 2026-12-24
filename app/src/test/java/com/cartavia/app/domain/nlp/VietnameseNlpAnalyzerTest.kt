package com.cartavia.app.domain.nlp

import com.cartavia.app.domain.engine.ReadingFocus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VietnameseNlpAnalyzerTest {

    private val analyzer = VietnameseNlpAnalyzer()

    @Test
    fun `extracts career, decision intent, uncertainty, and entities for fresh graduate IT question`() {
        val question = "Mình vừa tốt nghiệp nhưng gửi CV nhiều nơi vẫn chưa được gọi phỏng vấn. Mình có nên tiếp tục theo ngành IT không?"
        val result = analyzer.analyze(question)

        assertEquals(question, result.rawText)
        assertEquals(ReadingFocus.CAREER, result.detectedDomain)
        assertEquals(QuestionIntent.DECISION_MAKING, result.primaryIntent)
        assertTrue(result.secondaryIntents.contains(QuestionIntent.CAREER_DIRECTION))
        assertEquals("job_search", result.inferredScenarioId)
        assertEquals("FRESH_GRADUATE", result.lifeStageHint)
        assertTrue(result.detectedEmotions.contains(DetectedEmotion.UNCERTAINTY))
        assertTrue(result.extractedEntities.containsAll(listOf("cv", "phỏng vấn", "it")))
        assertEquals(QuestionType.YES_NO_DECISION, result.questionType)
    }

    @Test
    fun `handles accent-stripped Vietnamese, abbreviations, negation, and empty fallback`() {
        val noAccent = analyzer.analyze("minh ko biet co nen chuyen cv it ko")
        assertEquals(ReadingFocus.CAREER, noAccent.detectedDomain)
        assertTrue(noAccent.hasNegation)
        assertEquals(QuestionIntent.DECISION_MAKING, noAccent.primaryIntent)

        val empty = analyzer.analyze("   ")
        assertEquals(QuestionIntent.UNKNOWN, empty.primaryIntent)
        assertEquals(0f, empty.intentConfidence)
        assertFalse(empty.hasNegation)
    }
}
